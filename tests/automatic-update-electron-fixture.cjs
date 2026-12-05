const assert = require('node:assert/strict');
const { EventEmitter } = require('node:events');
const Module = require('node:module');
const { app, BrowserWindow, powerMonitor } = require('electron');

Object.defineProperty(app, 'isPackaged', { value: true });
const updater = new EventEmitter();
let installs = 0;
let installArguments = null;
updater.checkForUpdates = async () => {
  const updateInfo = { version: '99.0.0' };
  updater.emit('update-available', updateInfo);
  return { updateInfo };
};
updater.downloadUpdate = async () => {
  updater.emit('download-progress', { percent: 47 });
  updater.emit('update-downloaded', { version: '99.0.0' });
};
updater.quitAndInstall = (...args) => { installs++; installArguments = args; };
const originalLoad = Module._load;
Module._load = function (request, ...args) {
  if (request === 'electron-updater') return { autoUpdater: updater };
  return originalLoad.call(this, request, ...args);
};
require('../main.cjs');

const delay = (ms) => new Promise((resolve) => setTimeout(resolve, ms));
async function waitFor(getValue) {
  for (let attempt = 0; attempt < 200; attempt++) {
    const value = getValue();
    if (value) return value;
    await delay(50);
  }
  throw new Error('Timed out waiting for the update test');
}

app.whenReady().then(async () => {
  const browser = await waitFor(() => BrowserWindow.getAllWindows().find((window) => window.webContents.getURL().includes('index.html')));
  await waitFor(() => !browser.webContents.isLoading());
  await browser.webContents.executeJavaScript(`openSettings('updates'); document.querySelector('#autoUpdateInstallToggle').click();`);
  await browser.webContents.executeJavaScript(`window.linsoftBrowser.checkForUpdates()`);
  let warning = await waitFor(() => BrowserWindow.getAllWindows().find((window) => window.webContents.getURL().includes('update-warning.html') && window.isVisible()));
  await waitFor(() => !warning.webContents.isLoading());
  const warningState = await warning.webContents.executeJavaScript(`({
    countdown: document.querySelector('#countdown').textContent,
    fits: document.documentElement.scrollHeight <= document.documentElement.clientHeight,
    description: document.querySelector('#description').textContent
  })`);
  assert.match(warningState.countdown, /Automatický reštart o \d+ s/);
  assert.match(warningState.description, /99\.0\.0/);
  assert.equal(warningState.fits, true);
  await warning.webContents.executeJavaScript(`document.querySelector('#later').click()`);
  await waitFor(() => warning.isDestroyed());
  await delay(300);
  assert.equal(installs, 0);
  assert.equal(BrowserWindow.getAllWindows().length, 1);
  await browser.webContents.executeJavaScript(`document.querySelector('#autoUpdateInstallToggle').click(); document.querySelector('#autoUpdateInstallToggle').click();`);
  warning = await waitFor(() => BrowserWindow.getAllWindows().find((window) => window.webContents.getURL().includes('update-warning.html') && window.isVisible()));
  powerMonitor.emit('lock-screen');
  await waitFor(() => warning.isDestroyed());
  assert.equal(installs, 0);
  await browser.webContents.executeJavaScript(`document.querySelector('#autoUpdateInstallToggle').click(); document.querySelector('#autoUpdateInstallToggle').click();`);
  warning = await waitFor(() => BrowserWindow.getAllWindows().find((window) => window.webContents.getURL().includes('update-warning.html') && window.isVisible()));
  await warning.webContents.executeJavaScript(`document.querySelector('#install').click()`);
  await waitFor(() => installs === 1);
  assert.deepEqual(installArguments, [true, true]);
  assert.equal(browser.__closeConfirmed, true);
  console.log('Automatic update warning, postponement and simulated restart passed.');
  app.quit();
}).catch((error) => {
  console.error(error);
  app.exit(1);
});

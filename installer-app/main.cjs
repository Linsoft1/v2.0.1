'use strict';

const path = require('node:path');
const { constants: fsConstants } = require('node:fs');
const fs = require('node:fs/promises');
const os = require('node:os');
const { pathToFileURL } = require('node:url');
const { spawn } = require('node:child_process');
const { app, BrowserWindow, dialog, ipcMain } = require('electron');
const { buildBackendArguments, normalizeInstallDirectory } = require('./lib/installer-policy.cjs');
const { APT_GET_PATH, PKEXEC_PATH, buildLinuxInstallCommand } = require('./lib/linux-installer-policy.cjs');

const APP_EXECUTABLE = 'Linsoft Browser.exe';
const BACKEND_EXECUTABLE = 'Linsoft-Browser-Update.exe';
const LINUX_PACKAGE = 'Linsoft-Browser.deb';
const LINUX_EXECUTABLE = '/opt/Linsoft Browser/linsoft-browser';
const installerPageUrl = pathToFileURL(path.join(__dirname, 'index.html')).href;
const hasLock = app.requestSingleInstanceLock();

let mainWindow;
let installProcess;
let installedDirectory;
let installedExecutable;
let isInstalling = false;

function defaultInstallDirectory() {
  const localAppData = process.env.LOCALAPPDATA || path.join(app.getPath('home'), 'AppData', 'Local');
  return path.join(localAppData, 'Programs', 'Linsoft Browser');
}

function backendPath() {
  return path.join(process.resourcesPath, 'backend', BACKEND_EXECUTABLE);
}

function linuxPackagePath() {
  return path.join(process.resourcesPath, 'backend', LINUX_PACKAGE);
}

function createWindow() {
  mainWindow = new BrowserWindow({
    width: 820,
    height: 570,
    minWidth: 760,
    minHeight: 540,
    resizable: false,
    frame: false,
    show: false,
    autoHideMenuBar: true,
    backgroundColor: '#071a2b',
    icon: path.join(process.resourcesPath, 'brand', process.platform === 'win32' ? 'linsoft-icon.ico' : 'linsoft-icon.png'),
    webPreferences: {
      preload: path.join(__dirname, 'preload.cjs'),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true,
      webSecurity: true,
      devTools: !app.isPackaged
    }
  });

  mainWindow.webContents.setWindowOpenHandler(() => ({ action: 'deny' }));
  mainWindow.webContents.on('will-navigate', (event, url) => {
    if (url !== installerPageUrl) {
      event.preventDefault();
    }
  });
  mainWindow.on('close', (event) => {
    if (isInstalling) {
      event.preventDefault();
      mainWindow.webContents.send('installer:close-blocked');
    }
  });
  mainWindow.once('ready-to-show', () => mainWindow.show());
  mainWindow.loadFile(path.join(__dirname, 'index.html'));
}

function assertTrustedSender(event) {
  if (event.sender !== mainWindow?.webContents || event.senderFrame !== mainWindow.webContents.mainFrame) {
    throw new Error('Neplatná požiadavka inštalátora.');
  }
}

async function handleInstall(destination) {
  const installDirectory = normalizeInstallDirectory(destination);
  const executable = backendPath();
  const argumentsList = buildBackendArguments(installDirectory);

  if (isInstalling) throw new Error('Inštalácia už prebieha.');
  isInstalling = true;
  try {
    await fs.access(executable);
  } catch (error) {
    isInstalling = false;
    throw new Error(`Inštalačný balík nie je dostupný: ${error.message}`);
  }

  return new Promise((resolve, reject) => {
    let child;
    try {
      child = spawn(executable, argumentsList, {
        detached: false,
        stdio: 'ignore',
        windowsHide: true,
        windowsVerbatimArguments: true
      });
    } catch (error) {
      isInstalling = false;
      reject(new Error(`Nepodarilo sa spustiť inštaláciu: ${error.message}`));
      return;
    }

    installProcess = child;
    child.once('error', (error) => {
      installProcess = undefined;
      isInstalling = false;
      reject(new Error(`Nepodarilo sa spustiť inštalátor: ${error.message}`));
    });
    child.once('exit', (code, signal) => {
      installProcess = undefined;
      if (code !== 0) {
        isInstalling = false;
        reject(new Error(`Inštalácia sa nedokončila (kód ${code === null ? signal : code}). Skontrolujte voľné miesto a skúste to znova.`));
        return;
      }

      const browserExecutable = path.join(installDirectory, APP_EXECUTABLE);
      fs.access(browserExecutable).then(() => {
        installedDirectory = installDirectory;
        installedExecutable = browserExecutable;
        isInstalling = false;
        resolve({ installDirectory });
      }).catch(() => {
        isInstalling = false;
        reject(new Error('Inštalátor skončil bez chyby, ale súbor Linsoft Browser.exe sa nenašiel v zvolenom priečinku.'));
      });
    });
  });
}

async function handleLinuxInstall() {
  if (isInstalling) throw new Error('Inštalácia už prebieha.');
  isInstalling = true;
  let temporaryDirectory;

  try {
    const packagePath = linuxPackagePath();

    try {
      await fs.access(packagePath, fsConstants.R_OK);
    } catch (error) {
      throw new Error(`Debian inštalačný balík nie je dostupný: ${error.message}`);
    }
    try {
      await fs.access(PKEXEC_PATH, fsConstants.X_OK);
    } catch {
      throw new Error('Chýba PolicyKit pkexec. Nainštalujte balík policykit-1 alebo použite Debian .deb balík.');
    }
    try {
      await fs.access(APT_GET_PATH, fsConstants.X_OK);
    } catch {
      throw new Error('V systéme sa nenašiel apt-get; Debian balík nemožno nainštalovať.');
    }

    temporaryDirectory = await fs.mkdtemp(path.join(os.tmpdir(), 'linsoft-browser-setup-'));
    await fs.chmod(temporaryDirectory, 0o755);
    const stagedPackage = path.join(temporaryDirectory, LINUX_PACKAGE);
    await fs.copyFile(packagePath, stagedPackage, fsConstants.COPYFILE_EXCL);
    await fs.chmod(stagedPackage, 0o644);
    const command = buildLinuxInstallCommand(stagedPackage);

    await new Promise((resolve, reject) => {
      let settled = false;
      let standardError = '';
      const child = spawn(command.executable, command.args, { detached: false, stdio: ['ignore', 'ignore', 'pipe'] });
      installProcess = child;
      child.stderr?.setEncoding('utf8');
      child.stderr?.on('data', (chunk) => {
        standardError = `${standardError}${chunk}`.slice(-4096);
      });
      child.once('error', (error) => {
        if (settled) return;
        settled = true;
        reject(new Error(`Nepodarilo sa spustiť systémový inštalátor: ${error.message}`));
      });
      child.once('close', (code, signal) => {
        installProcess = undefined;
        if (settled) return;
        settled = true;
        if (code === 0) {
          resolve();
        } else if (code === 126) {
          reject(new Error('Autorizácia správcu bola zamietnutá alebo zrušená.'));
        } else {
          const details = standardError.replace(/\s+/g, ' ').trim();
          reject(new Error(`Debian inštalácia sa nedokončila (kód ${code === null ? signal : code}).${details ? ` ${details}` : ' Skontrolujte pripojenie a skúste to znova.'}`));
        }
      });
    });

    try {
      await fs.access(LINUX_EXECUTABLE, fsConstants.X_OK);
    } catch {
      throw new Error('Debian inštalátor skončil, ale spustiteľný súbor Linsoft Browser sa nenašiel.');
    }
    installedDirectory = path.dirname(LINUX_EXECUTABLE);
    installedExecutable = LINUX_EXECUTABLE;
    return { installDirectory: installedDirectory };
  } finally {
    installProcess = undefined;
    isInstalling = false;
    if (temporaryDirectory) {
      try {
        await fs.rm(temporaryDirectory, { recursive: true, force: true });
      } catch (error) {
        console.error(`Nepodarilo sa odstrániť dočasný Debian balík: ${error.message}`);
      }
    }
  }
}

ipcMain.handle('installer:get-info', (event) => {
  assertTrustedSender(event);
  return {
    version: app.getVersion(),
    platform: process.platform,
    defaultDirectory: process.platform === 'win32' ? defaultInstallDirectory() : ''
  };
});

ipcMain.handle('installer:choose-directory', async (event, currentDirectory) => {
  assertTrustedSender(event);
  if (process.platform !== 'win32') throw new Error('Výber priečinka je dostupný iba vo Windows inštalátore.');
  const defaultPath = typeof currentDirectory === 'string' && currentDirectory.trim()
    ? path.dirname(currentDirectory)
    : app.getPath('home');
  const result = await dialog.showOpenDialog(mainWindow, {
    title: 'Vyberte priečinok pre Linsoft Browser',
    defaultPath,
    properties: ['openDirectory', 'createDirectory']
  });
  return result.canceled || !result.filePaths[0] ? null : result.filePaths[0];
});

ipcMain.handle('installer:install', (event, destination) => {
  assertTrustedSender(event);
  if (process.platform === 'win32') return handleInstall(destination);
  if (process.platform === 'linux') return handleLinuxInstall();
  throw new Error('Tento inštalátor nepodporuje aktuálny operačný systém.');
});

ipcMain.handle('installer:launch', async (event) => {
  assertTrustedSender(event);
  if (!installedExecutable) throw new Error('Najprv dokončite inštaláciu.');
  const executable = installedExecutable;
  await fs.access(executable);
  await new Promise((resolve, reject) => {
    let started = false;
    const child = spawn(executable, [], { detached: true, stdio: 'ignore', windowsHide: false });
    child.once('spawn', () => {
      started = true;
      child.unref();
      resolve();
    });
    child.once('error', (error) => {
      if (!started) reject(new Error(`Nepodarilo sa spustiť Linsoft Browser: ${error.message}`));
    });
  });
  return true;
});

ipcMain.handle('installer:close', (event) => {
  assertTrustedSender(event);
  app.quit();
});
ipcMain.on('installer:minimize', (event) => {
  if (event.sender !== mainWindow?.webContents || event.senderFrame !== mainWindow.webContents.mainFrame) return;
  mainWindow?.minimize();
});

if (hasLock) {
  app.whenReady().then(createWindow);
  app.on('second-instance', () => {
    if (!mainWindow) return;
    if (mainWindow.isMinimized()) mainWindow.restore();
    mainWindow.focus();
  });
  app.on('window-all-closed', () => app.quit());
} else {
  app.quit();
}

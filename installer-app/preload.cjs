'use strict';

const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('installerApi', Object.freeze({
  getInfo: () => ipcRenderer.invoke('installer:get-info'),
  chooseDirectory: (currentDirectory) => ipcRenderer.invoke('installer:choose-directory', currentDirectory),
  install: (destination) => ipcRenderer.invoke('installer:install', destination),
  launch: () => ipcRenderer.invoke('installer:launch'),
  close: () => ipcRenderer.invoke('installer:close'),
  minimize: () => ipcRenderer.send('installer:minimize'),
  onCloseBlocked: (callback) => {
    const listener = () => callback();
    ipcRenderer.on('installer:close-blocked', listener);
    return () => ipcRenderer.removeListener('installer:close-blocked', listener);
  }
}));

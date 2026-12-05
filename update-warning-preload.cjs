const { contextBridge, ipcRenderer } = require('electron');

contextBridge.exposeInMainWorld('linsoftUpdateWarning', {
  onStart: (callback) => ipcRenderer.on('update-warning-start', (_event, state) => callback(state)),
  choose: (choice) => ipcRenderer.send('update-warning-choice', choice)
});

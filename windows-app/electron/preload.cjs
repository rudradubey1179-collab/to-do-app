const { contextBridge, ipcRenderer } = require('electron')

contextBridge.exposeInMainWorld('todoery', {
  initStore: (defaultMasteryNodes) => ipcRenderer.invoke('store:initAndGet', defaultMasteryNodes),
  saveStore: (nextStore) => ipcRenderer.invoke('store:save', nextStore),
  getPeerStatus: () => ipcRenderer.invoke('peer:getStatus'),
  refreshPairingCode: () => ipcRenderer.invoke('peer:refreshCode'),
  disconnectPeer: () => ipcRenderer.invoke('peer:disconnect'),
  sendTimerCommand: (cmd) => ipcRenderer.invoke('peer:sendTimerCommand', cmd),
  updateProfile: (displayName) => ipcRenderer.invoke('peer:updateProfile', displayName),
  showNotification: (title, body) => ipcRenderer.invoke('notify:show', title, body),
  windowControls: {
    minimize: () => ipcRenderer.invoke('window:minimize'),
    maximizeToggle: () => ipcRenderer.invoke('window:maximizeToggle'),
    close: () => ipcRenderer.invoke('window:close')
  },
  onStoreUpdated: (cb) => {
    const handler = (_e, data) => cb(data)
    ipcRenderer.on('store:updated', handler)
    return () => ipcRenderer.removeListener('store:updated', handler)
  },
  onPeerStatus: (cb) => {
    const handler = (_e, status) => cb(status)
    ipcRenderer.on('peer:status', handler)
    return () => ipcRenderer.removeListener('peer:status', handler)
  },
  onTimerCommand: (cb) => {
    const handler = (_e, cmd) => cb(cmd)
    ipcRenderer.on('peer:timerCommand', handler)
    return () => ipcRenderer.removeListener('peer:timerCommand', handler)
  },
  onWindowMaximized: (cb) => {
    const handler = (_e, maximized) => cb(maximized)
    ipcRenderer.on('window:maximized', handler)
    return () => ipcRenderer.removeListener('window:maximized', handler)
  }
})

const { app, BrowserWindow, dialog, Menu, shell } = require('electron');
const path = require('path');
const { autoUpdater } = require('electron-updater');

// Use the graphics card, including ones Chromium would otherwise skip.
app.commandLine.appendSwitch('ignore-gpu-blocklist');
app.commandLine.appendSwitch('enable-gpu-rasterization');
app.commandLine.appendSwitch('force_high_performance_gpu');

let win;
function createWindow() {
  win = new BrowserWindow({
    width: 1280, height: 800, backgroundColor: '#0b0907',
    webPreferences: { contextIsolation: true, sandbox: true }
  });
  Menu.setApplicationMenu(null);
  win.webContents.setWindowOpenHandler(({ url }) => {
    if (url.startsWith('https://')) shell.openExternal(url);
    return { action: 'deny' };
  });
  win.loadFile(path.join(__dirname, '..', 'app', 'index.html'));
}

// Downloads new GitHub releases in the background, then offers to restart.
autoUpdater.on('update-downloaded', async info => {
  const { response } = await dialog.showMessageBox(win, {
    type: 'info', buttons: ['Restart now', 'Later'], defaultId: 0, cancelId: 1,
    message: `MicroDepths ${info.version} is ready to install.`,
    detail: 'If you choose Later, it installs when you close the game.'
  });
  if (response === 0) autoUpdater.quitAndInstall();
});
autoUpdater.on('error', err => console.log('Update check failed:', err.message));

if (!app.requestSingleInstanceLock()) app.quit();
else {
  app.on('second-instance', () => { if (win) { win.restore(); win.focus(); } });
  app.whenReady().then(() => {
    createWindow();
    if (app.isPackaged) autoUpdater.checkForUpdates().catch(() => {});
  });
  app.on('window-all-closed', () => app.quit());
}

# Linsoft Browser IPC API Reference

This document describes the inter-process communication (IPC) handlers exposed by the Electron main process for use by the renderer (UI) process.

## Security Model

- **Context Isolation**: Renderer has no direct access to Electron APIs
- **Preload Bridge**: `preload.cjs` safely exposes a limited subset of main handlers
- **Guest Windows**: Restricted from accessing sensitive operations (downloads, passwords, site data)
- **Path Validation**: All file paths are validated and normalized to prevent directory traversal
- **Input Sanitization**: All user inputs are trimmed, type-checked, and validated before use

## Handlers

### Window Control

#### `window-control-state` (handle)
Get current window state.

**Returns:**
```javascript
{ maximized: boolean, fullscreen: boolean, alwaysOnTop: boolean }
```

#### `window-control` (on)
Control window (minimize, maximize, fullscreen, close).

**Args:**
- `action: 'minimize' | 'maximize' | 'restore' | 'fullscreen' | 'toggle-always-on-top' | 'close'`

#### `confirm-window-close` (on)
Confirm and close the window.

---

### Browser Preferences

#### `set-browser-preferences` (handle)
Update browser preferences.

**Args:**
```javascript
{
  downloads?: 'Downloads' | 'Desktop' | 'Documents' | string,
  downloadFolderPath?: string,
  askDownload?: boolean,
  adBlock?: boolean,
  trackingProtection?: boolean,
  camera?: boolean,
  microphone?: boolean,
  webNotifications?: boolean,
  spellcheckLanguages?: string[] | null,
  clearExit?: boolean,
  autoUpdateCheck?: boolean,
  autoUsbCamera?: boolean
}
```

**Returns:** `{ ok: boolean }`

---

### Download Management

#### `open-downloads` (on)
Open the downloads folder. **Guest window restricted**.

#### `select-download-folder` (handle)
Show folder picker for downloads destination. **Guest window restricted**.

**Returns:** Selected folder path or empty string if cancelled.

#### `download-list` (handle)
Get download history.

**Returns:**
```javascript
Array<{
  id: string,
  filename: string,
  filepath: string,
  filesize: number,
  completedTime: number,
  startedTime: number
}>
```

#### `download-remove` (handle)
Remove item from download history. **Guest window restricted**.

**Args:** `id: string`

**Returns:** `{ ok: boolean }`

#### `download-clear` (handle)
Clear all download history. **Guest window restricted**.

**Returns:** `{ ok: boolean }`

#### `open-download-file` (on)
Open a downloaded file.

**Args:** `filePath: string`

#### `show-download-file` (on)
Show file in folder explorer.

**Args:** `filePath: string`

#### `cancel-download` (on)
Cancel an active download.

**Args:** `id: string`

#### `pause-download` (on)
Pause an active download.

**Args:** `id: string`

#### `resume-download` (on)
Resume a paused download.

**Args:** `id: string`

---

### Site Permissions

#### `site-permission-list` (handle)
Get all saved site permissions. **Guest window returns empty array**.

**Returns:**
```javascript
Array<{
  key: string,
  origin: string,
  permission: 'notifications' | 'audio' | 'video' | 'audio,video',
  decision: 'allow' | 'deny'
}>
```

#### `site-permission-revoke` (handle)
Revoke a specific site permission. **Guest window restricted**.

**Args:** `key: string`

**Returns:** `{ ok: boolean }`

#### `site-permission-clear` (handle)
Clear all site permissions. **Guest window restricted**.

**Returns:** `{ ok: boolean }`

#### `site-data-clear-active` (handle)
Clear site data for the active tab. **Guest window restricted**.

**Args:** `webContentsId: number`

**Returns:**
```javascript
{
  ok: boolean,
  origin?: string,
  message?: string
}
```

Clears: cookies, filesystem, indexdb, localstorage, websql, serviceworkers, cachestorage

---

### Password Vault

#### `password-list` (handle)
Get all saved passwords (metadata only). **Guest window returns empty array**.

**Returns:**
```javascript
Array<{
  id: string,
  hostname: string,
  username: string,
  createdAt: number,
  updatedAt: number
}>
```

#### `password-get` (handle)
Get full password entry. **Guest window returns null**.

**Args:** `id: string`

**Returns:**
```javascript
{
  hostname: string,
  username: string,
  password: string
} | null
```

#### `password-save` (handle)
Save or update a password entry. **Guest window restricted**.

**Args:**
```javascript
{
  id?: string,
  hostname: string,
  username: string,
  password: string
}
```

**Returns:** `{ ok: boolean, message?: string }`

#### `password-delete` (handle)
Delete a password entry. **Guest window restricted**.

**Args:** `id: string`

**Returns:** `{ ok: boolean, message?: string }`

---

### Ad-block & Tracking Protection

#### `adblock-stats` (handle)
Get ad-blocking statistics.

**Returns:**
```javascript
{
  blocked: number,
  learned: number,
  allowlisted: number,
  topHosts: Array<[hostname: string, count: number]>
}
```

#### `adblock-toggle-site` (handle)
Allowlist or remove from allowlist a site.

**Args:** `hostname: string`

**Returns:**
```javascript
{
  ok: boolean,
  allowlisted?: boolean,
  host?: string,
  message?: string
}
```

#### `adblock-update-list` (handle)
Download and update dynamic ad-host list from StevenBlack/hosts.

**Returns:**
```javascript
{
  ok: boolean,
  count?: number,
  message?: string
}
```

---

### Cache & Data Management

#### `clear-cache` (handle)
Clear browser cache.

**Returns:** `{ ok: boolean, message?: string }`

---

### Page Operations

#### `save-page-pdf` (handle)
Save current page as PDF.

**Args:** `webContentsId: number`

**Returns:**
```javascript
{
  ok: boolean,
  filePath?: string,
  canceled?: boolean,
  message?: string
}
```

#### `capture-page` (handle)
Capture and save page screenshot.

**Args:** `webContentsId: number`

**Returns:**
```javascript
{
  ok: boolean,
  filePath?: string,
  canceled?: boolean,
  message?: string
}
```

#### `capture-page-to-clipboard` (handle)
Capture page screenshot to clipboard.

**Args:** `webContentsId: number`

**Returns:** `{ ok: boolean, message?: string }`

#### `page-source` (handle)
Get HTML source of current page.

**Returns:**
```javascript
{
  ok: boolean,
  source?: string,
  url?: string,
  message?: string
}
```

---

### Clipboard

#### `clipboard-read-text` (handle)
Read text from clipboard.

**Returns:** `string`

#### `clipboard-write-text` (handle)
Write text to clipboard.

**Args:** `value: string`

**Returns:** `{ ok: boolean }`

#### `clipboard-copy-selection` (handle)
Copy selected text to clipboard.

**Args:** `selectedText: string`

**Returns:** `{ ok: boolean, message?: string }`

#### `clipboard-write-image` (handle)
Write image from URL to clipboard.

**Args:** `url: string` (must be HTTP/HTTPS)

**Returns:** `{ ok: boolean, message?: string }`

#### `edit-command` (handle)
Execute edit command (copy, paste, cut, selectAll, undo, redo).

**Args:** `webContentsId: number, command: string`

**Returns:** `{ ok: boolean, message?: string }`

---

### Tab Management

#### `tab-preview` (handle)
Get tab preview screenshot.

**Args:**
```javascript
{
  tabId?: number,
  webContentsId?: number,
  active?: boolean
}
```

**Returns:**
```javascript
{
  ok: boolean,
  dataUrl?: string,
  message?: string
}
```

#### `tab-transfer-register` (handle)
Register tab for transfer to another window.

**Args:**
```javascript
{
  token: string,
  tabId: number,
  url: string,
  title?: string,
  history?: string[],
  pinned?: boolean,
  muted?: boolean,
  group?: 'blue' | 'green' | 'orange' | 'red',
  groupName?: string
}
```

**Returns:** `{ ok: boolean }`

#### `tab-transfer-claim` (handle)
Claim transferred tab in a different window.

**Args:** `token: string`

**Returns:** `{ ok: boolean, tab?: object }`

#### `tab-transfer-complete` (handle)
Complete tab transfer.

**Args:** `token: string`

**Returns:** `{ ok: boolean }`

---

### Updates

#### `app-version` (handle)
Get current app version.

**Returns:** `string` (e.g., "2.0.32")

#### `update-state` (handle)
Get current update state.

**Returns:**
```javascript
{
  status: 'idle' | 'available' | 'downloading' | 'downloaded' | 'latest' | 'error',
  version?: string,
  percent?: number,
  message?: string,
  checkedAt?: number
}
```

#### `update-check` (handle)
Check for updates.

**Returns:** Update state object

#### `update-download` (handle)
Download available update.

**Returns:** `{ ok: boolean, message?: string }`

#### `update-install` (on)
Install downloaded update and restart.

---

### Tor Hosting

#### `tor-select-folder` (handle)
Show folder picker for Tor hosting.

**Returns:** Selected folder path

#### `tor-start-hosting` (handle)
Start Tor hosting of a folder. **Path validation includes:**
- Non-empty folder path
- Path length ≤ 1000 characters
- No ".." path traversal
- Canonical path resolution via realpath
- Directory must exist and be a valid directory
- Must contain index.html

**Args:** `folder: string`

**Returns:** `{ ok: boolean, cancelled?: boolean, ...torState }`

#### `tor-stop-hosting` (handle)
Stop Tor hosting.

**Returns:** `{ ok: true, ...torState }`

---

### Tor Proxy

#### `tor-enable-proxy` (handle)
Enable Tor SOCKS proxy for browsing.

**Returns:** `{ ok: boolean, ...torState }`

#### `tor-disable-proxy` (handle)
Disable Tor proxy.

**Returns:** `{ ok: boolean, ...torState }`

#### `set-manual-proxy` (handle)
Set manual HTTP/SOCKS proxy.

**Args:**
```javascript
{
  protocol?: 'http' | 'socks5',
  host?: string,
  port?: string | number
}
```

**Returns:** `{ ok: boolean, message?: string }`

---

### OpenVPN

#### `openvpn-select-profile` (handle)
Show file picker for .ovpn profile.

**Returns:** Selected file path

#### `openvpn-connect` (on)
Connect to OpenVPN. **Path validation includes:**
- File must have .ovpn extension
- File must exist and be a regular file
- Canonical path resolution via realpath
- **Guest window restricted**

**Args:** `profile: string`

#### `openvpn-disconnect` (on)
Disconnect from OpenVPN.

---

## Security Best Practices

1. **Always validate paths** - Use `fs.realpathSync()` to resolve symlinks and prevent directory traversal
2. **Trim and type-check inputs** - Convert to string/number, trim whitespace
3. **Restrict guest windows** - Guest windows cannot:
   - Open downloads folder
   - Save passwords
   - Modify site permissions
   - Clear site data
   - See download history
4. **Use HTTPS for external URLs** - Don't load untrusted content
5. **Sanitize filenames** - Replace dangerous characters in download names
6. **Check handler types** - Use `ipcMain.handle` for responses, `ipcMain.on` for one-way messages

## Common Patterns

### Safe Path Handling
```javascript
const fs = require('node:fs');
const path = require('node:path');

try {
  const userPath = String(folderInput).trim();
  if (userPath.includes('..')) throw new Error('Invalid path');
  const realPath = fs.realpathSync(userPath);
  const stats = fs.statSync(realPath);
  if (!stats.isDirectory()) throw new Error('Not a directory');
  // Use realPath, not userPath
} catch (error) {
  return { ok: false, message: 'Invalid folder' };
}
```

### Guest Window Checks
```javascript
ipcMain.handle('sensitive-operation', (event, data) => {
  if (isGuestWebContents(event.sender)) {
    return { ok: false, message: 'Not available in guest windows' };
  }
  // ... proceed with operation
});
```

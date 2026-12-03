# Linsoft Browser Security Guidelines

This document outlines security best practices for contributing to Linsoft Browser.

## Overview

Linsoft Browser is an Electron-based desktop browser. The main security responsibility is protecting the security boundary between:
1. **Main Process** (Node.js runtime with file system access)
2. **Renderer Process** (Sandboxed browser UI)
3. **Loaded Websites** (Untrusted content in WebContents)

## Key Security Principles

### 1. Keep Security Boundary at Main Process

**Rule:** Only the main process (`main.cjs`) should:
- Access the file system
- Execute external processes
- Make final security decisions
- Validate all renderer input

**Why:** Renderer processes use `contextIsolation: true`, `sandbox: true`, `nodeIntegration: false`. This prevents them from directly accessing system resources, so all system operations must go through the main process.

**How:**
```javascript
// ❌ WRONG: Never pass untrusted paths directly to file operations
ipcMain.on('open-file', (event, filePath) => {
  fs.readFileSync(filePath); // Vulnerable to path traversal!
});

// ✅ CORRECT: Validate and normalize paths
ipcMain.on('open-file', (event, filePath) => {
  try {
    const normalized = fs.realpathSync(String(filePath).trim());
    fs.readFileSync(normalized); // Safe
  } catch {
    // Handle error
  }
});
```

### 2. Validate All Renderer Input

**Rule:** Treat all data from renderer as untrusted.

**Validations:**
- **Type check:** Ensure correct type (string, number, boolean, etc.)
- **Trim:** Remove leading/trailing whitespace
- **Length check:** Prevent buffer overflow / DoS
- **Format check:** Validate format (email, URL, path, regex pattern, etc.)
- **Range check:** Numeric values in expected range

**Example:**
```javascript
ipcMain.handle('configure-proxy', (event, { protocol, host, port } = {}) => {
  // Type check
  if (typeof protocol !== 'string') return { ok: false };
  if (typeof host !== 'string') return { ok: false };
  
  // Trim and length check
  const normalizedHost = String(host).trim();
  if (normalizedHost.length === 0 || normalizedHost.length > 255) {
    return { ok: false, message: 'Invalid host' };
  }
  
  // Format check
  if (!/^(http|socks5)$/.test(protocol)) {
    return { ok: false, message: 'Invalid protocol' };
  }
  
  // Range check
  const portNum = Number(port);
  if (!Number.isInteger(portNum) || portNum < 1 || portNum > 65535) {
    return { ok: false, message: 'Invalid port' };
  }
  
  // Now safe to use: normalizedHost, portNum, protocol
});
```

### 3. Path Traversal Prevention

**Critical:** Any user-controlled path must be validated.

**Attacks:**
- `../../../etc/passwd` - escape to parent directories
- Symlinks to sensitive files
- Drive letters on Windows (`C:\private\data`)

**Mitigations (in order of importance):**
1. Use `fs.realpathSync()` to resolve all symlinks and normalize
2. Check for `..` patterns in input
3. Limit path length (typically 1000 characters)
4. Verify file is in expected directory (redundant with realpath)

**Example:**
```javascript
ipcMain.handle('open-hosting-folder', (event, folder) => {
  const folderStr = String(folder || '').trim();
  
  // Length check
  if (folderStr.length > 1000) {
    return { ok: false, message: 'Path too long' };
  }
  
  // Explicit ".." check (defense in depth)
  if (folderStr.includes('..')) {
    return { ok: false, message: 'Path traversal not allowed' };
  }
  
  // Canonical path resolution
  let realPath;
  try {
    realPath = fs.realpathSync(folderStr);
  } catch {
    return { ok: false, message: 'Folder not accessible' };
  }
  
  // Verify it's actually a directory
  if (!fs.statSync(realPath).isDirectory()) {
    return { ok: false, message: 'Not a directory' };
  }
  
  // Now use realPath for all operations
});
```

### 4. Command Injection Prevention

**Critical:** Never pass user input to shell commands.

**Vulnerable pattern:**
```javascript
// ❌ DANGEROUS
child_process.exec(`openvpn --config ${profilePath}`);
```

**Safe pattern:**
```javascript
// ✅ SAFE: Pass arguments as array, not string
child_process.spawn('openvpn', ['--config', profilePath], { ... });
```

**Why:** `exec()` runs in shell and interprets special characters. `spawn()` passes arguments directly to the program, preventing injection.

### 5. Restrict Guest Windows

**Rule:** Guest windows (from opening untrusted links) cannot:
- Access password manager
- Modify site permissions
- Clear site data
- Trigger file operations (downloads, etc.)

**Implementation:**
```javascript
function isGuestWebContents(webContents) {
  const parentContents = webContents?.hostWebContents || webContents;
  return BrowserWindow.fromWebContents(parentContents)?.__guest === true;
}

ipcMain.handle('sensitive-operation', (event, data) => {
  if (isGuestWebContents(event.sender)) {
    return { ok: false, message: 'Not available in guest windows' };
  }
  // ... proceed
});
```

### 6. Secure Download Handling

**Requirements:**
- Sanitize filenames (remove dangerous characters)
- Warn on executable downloads
- Use atomic file creation for race condition protection
- Never auto-execute downloads

**Implementation:**
```javascript
// Sanitize filename
const rawName = path.basename(item.getFilename())
  .replace(/[<>:"/\\|?*\u0000-\u001f]/g, '_')
  .trim() || 'download';

// Check dangerous extensions
if (dangerousDownloadExtensions.has(path.extname(rawName).toLowerCase())) {
  const result = await dialog.showMessageBox(...);
  if (!confirmed) return;
}

// Atomic file creation for name collision handling
let downloadPath = path.join(folder, rawName);
while (true) {
  try {
    const fd = fs.openSync(downloadPath, 'wx'); // Fail if exists
    fs.closeSync(fd);
    fs.unlinkSync(downloadPath); // Remove test file
    break;
  } catch (error) {
    if (error.code === 'EEXIST') {
      downloadPath = path.join(folder, `${stem} (${suffix++})${extension}`);
    } else {
      throw error;
    }
  }
}
```

### 7. Certificate Validation

**Rule:** Only allow HTTPS for external URLs unless explicitly intended.

**Safe URL checks:**
```javascript
function isSafeWebUrl(url) {
  try {
    const parsed = new URL(url);
    return parsed.protocol === 'https:' && Boolean(parsed.hostname);
  } catch {
    return false;
  }
}

function isSafeLocalDocumentUrl(url) {
  // Only allow file:// for specific document types in app directory
  try {
    if (!url.startsWith('file://')) return false;
    // Additional validation...
  } catch {
    return false;
  }
}
```

### 8. Data Sanitization for Display

**Rule:** Escape or sanitize data before displaying in UI/dialogs.

**Don't do this:**
```javascript
// ❌ Potential for path/name injection in dialog
dialog.showMessageBox({
  message: `Opening file: ${userProvidedPath}`
});
```

**Do this:**
```javascript
// ✅ Display canonical path
const realPath = fs.realpathSync(userProvidedPath);
dialog.showMessageBox({
  message: `Opening file: ${realPath}`
});
```

### 9. Cryptographic Operations

**Rule:** Use Node.js built-in `crypto` for security-sensitive operations.

**Don't:** Try to implement your own crypto or use weak algorithms
**Do:** Use:
- `crypto.randomUUID()` for session/request IDs
- `crypto.randomBytes()` for tokens
- Built-in Electron security features

### 10. Error Handling

**Rule:** Don't leak sensitive information in error messages.

**Wrong:**
```javascript
// ❌ Leaks file system structure
catch (error) {
  return { ok: false, message: `Error: ${error.message}` };
  // User sees: "Error: ENOENT: no such file or directory '/home/user/private/file'"
}
```

**Right:**
```javascript
// ✅ Generic error message
catch (error) {
  return { ok: false, message: 'File not found or not accessible' };
}
```

### 11. External Process Safety

When spawning external processes:
1. Use absolute paths to known binaries
2. Pass arguments as array, not string
3. Set `windowsHide: true` for Windows
4. Handle process lifecycle properly
5. Set resource limits

**Example:**
```javascript
const child = spawn(openVpnExecutable(), ['--config', profilePath], {
  windowsHide: true,
  stdio: ['ignore', 'pipe', 'pipe'], // Don't inherit stdio
  timeout: 60000 // Kill if hung
});

child.once('error', (error) => {
  // Handle error
});

child.once('exit', (code) => {
  // Cleanup
});
```

### 12. Sensitive Data Storage

**Rule:** Use Electron's `safeStorage` for passwords and secrets.

```javascript
// ✅ CORRECT: Use safeStorage
const encrypted = safeStorage.encryptString(password);
fs.writeFileSync(path, JSON.stringify({ encrypted: encrypted.toString('base64') }));

// Decryption
const stored = JSON.parse(fs.readFileSync(path));
const password = safeStorage.decryptString(Buffer.from(stored.encrypted, 'base64'));
```

**Don't:** Store passwords in plain JSON, localStorage, or cookies

## Testing Security

### Unit Tests
- Test input validation with invalid/edge-case inputs
- Test path normalization
- Test guest window restrictions

### Integration Tests  
- Test full workflows with untrusted input
- Test permission boundaries
- Verify no information leakage

### Code Review
- Security review by second person
- Check all file/process operations
- Verify input validation
- Ensure no shell command construction

## Reporting Security Issues

**Do not** open public issues for security vulnerabilities.

Contact: `security@linsoft.local` with:
1. Description of vulnerability
2. Steps to reproduce
3. Potential impact
4. Suggested fix (optional)

## Resources

- [OWASP Top 10](https://owasp.org/www-project-top-ten/)
- [Electron Security](https://www.electronjs.org/docs/latest/tutorial/security)
- [CWE-22: Path Traversal](https://cwe.mitre.org/data/definitions/22.html)
- [CWE-78: Command Injection](https://cwe.mitre.org/data/definitions/78.html)

## Checklist for Security Reviews

- [ ] All file paths validated with `fs.realpathSync()`
- [ ] No ".." patterns in paths
- [ ] No shell command construction (always use `spawn`, not `exec`)
- [ ] All user input trimmed and type-checked
- [ ] Dangerous file extensions checked
- [ ] Guest windows restricted from sensitive operations
- [ ] Error messages don't leak sensitive info
- [ ] External process arguments passed as array
- [ ] No secrets in plain text storage
- [ ] Tests cover edge cases and security boundaries

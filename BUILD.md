# Linsoft Browser - Build & Installation Guide

## Supported Platforms

- **Windows**: 7+ (via NSIS installer)
- **Debian/Ubuntu**: 10+ (via .deb package)

## Prerequisites

```bash
# Install Node.js 24 LTS
# Install build tools: Python, C++ compiler, make

# Install dependencies
npm install
```

## Building for Windows

### Create Windows Installer (.exe)

```bash
npm run dist:win
```

Output: `dist/Linsoft Browser Setup {version}.exe`

**Requirements:**
- Windows 7 or later
- Administrator rights for installation (optional, can install per-user)
- ~300 MB disk space

**Features:**
- Automatic updates (Squirrel.Windows)
- Desktop shortcut
- Start Menu folder
- File associations (.html, .htm, .pdf)
- Uninstall support

### Create Portable Windows Version

```bash
npm run dist:win-portable
```

Output: `dist/Linsoft-Browser-{version}-portable.exe`

## Building for Debian/Linux

### Create .deb Package

```bash
npm run dist:deb
```

Output: `dist-debian-final/Linsoft-Browser-{version}-amd64.deb`

**Requirements:**
- Debian 10+ or Ubuntu 20.04+
- x86_64 architecture
- ~200 MB disk space

**Features:**
- System integration (desktop entry, mime types)
- Menu integration
- Auto-start support
- Standard Debian uninstall

### Installation

```bash
# Install via apt
sudo apt install ./Linsoft-Browser-*.deb

# Or use dpkg
sudo dpkg -i Linsoft-Browser-*.deb
sudo apt install -f  # Install any missing dependencies
```

### Create APT Repository

```bash
npm run build:apt-repo
```

Hosts .deb packages for apt sources.

## Build Scripts Reference

| Command | Output | Platform |
|---------|--------|----------|
| `npm run dist` | Portable app + installer | Current (Win/Linux) |
| `npm run dist:win` | NSIS installer | Windows |
| `npm run dist:deb` | .deb package | Linux |
| `npm run dist:deb-portable` | Unpacked app folder | Linux |
| `npm run build:apt-repo` | APT repository | Linux |

## Package Contents

### Windows Installer Includes
- Linsoft Browser executable
- Electron runtime
- All app assets
- Tor Expert Bundle (assets/tor)
- Spellcheck dictionaries

### Debian Package Includes
- `/opt/linsoft-browser/` - Application files
- `/usr/bin/linsoft-browser` - Command-line shortcut
- `/usr/share/applications/linsoft-browser.desktop` - Desktop entry
- `/usr/share/icons/` - Application icon
- `/usr/share/mime/` - MIME type definitions

## Development Builds

### Test Build (Don't Package)

```bash
npm start
```

Runs development app without creating installer.

### Create Test Distribution

```bash
npm run pack
```

Creates app folder without installer packaging.

## Release Checklist

Before building for release:

1. ✅ Update version in `package.json`
2. ✅ Run security audit: `npm test`
3. ✅ Test on target platform
4. ✅ Update CHANGELOG.md
5. ✅ Create git tag: `git tag v{version}`
6. ✅ Build installers
7. ✅ Sign Windows installer (requires certificate)
8. ✅ Upload to release server
9. ✅ Update APT repository
10. ✅ Publish release notes

## Signing & Distribution

### Windows Code Signing

```bash
# Requires Authenticode certificate
npm run dist:win -- --certificateFile=cert.pfx --certificatePassword=password
```

### Publishing Updates

Auto-updates check:
- **Windows**: electron-updater + GitHub releases
- **Linux**: Manual .deb upgrades via apt

## Troubleshooting

### "Cannot find module" on Build
```bash
npm install
npm run pack  # Test pack without signing
```

### .deb Installation Fails
```bash
# Check dependencies
sudo apt install -f

# View installation logs
dpkg -l | grep linsoft

# Remove and reinstall
sudo apt remove linsoft-browser
sudo apt install ./Linsoft-Browser-*.deb
```

### Windows Installer Fails
- Run as Administrator
- Check 500 MB disk space available
- Try reboot before retry

## Technical Details

### Windows Build Process
1. Electron Builder creates asar bundle
2. NSIS installer configured via `packaging/installer.nsh`
3. Squirrel.Windows handles updates
4. Code signing (optional)

### Debian Build Process
1. Build unpacked Linux app
2. Create .tar archive with proper permissions
3. Package with control metadata
4. Generate .deb binary package
5. Optional APT repository hosting

## For Maintainers

Release process:
```bash
# Update version
npm version patch  # or minor/major

# Build all platforms
npm run dist:win
npm run dist:deb

# Create release tag
git tag v$(grep version package.json | head -1 | sed 's/.*"version": "\([^"]*\)".*/\1/')

# Upload to GitHub releases
gh release create
```

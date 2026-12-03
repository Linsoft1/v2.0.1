# Linsoft Browser - Installation Guide

## Windows Installation

### Method 1: Installer (Recommended)

1. **Download** `Linsoft Browser Setup.exe` from the release page
2. **Run** the installer
3. **Follow** the installation wizard
4. **Choose** installation location (default: `C:\Program Files\Linsoft Browser`)
5. **Finish** - Application will start automatically

**Requires:** Windows 7 or later, Administrator rights (optional)

### Method 2: Portable Version

1. **Download** `Linsoft-Browser-portable.exe`
2. **Extract** to desired location (can run from USB drive)
3. **Run** `Linsoft Browser.exe`
4. **No installation** required - just delete folder to uninstall

### Uninstall

- **Via Control Panel**: Settings → Apps → Linsoft Browser → Uninstall
- **Via Installer**: Run installer again, select "Uninstall"
- **Manual**: Delete folder from `C:\Program Files\Linsoft Browser`

**Note:** User data (bookmarks, settings, passwords) is stored separately and not deleted by default.

## Linux/Debian Installation

### Prerequisites

- Debian 10+, Ubuntu 20.04+, or compatible
- x86_64 processor
- ~200 MB disk space

### Method 1: .deb Package (Recommended)

```bash
# Download Linsoft-Browser-*.deb

# Install
sudo apt install ./Linsoft-Browser-*.deb

# Or using dpkg
sudo dpkg -i Linsoft-Browser-*.deb

# Install missing dependencies (if any)
sudo apt install -f
```

### Method 2: APT Repository

```bash
# Add repository (if configured)
echo "deb https://repository.linsoft.sk/debian stable main" | sudo tee /etc/apt/sources.list.d/linsoft.list
sudo apt-key adv --keyserver keyserver.ubuntu.com --recv-keys YOUR_KEY

# Update and install
sudo apt update
sudo apt install linsoft-browser
```

### Method 3: Portable Version

```bash
# Extract .tar.gz
tar xzf Linsoft-Browser-portable.tar.gz
cd Linsoft-Browser-portable

# Run directly
./linsoft-browser
```

### Uninstall

```bash
# Remove via apt
sudo apt remove linsoft-browser

# Or via dpkg
sudo dpkg -r linsoft-browser

# Remove configuration (optional)
rm -rf ~/.config/Linsoft\ Browser
```

**Note:** User data is stored in `~/.config/Linsoft Browser/` by default.

## First Run

1. **Launch** the application
2. **Allow** system permissions (camera, microphone) if needed
3. **Review** privacy settings in Settings → Privacy
4. **Set up** bookmarks and home page
5. **Enable** features:
   - Ad blocking (enabled by default)
   - Tracking protection (enabled by default)
   - Tor proxy (optional)

## Troubleshooting

### Windows

#### "Windows protected your PC"
- Click "More info"
- Click "Run anyway"
- This occurs because the installer is not code-signed (use official releases for signed versions)

#### High DPI issues
- Disable DPI scaling per-monitor (Windows 10+)
- Right-click exe → Properties → Compatibility → Change high DPI settings

#### Updates not working
- Check Settings → About for update status
- Auto-updates only work on packaged installations

### Linux

#### "Could not find shared library"
```bash
# Install missing dependencies
sudo apt install libgtk-3-0 libnotify4

# Or install build dependencies
sudo apt-get build-dep linsoft-browser
```

#### "Cannot find Tor"
- Tor is bundled - should work without additional setup
- If missing, check the .deb installation completed successfully
- Reinstall: `sudo apt install --reinstall linsoft-browser`

#### Desktop integration not working
- Manually add to menu: `~/.local/share/applications/linsoft-browser.desktop`
- Update desktop database: `update-desktop-database ~/.local/share/applications/`

## System Integration

### File Associations

**Windows:** Automatically configured for `.html`, `.htm`, `.pdf`

**Linux:** Add manual association:
```bash
xdg-mime default linsoft-browser.desktop text/html
xdg-mime default linsoft-browser.desktop text/plain
xdg-mime default linsoft-browser.desktop application/pdf
```

### Protocol Handler

**linsoft://** protocol supported for:
- `linsoft://start` - Start page
- `linsoft://apps` - App center
- `linsoft://center` - Linsoft Center
- `linsoft://install?url=` - Install web app
- `linsoft://uninstall?url=` - Uninstall web app

## Upgrading

### Windows
- Auto-update available from Settings → About
- Manual: Run new installer over existing installation

### Linux
```bash
sudo apt update
sudo apt upgrade linsoft-browser
```

## Important Notes

⚠️ **Data Directory Locations:**

- **Windows**: `%APPDATA%\Linsoft Browser\` or custom path
- **Linux**: `~/.config/Linsoft Browser/` or via `LINSOFT_BROWSER_USER_DATA` env var

⚠️ **Privacy:**
- Bookmarks and history stored locally
- Passwords encrypted with system keystore
- Tor connections use built-in Tor Expert Bundle
- Download history kept in `Download-history.json`

⚠️ **Security:**
- Keep application updated
- Use Tor for sensitive browsing
- Review permissions in Privacy settings
- Disable dangerous downloads in Settings

## Support

- **Documentation**: Check README.md and BUILD.md
- **Issues**: Report bugs via GitHub Issues
- **Security**: Email security concerns to security@linsoft.sk

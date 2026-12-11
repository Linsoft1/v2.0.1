# Linsoft Browser

Linsoft Browser is a desktop browser for Windows and Linux Debian, focused on a clean interface, quick web access, bookmarks, app installs, and basic privacy controls.

## Features

- Browser tabs and navigation
- Google sign-in popups open in one separate Linsoft window linked to the originating page when popups are allowed. Google may still refuse sign-in in Electron; mobile verification prompts are controlled by Google and the account settings.
- Browser tabs use theme-aware rounded styling, a clear active underline, stable site icons, larger close/audio targets and keyboard focus indicators. Pinned tabs remain compact, loading indicators respect reduced-motion preferences, and the active page is marked for assistive technology.
- Focused tabs support Left/Right arrows and Home/End in their visible order, and Delete or middle-click to close. Pinned/locked tabs retain their close protection; accessible names and tooltips include pinned, locked and muted states.
- When tabs overflow, the tab strip scrolls horizontally without a visible scrollbar and brings the selected tab into view. New-tab and window controls stay outside the scrolling area.
- Window controls use consistent SVG icons, larger focusable targets and a distinct close highlight. Maximize/restore, full-screen and always-on-top indicators reflect actual Electron window events rather than guessing from clicks.
- Address suggestions identify bookmark/history/open-tab sources, match multi-word names without diacritics and show keyboard hints. Matching open tabs activate directly; unmatched queries can be searched. Connection details distinguish HTTP, HTTPS and internal content without claiming HTTPS guarantees a trustworthy site.
- A branded Linsoft warning appears directly inside the affected tab when connecting to local devices with untrusted HTTPS certificates, including private IPv4/IPv6 and `.local` addresses. It hides URL paths and query data, focuses the safe return action, explains common certificate errors, and exposes technical details accessibly. Explicit approval temporarily permits certificate errors only for the same local device's HTTPS/WSS resources on any port in that tab; the in-memory approval clears when navigating to another device and is never stored on disk.
- Optional USB camera auto-start is off by default. When enabled in Privacy settings, Linsoft authorizes its internal page to identify camera devices without starting capture; connecting a new video input opens a dedicated camera tab with a visible live indicator and stop control. The video-only capture stops when switching tabs, and camera access is never granted to websites.
- Privacy settings also offer explicit camera and microphone tests. The camera test shows a temporary preview; the microphone test displays an input-level meter. Both tests stop when leaving settings or switching tabs, and their narrowly scoped internal permissions are released when stopped.
- The browser menu has grouped tools, consistent icons and shortcut hints, with direct entries for Linsoft Chat and Linsoft Office. The searchable open-tab overview (Ctrl+Shift+A) follows visible tab order and supports arrows, Enter and Escape.
- Bookmarks and history offer combined name/address search, sorting and result counts. The bookmark library uses responsive cards with site icons, readable site labels, quick-access pin controls and a helpful first-use empty state. History can be filtered by date range, groups visits by day, shows recent-activity summaries, and supports undo after removing one or all entries; bookmark actions retain their original targets after sorting/filtering.
- The bookmarks bar scrolls horizontally when it overflows, with discoverable left/right controls, mouse-wheel support, keyboard-accessible bookmark buttons and a clear empty state.
- The start page has a responsive weather card using the device location only after permission; first-use instructions explain how to start the lookup and allow location access. Coordinates are rounded to roughly 1 km and sent to Open-Meteo for current conditions. The approximate location and last forecast are cached locally for quick display and offline fallback. Refreshing weather does not re-request location; a separate action changes it. The card shows temperature, conditions, humidity, wind, daily high/low and the forecast update time. Settings can hide weather, the footer or individual quick-access links without deleting bookmarks or saved favorites.
- The toolbar's labeled Tools control remains discoverable when its extra buttons are collapsed, including at narrower window sizes.
- Appearance settings include dark, light and Glass Blue themes, compact chrome and three browser-interface text sizes; web page zoom remains independent.
- Named tab groups retain their color/name in the restored session, can be renamed together, and can be closed as a group from the tab context menu.
- The connection panel lists permissions for the active site. Clearing that site's cookies and storage requires confirmation and is restricted in the main process to the actual active HTTP(S) origin; matching saved permissions are cleared too.
- Bookmarks and history
- Home/start page
- Branded loading and connection-error screens with the Linsoft Browser logo, retry and address-check actions; committed pages can appear before all resources finish loading, while the tab loading indicator remains active
- Stop loading from the toolbar or loading screen; a per-tab warning appears after 15 seconds and clears when loading stops
- Connection-error screens offer Home and expandable technical details; onion loading shows the live Tor proxy state (manual proxies are not reported as verified Tor)
- Web app installation support
- Drag an unlocked web or local-file tab outside the tab strip to move it into a new Linsoft Browser window; the source tab closes only after the target confirms the transfer.
- Download history can be cleared with confirmation without hiding active downloads or deleting files already saved on disk.
- App center
- Integrated App Center uses the full tab area with a responsive catalog grid and page scrolling
- Settings use the full tab area, with a sidebar on large windows and horizontal section navigation on smaller windows
- The Settings page hides its scrollbar while retaining mouse-wheel, touchpad and keyboard scrolling.
- The Settings logo has a softly glowing light ring that follows its rounded frame; reduced-motion preferences keep it static.
- About uses the official Linsoft logo with the same light frame in a responsive app identity card.
- License terms in About are presented as numbered, responsive blocks with larger text, headings and framed icons, without changing the existing terms.
- Updates includes a branded installed-version card and notification, explicit checking/error/ready states and accessible download progress. Preview and development builds report update unavailability rather than claiming to be current; installation requires the packaged Windows app.
- Update states use distinct icons and accents, errors offer retry, and the last check time is displayed when supplied by the updater.
- In the installed Windows build, optional automatic installation downloads available updates and displays a 60-second restart warning. It is off by default and requires automatic checking for scheduled checks; the restart can be postponed for the current version and is also postponed if the computer sleeps or locks while the warning is open. Unsaved website data and additional windows may not be restored. An update postponed this way may still install when the app is closed, as before. Linsoft Runtime uses its separate update flow.
- Chromium parallel downloading is enabled before startup for eligible website downloads. Actual speed depends on the server and connection; application updates use a separate updater.
- Run `npm run test:auto-update` on Windows for an isolated Electron integration test using a simulated updater; it does not install a real update.
- Advanced settings are grouped into protection, downloads, tabs, language/measurement tools and Tor/proxy, with keyboard-accessible section shortcuts. Existing controls retain their save and immediate-action behavior.
- Advanced groups can be collapsed individually or all at once without losing edits. Search results and section shortcuts reopen the relevant group automatically.
- Tor/proxy has separate live connection cards, labeled SOCKS fields and a distinct hosting section. Manual proxy actions apply immediately; hosting shares the selected folder independently of Tor browsing.
- OpenVPN includes labeled profile/connection cards and a larger keyboard-accessible log with a display-only clear action. Saved profile names appear when opening settings; cancelling profile selection keeps the previous profile.
- OpenVPN requires a selected profile before connecting, prevents duplicate connection requests, and supports cancelling an in-progress connection. Disconnecting waits for the client to exit; state messages do not claim a connection before client confirmation.
- Advanced group expansion is remembered locally across settings reopening and app restarts, independently of saved browser preferences.
- Downloads has active/completed totals, responsive status cards, accessible progress (including unknown-size transfers), size/speed details and per-file folder shortcuts.
- Downloads includes a searchable file list combined with status filters, summary tiles and contextual empty states. Failed/cancelled transfers have distinct indicators; displayed speeds are labeled as averages. Removing an entry is labeled as history-only, not deletion from disk.
- The Downloads panel hides its scrollbar while retaining mouse-wheel, touchpad and keyboard scrolling.
- Settings include accent-insensitive search, explicit save/discard controls, preserved drafts when switching tabs, and a separate live Tor/manual-proxy/OpenVPN overview. Leaving an edited settings page requires confirmation; section changes keep edits. Theme changes apply after saving, while connection actions apply immediately.
- Settings navigation includes section descriptions and keyboard focus indicators; theme-aware cards and connection indicators improve readability. The sticky save/discard bar follows all settings, including management controls.
- App Center dashboard includes the Linsoft logo, live app/favorite totals, section shortcuts and an accessible filtered catalog result count
- Downloads panel
- OpenVPN support
- Built-in Tor Expert Bundle for static onion hosting
- Linux `.deb` package and custom Electron AppImage installer

## Requirements

- Node.js 24 LTS
- npm
- Electron dependencies via `npm install`

## Install dependencies

```powershell
npm install
```

## Run the app

```powershell
npm start
```

## Android app

The separate native Android app is in [`android/`](./android/). Open that folder in Android Studio, allow Gradle sync, then run the `app` configuration on a device/emulator or use **Build > Build App Bundle(s) / APK(s) > Build APK(s)**. The debug APK is written to `android/app/build/outputs/apk/debug/app-debug.apk`.

The Android version uses the device's Android System WebView. It includes navigation, configurable home page/search/theme, tabs, bookmarks, history, sharing, file selection, downloads and controls to clear browsing data. User-initiated popup windows open as separate tabs; camera and microphone access are not granted to websites. It is not a feature-for-feature port of the desktop browser; Tor, VPN and Linsoft app installation are not included. GitHub Actions builds a test APK signed with a debug key when Android files change on `main`; its workflow artifact is retained for 14 days. The APK currently offered on the website is a separate published snapshot and does not update automatically.

For a signed release, keep your keystore outside the repository and configure all four environment variables before running `gradle assembleRelease` in `android/`: `LINSOFT_ANDROID_KEYSTORE` (absolute file path), `LINSOFT_ANDROID_STORE_PASSWORD`, `LINSOFT_ANDROID_KEY_ALIAS`, and `LINSOFT_ANDROID_KEY_PASSWORD`. Gradle fails if only some values are set; with none set, a release build is unsigned. Use the same securely backed-up release key for subsequent versions. Never commit keys or passwords. A release signed with a different key cannot update the existing debug APK in place.

Run `gradle testDebugUnitTest` in `android/` for the local Android tests and `gradle connectedDebugAndroidTest` with a connected Android device or emulator for instrumentation tests. Also manually check navigation, tabs, HTTP warnings, site data clearing, file selection, downloads and user-initiated popups on devices. Some sign-in providers may refuse authentication inside Android WebView.

The optional Android domain blocker uses an offline snapshot of [Steven Black's ad-hoc hosts list](https://github.com/StevenBlack/hosts/blob/cf322a4e027c4267fc9e1e1c88c0bb8d6bc45ef3/data/StevenBlack/hosts) (MIT license included in the app assets). It blocks matching HTTP(S) subresource domains, not top-level navigations; it cannot block every ad or tracker, including requests outside WebView's interception. It can affect site functionality and can be disabled in settings. The list is updated only with the app.

The optional dark website setting applies to newly opened tabs. Sites can provide their own dark appearance; Android System WebView may also darken other pages when supported and allowed by the site.

The Android browser chrome adapts to narrow screens and includes light and dark themes. The tab overview highlights the active tab and keeps page titles, addresses and close controls separate.

## Build the Windows installer

```powershell
npm.cmd run build:installer
```

The setup uses a custom Electron window and a silent, per-user NSIS backend for file installation, shortcuts, upgrades and uninstall support. The build also writes `dist/latest.yml` and the separate `Linsoft-Browser-Update-<version>.exe` used by the browser's in-app updater.

## Validate the project

```powershell
& "C:\Users\Martin\AppData\Local\Microsoft\WinGet\Packages\OpenJS.NodeJS.LTS_Microsoft.Winget.Source_8wekyb3d8bbwe\node-v24.19.0-win-x64\npm.cmd" test
```

The live Tor hosting smoke test is separate because it requires a working Tor network connection. It uses an isolated temporary Tor data directory and an automatically selected local SOCKS port; it does not reuse or unlock another Tor instance's data:

```powershell
npm run test:tor
```

Navigation UI checks launch isolated Electron profiles for both tab engines, verify the real 15-second slow-load threshold, stopping website requests, error recovery, controlled Tor status updates, settings search, saved/discarded drafts, tab-switch preservation, departure/close guards, remembered advanced groups, VPN button availability, the OpenVPN status API, and real downloads from a local test website. Downloads are checked for saved contents, completed progress, unknown-size progress, failure filtering and clearing history while preserving active downloads. VPN process lifecycle tests in `npm test` use controlled process events without changing network routing. Neither suite establishes a real VPN connection or downloads a packaged application update:

```powershell
npm run test:navigation
```

Stopping an onion navigation cancels that tab's pending navigation, not the shared Tor service used by other tabs.

## Onion chat 1:1

Open Settings > Advanced > Tor Hosting and choose **Otvoriť chat** to open the dedicated Onion Chat tab. One person creates an invitation and shares it privately by QR code or link; the other can scan it with **Naskenovať QR** or paste it. Camera access is requested only for scanning or a call and is released when that action ends. The invitation accepts one guest, expires after 15 minutes if unused, and can be replaced with **Vytvoriť novú pozvánku** after expiry. Both participants must keep Linsoft Browser running. The app retries interrupted Tor connections with increasing delays and restarts a failed Tor transport while retaining the in-memory room. Chat messages, delivery/read receipts, and active file transfers are held in memory only; stopping the chat or closing the app clears them. Messages show sent, delivered, and read status. Read receipts are sent only while the recipient's Onion Chat tab is active and visible. Attachments are end-to-end encrypted in 24 KiB chunks and limited to 2 MiB; the recipient explicitly chooses **Uložiť súbor**, and files are never opened automatically. Both participants can enable **Video hovor** for an end-to-end encrypted, video-only feed relayed through Tor; it has a low frame rate and no audio, and does not use direct WebRTC connections. Only the latest frame is kept in memory. The invitation contains the room access token and encryption key, so treat it like a password. A new invitation is required after the host restarts the app.

Linsoft Browser opens existing local PDF files in its embedded viewer. PDF opening uses the Chromium viewer inside an isolated webview; the PDF plugin is enabled only for PDF URLs.

## Build Debian package

```powershell
node tools/build-deb.cjs
```

## Build Linux installers

Run this on Linux (the release workflow uses Ubuntu). The command builds and verifies the native `.deb`, then packages it inside the custom Electron AppImage setup. The AppImage uses the system PolicyKit dialog for administrator authorization; it never asks for the password in its own window.

```sh
npm run build:installer:linux -- --publish never
```

Outputs: `dist-debian-final/Linsoft-Browser-<version>-amd64.deb` and `dist/Linsoft-Browser-Setup-<version>-amd64.AppImage`.

## Verify Debian package

```powershell
node tools/verify-deb.cjs
```

## Linsoft package (.lsr) and Linsoft Runtime

> `.lsr` (Linsoft Runtime package) is for Windows and regular Linux only. Do not confuse it with `.lsa`, the native app format of **Linsoft OS Core** (`manifest.ini` + `bin/app`), which has its own Linsoft Browser in the Core OS app catalog. Linsoft OS Core cannot run the Electron browser: its "Linux pre Core" layer has no display server.

The whole browser can also be distributed as one signed, cross-platform file `Linsoft-Browser-<version>.lsr`. It is a ZIP archive with `manifest.json` (SHA-256 of every file), `signature.sig` (Ed25519 over the manifest) and the application files, including the Tor binaries for Windows and Linux.

Users install **Linsoft Runtime** once (`dist-runtime/Linsoft-Runtime-Setup-<version>.exe`, or the `.deb`). It registers `.lsr`, verifies the signature and every file hash, installs into `%LOCALAPPDATA%\Linsoft\Runtime` (Linux: `~/.local/share/linsoft-runtime`), and starts the browser from there. It keeps the previous version and automatically switches back to it when a new version fails to start twice (or manually with `"Linsoft Runtime" --rollback`). In runtime mode, update checks look for the `.lsr` asset on the latest GitHub release instead of using `electron-updater`.

```powershell
npm run lsr:keygen          # once: private key in ~/.linsoft/lsa-signing-key.pem (BACK IT UP), public key → runtime/trusted-keys.json
npm run build:lsr           # dist-lsr/Linsoft-Browser-<version>.lsr  (--platform win32|linux for a smaller single-platform package)
npm run build:runtime       # dist-runtime/Linsoft-Runtime-Setup-<runtime version>.exe
npm run build:runtime:linux # dist-runtime/Linsoft-Runtime-<runtime version>-amd64.deb
npm run runtime             # development runtime (LINSOFT_RUNTIME_HOME overrides the install folder)
npm run test:lsr            # end-to-end test of the built .lsr (add -- --skip-tor without network)
```

`test:lsr` checks the signature and every file hash, refuses damaged/foreign packages, installs the package through the runtime like a double-click, starts the browser and checks its features (including Tor from the package), starts it with the packaged runtime from `dist-runtime`, and verifies automatic rollback. It uses a temporary runtime folder and profile, so real user data is not touched.

Never commit the private key. A runtime only trusts keys listed in `runtime/trusted-keys.json` at the time it was built, so losing the key means users must reinstall the runtime.

## Release state

Stable version 2.1.2 is published on [GitHub Releases](https://github.com/Linsoft1/v2.0.1/releases/tag/v2.1.2). The Windows installer, native Debian package, and custom AppImage setup are available; see [RELEASE_CHECKLIST.md](./RELEASE_CHECKLIST.md) for the remaining manual validation status.

## Notes

The shell environment used during verification did not have `npm` on PATH in one session, but the project itself passed validation when run with the explicit npm path. The core app and packaging flow are therefore considered valid.

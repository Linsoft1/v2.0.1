# Linsoft Browser Release Checklist

## Current Release: 2.1.2 (published 2026-12-05)

- Local `npm test` and the navigation integration suite passed, including progressive page rendering in both tab engines.
- The automatic-update warning and restart were tested with a simulated updater. A real update of an installed Windows build has not been verified.
- [GitHub Actions](https://github.com/Linsoft1/v2.0.1/actions/runs/47532526558) passed tests, Windows and Linux builds, Debian archive verification and release publication. The release includes the Windows installer and updater, update feed and blockmap, Debian package, and AppImage installer.
- Interactive installation remains unverified; the Windows installer is unsigned unless signing is configured.

## Previous Release: 2.1.1 (published 2026-12-05)

- `npm test` (94 tests) and the navigation integration suite passed locally.
- [GitHub Actions](https://github.com/Linsoft1/v2.0.1/actions/runs/47526052471) passed its tests, Windows and Linux builds, and release publication. The release includes the Windows installer and updater, update feed and blockmap, Debian package, and AppImage installer. The website lists the release's GitHub-reported SHA-256 digests.
- The Google sign-in popup preserves the originating page connection in local integration tests, but a real Google/Reddit account login and mobile verification remain unverified. Google may refuse sign-in in Electron.
- The Windows installer remains unsigned unless signing is configured. Interactive installation, the packaged Windows updater, Tor, and GitHub Pages deployment remain unverified.

## Previous Release: 2.1.0 (published 2026-12-05)

- The stable `2.1.0` release was published after all GitHub Actions release jobs passed.
- The Windows installer has a custom Electron interface and uses a silent per-user NSIS backend for installation, shortcuts, upgrades and uninstall support. The backend also produces the `latest.yml` update feed.
- The Windows installer, native Debian/Ubuntu amd64 package, and custom Electron AppImage setup were built and uploaded by the [successful release workflow](https://github.com/Linsoft1/v2.0.1/actions/runs/47516033739). Linux CI validated the Debian package before embedding it in the AppImage.
- The Windows installer is unsigned unless signing is configured; the publisher warning must remain disclosed on the website.
- The public website has the published asset hashes. Manual navigation, Tor, and installed-app checks below remain unverified and should not be described as passed.

## 2.1.0 Release Gate

- [x] `npm test` passes locally (92 tests).
- [x] `npm ci` succeeds on both Windows and Linux runners.
- [ ] `npm run test:navigation` passes for both tab engines (last local run timed out waiting for navigation UI).
- [ ] `npm run test:tor` passes against a separate guest process.
- [x] Local custom Electron installer builds together with its NSIS update backend.
- [x] Windows installer builds in the release workflow.
- [x] The Windows installer is unsigned and the website discloses the publisher warning.
- [ ] Verify the signature if a signing certificate is configured for the release workflow.
- [x] Local Debian package builds and passes `node tools/verify-deb.cjs`.
- [x] Debian package builds and passes verification; the custom AppImage setup builds in the Linux release workflow.
- [x] GitHub Release contains the Windows installer, `latest.yml`, blockmap, Debian package, and AppImage setup.
- [x] Final SHA-256 hashes match the published artifacts and are added to the website.
- [ ] GitHub Pages deployment completes and links to the 2.1.0 release assets.
- [ ] Install the Windows package and verify Settings > Updates, manual check, download progress, and restart/install behavior.
- [ ] Install two copies, create and join a chat invitation, exchange messages, then verify stopping the host disconnects the guest.

## Windows Installer Validation

Run installer tests in a disposable Windows VM or test account, not on a primary workstation.

- [ ] Confirm the complete custom Electron window, location picker, progress state and completion view.
- [ ] Close before starting installation; verify no files, shortcuts, or registry entries were changed.
- [ ] Perform a clean per-user install and verify shortcuts are created only for that user and the NSIS wizard remains hidden.
- [ ] Upgrade an existing per-user install and verify its data and install path are preserved.
- [ ] Uninstall the per-user install and verify only that installation is removed.
- [ ] Verify `latest.yml` points to the separate NSIS update executable and in-app updates still work.

## Windows Code Signing

- Configure electron-builder signing with the protected `CSC_LINK` and `CSC_KEY_PASSWORD` CI secrets when a valid signing certificate is available.
- Never commit certificates, private keys, or signing passwords. Without a configured certificate, the Windows installer remains unsigned and must be disclosed as such.

## Local Commands

```sh
npm ci
npm test
npm run test:navigation
npm run build:installer
npm run build:linux
node tools/build-deb.cjs
node tools/verify-deb.cjs
npm run build:installer:linux -- --publish never
```

## Expected Artifacts

- Windows: `dist/Linsoft-Browser-Setup-2.1.2.exe`, `dist/Linsoft-Browser-Update-2.1.2.exe`, `dist/latest.yml`, and the update executable's blockmap
- Debian: `Linsoft-Browser-2.1.2-amd64.deb` and `Linsoft-Browser-Setup-2.1.2-amd64.AppImage`

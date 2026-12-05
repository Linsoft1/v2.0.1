# Linsoft Browser Release Checklist

## Current Release: 2.1.0 (stable preparation; not published)

- The package version is stable `2.1.0`; this preparation has not been published.
- The Windows installer has a custom Electron interface and uses a silent per-user NSIS backend for installation, shortcuts, upgrades and uninstall support. The backend also produces the `latest.yml` update feed.
- The Windows installer, native Debian/Ubuntu amd64 package, and custom Electron AppImage setup are built by the GitHub Actions release workflow. Linux CI validates the Debian package before embedding it in the AppImage.
- The Windows installer is unsigned unless signing is configured; the publisher warning must remain disclosed on the website.
- Publish only after both platform builds pass, final artifact hashes are added to the website, and all release gates below are complete.

## Release Gate

- [x] `npm test` passes locally (92 tests).
- [ ] `npm ci` succeeds on both Windows and Linux runners.
- [ ] `npm run test:navigation` passes for both tab engines (last local run timed out waiting for navigation UI).
- [ ] `npm run test:tor` passes against a separate guest process.
- [x] Local custom Electron installer builds together with its NSIS update backend.
- [ ] Windows installer builds in the release workflow.
- [x] The Windows installer is unsigned and the website discloses the publisher warning.
- [ ] Verify the signature if a signing certificate is configured for the release workflow.
- [x] Local Debian package builds and passes `node tools/verify-deb.cjs`.
- [ ] Debian package builds and passes verification; the custom AppImage setup builds in the Linux release workflow.
- [ ] GitHub Release contains the Windows installer, `latest.yml`, blockmap, Debian package, and AppImage setup.
- [ ] Final SHA-256 hashes match the published artifacts and are added to the website.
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

- Windows: `dist/Linsoft-Browser-Setup-2.1.0.exe`, `dist/Linsoft-Browser-Update-2.1.0.exe`, `dist/latest.yml`, and the update executable's blockmap
- Debian: `Linsoft-Browser-2.1.0-amd64.deb` and `Linsoft-Browser-Setup-2.1.0-amd64.AppImage`

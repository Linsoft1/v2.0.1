const fs = require('node:fs');
const os = require('node:os');
const path = require('node:path');
const { spawnSync } = require('node:child_process');
const electron = require('electron');

if (process.platform !== 'win32') {
  console.log('Automatic update Electron integration test requires Windows.');
  process.exit(0);
}
const profile = fs.mkdtempSync(path.join(os.tmpdir(), 'linsoft-update-test-'));
try {
  const result = spawnSync(electron, [path.join(__dirname, '..', 'tests', 'automatic-update-electron-fixture.cjs')], {
    env: { ...process.env, LINSOFT_DEV_LAUNCH: '0', LINSOFT_BROWSER_USER_DATA: profile },
    stdio: 'inherit',
    timeout: 30000
  });
  if (result.error) throw result.error;
  if (result.status !== 0) process.exitCode = result.status || 1;
} finally {
  fs.rmSync(profile, { recursive: true, force: true });
}

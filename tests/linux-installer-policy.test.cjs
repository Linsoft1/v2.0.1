'use strict';

const test = require('node:test');
const assert = require('node:assert/strict');
const { APT_GET_PATH, PKEXEC_PATH, buildLinuxInstallCommand } = require('../installer-app/lib/linux-installer-policy.cjs');

test('Linux installer runs apt-get through PolicyKit without a shell', () => {
  const command = buildLinuxInstallCommand('/tmp/Linsoft Browser.deb');
  assert.equal(command.executable, PKEXEC_PATH);
  assert.deepEqual(command.args, [
    APT_GET_PATH,
    'install',
    '-y',
    '--',
    '/tmp/Linsoft Browser.deb'
  ]);
});

test('Linux installer rejects invalid Debian package paths', () => {
  assert.throws(() => buildLinuxInstallCommand('relative-package.deb'), /absolútnu cestu/);
  assert.throws(() => buildLinuxInstallCommand('/tmp/package.rpm'), /absolútnu cestu/);
  assert.throws(() => buildLinuxInstallCommand('/tmp/package\0.deb'), /absolútnu cestu/);
});

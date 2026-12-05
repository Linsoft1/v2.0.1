'use strict';

const path = require('node:path');

const PKEXEC_PATH = '/usr/bin/pkexec';
const APT_GET_PATH = '/usr/bin/apt-get';

function buildLinuxInstallCommand(packagePath) {
  if (
    typeof packagePath !== 'string'
    || !path.posix.isAbsolute(packagePath)
    || path.posix.extname(packagePath) !== '.deb'
    || packagePath.includes('\0')
  ) {
    throw new TypeError('Zadajte absolútnu cestu k Debian balíku.');
  }

  return {
    executable: PKEXEC_PATH,
    args: [APT_GET_PATH, 'install', '-y', '--', packagePath]
  };
}

module.exports = { APT_GET_PATH, PKEXEC_PATH, buildLinuxInstallCommand };

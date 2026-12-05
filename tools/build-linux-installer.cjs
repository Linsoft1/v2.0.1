'use strict';

const fs = require('node:fs');
const path = require('node:path');
const { spawnSync } = require('node:child_process');

const root = path.resolve(__dirname, '..');
const installerDirectory = path.join(root, 'installer-app');
const resourcesDirectory = path.join(installerDirectory, 'build-resources');
const browserPackage = require(path.join(root, 'package.json'));
const installerPackage = require(path.join(installerDirectory, 'package.json'));
const builderCli = path.join(root, 'node_modules', 'electron-builder', 'cli.js');
const appBundle = path.join(root, 'dist', 'linux-unpacked');
const debianDirectory = path.join(root, 'dist-debian-final');
const debianBundle = path.join(debianDirectory, 'linux-unpacked');
const debianArtifact = path.join(debianDirectory, `Linsoft-Browser-${browserPackage.version}-amd64.deb`);
const appImageOutput = path.resolve(installerDirectory, '../dist-installer-app-linux');
const finalAppImage = path.join(root, 'dist', `Linsoft-Browser-Setup-${browserPackage.version}-amd64.AppImage`);
const stagedPackage = path.join(resourcesDirectory, 'Linsoft-Browser.deb');
const stagedIcon = path.join(resourcesDirectory, 'linsoft-icon.png');
const forwardedBuilderArguments = process.argv.slice(2);

function runBuilder(args, cwd) {
  const builderArguments = [...args, ...forwardedBuilderArguments];
  if (!builderArguments.includes('--publish') && !builderArguments.some(argument => argument.startsWith('--publish='))) {
    builderArguments.push('--publish', 'never');
  }

  const result = spawnSync(process.execPath, [builderCli, ...builderArguments], { cwd, stdio: 'inherit' });
  if (result.error) throw result.error;
  if (result.status !== 0) throw new Error(`electron-builder failed with exit code ${result.status}.`);
}

function runNodeScript(scriptPath) {
  const result = spawnSync(process.execPath, [scriptPath], { cwd: root, stdio: 'inherit' });
  if (result.error) throw result.error;
  if (result.status !== 0) throw new Error(`${path.basename(scriptPath)} failed with exit code ${result.status}.`);
}

function assertVersionAlignment() {
  if (browserPackage.version !== installerPackage.version) {
    throw new Error(`Installer version ${installerPackage.version} does not match browser version ${browserPackage.version}.`);
  }
}

function main() {
  assertVersionAlignment();
  if (process.platform !== 'linux' || process.arch !== 'x64') {
    throw new Error('Build the Debian package and AppImage installer on a Linux x64 host.');
  }
  if (!fs.existsSync(builderCli)) throw new Error('electron-builder is missing. Install the project dependencies first.');

  runBuilder(['--linux', 'dir'], root);
  if (!fs.existsSync(appBundle)) throw new Error('The unpacked Linux browser bundle was not created.');

  fs.mkdirSync(debianDirectory, { recursive: true });
  fs.rmSync(debianBundle, { recursive: true, force: true });
  fs.cpSync(appBundle, debianBundle, { recursive: true });
  runNodeScript(path.join(root, 'tools', 'build-deb.cjs'));
  runNodeScript(path.join(root, 'tools', 'verify-deb.cjs'));

  fs.mkdirSync(resourcesDirectory, { recursive: true });
  try {
    fs.copyFileSync(debianArtifact, stagedPackage);
    fs.copyFileSync(path.join(root, 'assets', 'linsoft-icon-256.png'), stagedIcon);
    fs.rmSync(appImageOutput, { recursive: true, force: true });
    fs.rmSync(finalAppImage, { force: true });
    runBuilder(['--linux', 'AppImage', '--config', 'electron-builder-linux.json'], installerDirectory);

    const appImages = fs.existsSync(appImageOutput)
      ? fs.readdirSync(appImageOutput).filter(name => name.endsWith('.AppImage'))
      : [];
    if (appImages.length !== 1) {
      throw new Error(`Expected one AppImage in ${appImageOutput}, found ${appImages.length}.`);
    }

    fs.mkdirSync(path.dirname(finalAppImage), { recursive: true });
    fs.copyFileSync(path.join(appImageOutput, appImages[0]), finalAppImage);
    fs.chmodSync(finalAppImage, 0o755);
  } finally {
    for (const file of [stagedPackage, stagedIcon]) {
      if (fs.existsSync(file)) fs.rmSync(file);
    }
    if (fs.existsSync(resourcesDirectory) && fs.readdirSync(resourcesDirectory).length === 0) {
      fs.rmdirSync(resourcesDirectory);
    }
  }

  console.log(`Created ${path.relative(root, debianArtifact)}`);
  console.log(`Created ${path.relative(root, finalAppImage)}`);
}

try {
  main();
} catch (error) {
  console.error(error.message);
  process.exitCode = 1;
}

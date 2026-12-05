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
const backendArtifact = path.join(root, 'dist', `Linsoft-Browser-Update-${browserPackage.version}.exe`);
const stagedBackend = path.join(resourcesDirectory, 'Linsoft-Browser-Update.exe');
const stagedIcon = path.join(resourcesDirectory, 'linsoft-icon.ico');
const installerArtifact = path.join(root, 'dist-installer-app', `Linsoft-Browser-Setup-${installerPackage.version}.exe`);
const finalArtifact = path.join(root, 'dist', `Linsoft-Browser-Setup-${browserPackage.version}.exe`);
const forwardedBuilderArguments = process.argv.slice(2);

function runBuilder(args, cwd) {
  const result = spawnSync(process.execPath, [builderCli, ...args, ...forwardedBuilderArguments], { cwd, stdio: 'inherit' });
  if (result.error) throw result.error;
  if (result.status !== 0) throw new Error(`electron-builder failed with exit code ${result.status}.`);
}

function assertVersionAlignment() {
  if (browserPackage.version !== installerPackage.version) {
    throw new Error(`Installer version ${installerPackage.version} does not match browser version ${browserPackage.version}.`);
  }
}

function main() {
  assertVersionAlignment();
  if (!fs.existsSync(builderCli)) throw new Error('electron-builder is missing. Install the project dependencies first.');

  runBuilder(['--win', 'nsis', '--config', 'packaging/installer-backend.json'], root);

  if (!fs.existsSync(backendArtifact)) throw new Error('The silent NSIS backend was not created.');
  fs.mkdirSync(resourcesDirectory, { recursive: true });

  try {
    fs.copyFileSync(backendArtifact, stagedBackend);
    fs.copyFileSync(path.join(root, 'assets', 'linsoft-icon.ico'), stagedIcon);
    runBuilder(['--win', 'portable', '--config', 'electron-builder.json'], installerDirectory);
    if (!fs.existsSync(installerArtifact)) throw new Error('The custom Windows installer application was not created.');
    fs.mkdirSync(path.dirname(finalArtifact), { recursive: true });
    fs.copyFileSync(installerArtifact, finalArtifact);
  } finally {
    for (const file of [stagedBackend, stagedIcon]) {
      if (fs.existsSync(file)) fs.rmSync(file);
    }
    if (fs.existsSync(resourcesDirectory) && fs.readdirSync(resourcesDirectory).length === 0) {
      fs.rmdirSync(resourcesDirectory);
    }
  }

  console.log(`Created ${path.relative(root, finalArtifact)}`);
}

try {
  main();
} catch (error) {
  console.error(error.message);
  process.exitCode = 1;
}

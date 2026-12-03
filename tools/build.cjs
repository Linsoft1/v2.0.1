#!/usr/bin/env node
/**
 * Linsoft Browser Build System
 * Unified build script for Windows and Debian packages
 */

const fs = require('fs');
const path = require('path');
const { execSync, spawn } = require('child_process');
const os = require('os');

const root = path.resolve(__dirname);
const pkg = JSON.parse(fs.readFileSync(path.join(root, 'package.json'), 'utf8'));
const version = pkg.version;
const platform = process.argv[2] || process.platform;
const target = process.argv[3] || 'all';

console.log(`📦 Linsoft Browser v${version}`);
console.log(`🖥️  Platform: ${platform}`);
console.log(`🎯 Target: ${target}\n`);

function run(cmd, args = [], opts = {}) {
  console.log(`▶️  ${cmd} ${args.join(' ')}`);
  return new Promise((resolve, reject) => {
    const child = spawn(cmd, args, {
      cwd: root,
      stdio: 'inherit',
      ...opts,
    });
    child.on('error', reject);
    child.on('exit', (code) => {
      if (code === 0) resolve();
      else reject(new Error(`Command failed with code ${code}`));
    });
  });
}

async function buildWindows() {
  console.log('\n🪟 Building for Windows...');

  if (target === 'installer' || target === 'all') {
    await run('npx', ['electron-builder', '--win', 'nsis', '-p', 'never']);
    console.log(`✅ Windows installer: dist/Linsoft Browser Setup ${version}.exe`);
  }

  if (target === 'portable' || target === 'all') {
    await run('npx', ['electron-builder', '--win', 'portable', '-p', 'never']);
    console.log(`✅ Portable: dist/Linsoft-Browser-${version}.exe`);
  }
}

async function buildDebian() {
  console.log('\n🐧 Building for Debian/Linux...');

  if (target === 'unpacked' || target === 'all') {
    await run('npx', ['electron-builder', '--linux', 'dir', '-p', 'never']);
    console.log(`✅ Unpacked: dist-debian-final/linux-unpacked/`);
  }

  if (target === 'deb' || target === 'all') {
    // Build unpacked first if not already done
    if (!fs.existsSync(path.join(root, 'dist-debian-final', 'linux-unpacked'))) {
      await run('npx', ['electron-builder', '--linux', 'dir', '-p', 'never']);
    }

    // Build .deb package
    console.log('📦 Creating .deb package...');
    await run('node', ['tools/build-deb.cjs']);
    console.log(`✅ Debian package: dist-debian-final/Linsoft-Browser-${version}-amd64.deb`);
  }
}

async function buildAll() {
  if (platform === 'win32' || platform === 'windows') {
    await buildWindows();
  } else if (platform === 'linux' || platform === 'debian') {
    await buildDebian();
  } else if (platform === 'all' || platform === 'both') {
    console.log('⚠️  Cross-platform builds require platform-specific tools');
    console.log('   Run on Windows: npm run build:win');
    console.log('   Run on Linux:   npm run build:deb');
  } else {
    throw new Error(`Unknown platform: ${platform}`);
  }
}

buildAll()
  .then(() => {
    console.log('\n✨ Build complete!');
    console.log('\n📋 Built artifacts:');
    if (platform === 'win32' || platform === 'windows') {
      console.log('   - dist/Linsoft Browser Setup {version}.exe');
      console.log('   - dist/Linsoft-Browser-{version}.exe (portable)');
    } else {
      console.log('   - dist-debian-final/Linsoft-Browser-{version}-amd64.deb');
    }
  })
  .catch((err) => {
    console.error('\n❌ Build failed:', err.message);
    process.exit(1);
  });

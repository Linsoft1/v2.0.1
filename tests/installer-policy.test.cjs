'use strict';

const test = require('node:test');
const assert = require('node:assert/strict');
const { buildBackendArguments, normalizeInstallDirectory } = require('../installer-app/lib/installer-policy.cjs');

const testEnvironment = {
  WINDIR: 'C:\\Windows',
  ProgramFiles: 'C:\\Program Files',
  'ProgramFiles(x86)': 'C:\\Program Files (x86)'
};

test('installer normalizes a per-user destination with spaces', () => {
  const destination = normalizeInstallDirectory('C:\\Users\\Tester\\Programs\\Linsoft Browser', testEnvironment);
  assert.equal(destination, 'C:\\Users\\Tester\\Programs\\Linsoft Browser');
  assert.deepEqual(buildBackendArguments(destination, testEnvironment), [
    '/S',
    '/currentuser',
    '/D=C:\\Users\\Tester\\Programs\\Linsoft Browser'
  ]);
});

test('installer rejects drive roots and protected Windows directories', () => {
  assert.throws(() => normalizeInstallDirectory('C:\\', testEnvironment), /koreňového priečinka/);
  assert.throws(() => normalizeInstallDirectory('C:\\Windows\\System32', testEnvironment), /systémový priečinok/);
  assert.throws(() => normalizeInstallDirectory('C:\\Program Files\\Linsoft Browser', testEnvironment), /systémový priečinok/);
});

test('installer rejects missing destination values', () => {
  assert.throws(() => normalizeInstallDirectory('', testEnvironment), /Vyberte priečinok/);
  assert.throws(() => normalizeInstallDirectory(null, testEnvironment), /Vyberte priečinok/);
});

const test = require('node:test');
const assert = require('node:assert/strict');
const { createAutomaticUpdateController } = require('../lib/automatic-update.cjs');

function fixture() {
  let now = 0;
  let nextId = 0;
  const timers = new Map();
  const calls = { downloads: 0, installs: 0, closes: 0, warnings: [], errors: [] };
  const controller = createAutomaticUpdateController({
    download: () => { calls.downloads++; },
    showWarning: (warning) => calls.warnings.push(warning),
    closeWarning: () => { calls.closes++; },
    install: () => { calls.installs++; },
    onError: (error) => calls.errors.push(error),
    setTimer: (callback, delay) => { const id = ++nextId; timers.set(id, { callback, at: now + delay }); return id; },
    clearTimer: (id) => timers.delete(id)
  });
  return {
    controller, calls,
    advance(ms) {
      now += ms;
      for (const [id, timer] of timers) {
        if (timer.at <= now) { timers.delete(id); timer.callback(); }
      }
    }
  };
}

test('automatic updates are opt-in and download an available update only once', async () => {
  const { controller, calls } = fixture();
  controller.update({ status: 'available', version: '2.2.0' });
  await Promise.resolve();
  assert.equal(calls.downloads, 0);
  controller.setEnabled(true);
  controller.update({ status: 'available', version: '2.2.0' });
  await Promise.resolve();
  assert.equal(calls.downloads, 1);
});

test('automatic restart waits a full minute after the warning is ready', () => {
  const { controller, calls, advance } = fixture();
  controller.setEnabled(true);
  controller.update({ status: 'downloaded', version: '2.2.0' });
  assert.equal(calls.warnings.length, 1);
  advance(120000);
  assert.equal(calls.installs, 0);
  calls.warnings[0].onReady();
  advance(59999);
  assert.equal(calls.installs, 0);
  advance(1);
  assert.equal(calls.installs, 1);
  assert.equal(calls.closes, 1);
});

test('postponement or disabling cancels the restart; a later version can warn again', () => {
  const { controller, calls, advance } = fixture();
  controller.setEnabled(true);
  controller.update({ status: 'downloaded', version: '2.2.0' });
  calls.warnings[0].onReady();
  calls.warnings[0].onPostpone();
  controller.update({ status: 'downloaded', version: '2.2.0' });
  advance(60000);
  assert.equal(calls.installs, 0);
  assert.equal(calls.warnings.length, 1);
  controller.update({ status: 'downloaded', version: '2.3.0' });
  assert.equal(calls.warnings.length, 2);
  calls.warnings[1].onReady();
  controller.setEnabled(false);
  advance(60000);
  assert.equal(calls.installs, 0);
  assert.equal(calls.closes, 2);
});

test('disabling before the queued download prevents it', async () => {
  const { controller, calls } = fixture();
  controller.setEnabled(true);
  controller.update({ status: 'available', version: '2.2.0' });
  controller.setEnabled(false);
  await Promise.resolve();
  assert.equal(calls.downloads, 0);
});

test('a failed warning is reported without retrying or restarting', () => {
  let errors = 0;
  let attempts = 0;
  let installs = 0;
  const controller = createAutomaticUpdateController({
    download: () => {},
    showWarning: () => { attempts++; throw new Error('warning failed'); },
    closeWarning: () => {},
    install: () => { installs++; },
    onError: () => { errors++; }
  });
  controller.setEnabled(true);
  controller.update({ status: 'downloaded', version: '2.2.0' });
  controller.update({ status: 'downloaded', version: '2.2.0' });
  assert.equal(attempts, 1);
  assert.equal(errors, 1);
  assert.equal(installs, 0);
});

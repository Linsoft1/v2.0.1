function createAutomaticUpdateController({ download, showWarning, closeWarning, install, onError, setTimer = setTimeout, clearTimer = clearTimeout }) {
  let enabled = false;
  let state = { status: 'idle' };
  let deferredVersion = null;
  let warningOpen = false;
  let timer = null;
  let downloadPending = false;

  function cancelWarning() {
    if (timer !== null) clearTimer(timer);
    timer = null;
    if (warningOpen) {
      warningOpen = false;
      closeWarning();
    }
  }

  function postpone() {
    if (state.status === 'downloaded') deferredVersion = state.version;
    cancelWarning();
  }

  function installNow() {
    if (state.status !== 'downloaded') return;
    cancelWarning();
    install();
  }

  function reconcile() {
    if (!enabled) { cancelWarning(); return; }
    if (state.status === 'available' && !downloadPending) {
      downloadPending = true;
      Promise.resolve().then(() => {
        if (enabled && state.status === 'available') return download();
      }).catch(onError).finally(() => { downloadPending = false; });
    }
    if (state.status !== 'downloaded') { cancelWarning(); return; }
    if (warningOpen || deferredVersion === state.version) return;
    warningOpen = true;
    try {
      showWarning({
        version: state.version,
        onReady() {
          if (!warningOpen || timer !== null || !enabled || state.status !== 'downloaded') return;
          timer = setTimer(installNow, 60000);
        },
        onPostpone: postpone,
        onInstall: installNow
      });
    } catch (error) {
      cancelWarning();
      deferredVersion = state.version;
      onError(error);
    }
  }

  return {
    setEnabled(value) {
      enabled = value === true;
      if (!enabled) deferredVersion = null;
      reconcile();
    },
    update(nextState) {
      state = nextState;
      reconcile();
    },
    postpone
  };
}

module.exports = { createAutomaticUpdateController };

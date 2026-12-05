class NativeTabManager {
  constructor({ window, WebContentsView, createWebPreferences, configureWebContents, onEvent }) {
    this.window = window;
    this.WebContentsView = WebContentsView;
    this.createWebPreferences = createWebPreferences;
    this.configureWebContents = configureWebContents;
    this.onEvent = onEvent;
    this.views = new Map();
    this.activeTabId = null;
    this.bounds = null;
  }

  create(tabId, webPreferences = this.createWebPreferences()) {
    if (this.views.has(tabId)) return this.views.get(tabId);
    const view = new this.WebContentsView({ webPreferences });
    view.__pdfPluginMode = webPreferences.plugins === true;
    this.configureWebContents?.(tabId, view.webContents);
    this.bindEvents(tabId, view);
    this.views.set(tabId, view);
    return view;
  }

  load(tabId, url, { muted = false } = {}) {
    const webPreferences = this.createWebPreferences(url);
    const existing = this.views.get(tabId);
    if (existing && existing.__pdfPluginMode !== (webPreferences.plugins === true)) this.destroy(tabId);
    const view = this.create(tabId, webPreferences);
    const contents = view.webContents;
    this.beginNavigation(tabId, view, url);
    contents.setAudioMuted?.(muted);
    let mainFrameFailed = false;
    const onMainFrameFailure = (_event, _errorCode, _errorDescription, _validatedURL, isMainFrame) => {
      if (isMainFrame) mainFrameFailed = true;
    };
    contents.on('did-fail-load', onMainFrameFailure);
    try {
      Promise.resolve(contents.loadURL(url))
        .catch((error) => {
          if (mainFrameFailed) return;
          if (error?.errno === -3) return;
          view.__navigationFailed = true;
          view.setVisible(false);
          this.onEvent(tabId, 'failed', {
            errorCode: Number.isInteger(error?.errno) ? error.errno : -2,
            errorDescription: error instanceof Error ? error.message : String(error),
            validatedURL: url
          });
        })
        .finally(() => contents.removeListener('did-fail-load', onMainFrameFailure));
    } catch (error) {
      contents.removeListener('did-fail-load', onMainFrameFailure);
      if (error?.errno === -3) return view;
      view.__navigationFailed = true;
      view.setVisible(false);
      this.onEvent(tabId, 'failed', {
        errorCode: Number.isInteger(error?.errno) ? error.errno : -2,
        errorDescription: error instanceof Error ? error.message : String(error),
        validatedURL: url
      });
    }
    return view;
  }

  activate(tabId) {
    const view = this.views.get(tabId);
    if (!view) return false;
    if (this.activeTabId === tabId) {
      if (this.bounds) view.setBounds(this.bounds);
      return true;
    }
    if (this.activeTabId !== null) {
      const previous = this.views.get(this.activeTabId);
      if (previous) this.window.contentView.removeChildView(previous);
      this.activeTabId = null;
    }
    this.window.contentView.addChildView(view);
    this.activeTabId = tabId;
    if (this.bounds) view.setBounds(this.bounds);
    return true;
  }

  deactivate() {
    if (this.activeTabId === null) return;
    const view = this.views.get(this.activeTabId);
    if (view) this.window.contentView.removeChildView(view);
    this.activeTabId = null;
  }

  stop(tabId) {
    const view = this.views.get(tabId);
    if (!view) return false;
    view.webContents.stop();
    view.__navigationPending = false;
    if (!view.__navigationFailed) {
      view.setVisible(true);
      this.onEvent(tabId, 'document-ready');
    }
    this.onEvent(tabId, 'loading', { loading: false });
    return true;
  }

  toggleDevTools(tabId) {
    const contents = this.views.get(tabId)?.webContents;
    if (!contents || contents.isDestroyed?.()) return false;
    if (contents.isDevToolsOpened()) contents.closeDevTools();
    else contents.openDevTools({ mode: 'right' });
    return true;
  }

  prepareForCertificateApproval(webContents) {
    const view = [...this.views.values()].find((candidate) => candidate.webContents === webContents);
    if (!view) return false;
    view.__navigationFailed = false;
    view.__navigationPending = true;
    view.setVisible(false);
    return true;
  }

  suspend(tabId) {
    if (this.activeTabId === tabId || !this.views.has(tabId)) return false;
    this.destroy(tabId);
    return true;
  }

  setBounds(bounds) {
    this.bounds = bounds;
    if (this.activeTabId !== null) this.views.get(this.activeTabId)?.setBounds(bounds);
  }

  destroy(tabId) {
    const view = this.views.get(tabId);
    if (!view) return;
    if (this.activeTabId === tabId) {
      this.window.contentView.removeChildView(view);
      this.activeTabId = null;
    }
    this.views.delete(tabId);
    view.webContents.close();
  }

  destroyAll() {
    for (const tabId of this.views.keys()) this.destroy(tabId);
  }

  beginNavigation(tabId, view, url) {
    view.__navigationFailed = false;
    view.__navigationPending = true;
    view.setVisible(false);
    this.onEvent(tabId, 'navigation-started', { url });
  }

  bindEvents(tabId, view) {
    const contents = view.webContents;
    contents.on('did-start-navigation', (_event, url, isInPlace, isMainFrame) => {
      if (isMainFrame && !isInPlace) this.beginNavigation(tabId, view, url);
    });
    contents.on('dom-ready', () => {
      if (view.__navigationFailed) return;
      view.__navigationPending = false;
      view.setVisible(true);
      this.onEvent(tabId, 'document-ready');
    });
    contents.on('dom-ready', () => contents.insertCSS('* { scrollbar-width: none !important; } *::-webkit-scrollbar, *::-webkit-scrollbar-button, *::-webkit-scrollbar-corner, *::-webkit-scrollbar-resizer { width: 0 !important; height: 0 !important; display: none !important; }').catch(() => {}));
    contents.on('did-start-loading', () => this.onEvent(tabId, 'loading', { loading: true }));
    contents.on('did-stop-loading', () => {
      if (view.__navigationPending && !view.__navigationFailed) {
        view.__navigationPending = false;
        view.setVisible(true);
        this.onEvent(tabId, 'document-ready');
      }
      this.onEvent(tabId, 'loading', { loading: false });
    });
    contents.on('did-finish-load', () => {
      this.onEvent(tabId, 'ready');
      const pageUrl = contents.getURL?.();
      if (!/^https?:\/\//i.test(pageUrl)) return;
      void contents.executeJavaScript(`(() => {
        const icon = document.querySelector('link[rel~="icon"][href]') ||
          document.querySelector('link[rel~="shortcut"][href]') ||
          document.querySelector('link[rel~="apple-touch-icon"][href]');
        return icon?.href || new URL('/favicon.ico', location.href).href;
      })()`).then((favicon) => {
        if (!contents.isDestroyed() && contents.getURL() === pageUrl && typeof favicon === 'string') {
          this.onEvent(tabId, 'favicon', { favicon });
        }
      }).catch((error) => {
        if (!contents.isDestroyed() && contents.getURL() === pageUrl) {
          console.warn('Linsoft Browser could not read the native-tab website favicon:', error.message);
        }
      });
    });
    contents.on('did-navigate', (_event, url) => {
      this.onEvent(tabId, 'navigate', { url });
      if (view.__navigationPending && !view.__navigationFailed) {
        view.setVisible(true);
        this.onEvent(tabId, 'document-committed');
      }
    });
    contents.on('did-navigate-in-page', (_event, url) => this.onEvent(tabId, 'navigate-in-page', { url }));
    contents.on('did-fail-load', (_event, errorCode, errorDescription, validatedURL, isMainFrame) => {
      if (!isMainFrame) return;
      if (errorCode !== -3) {
        view.__navigationFailed = true;
        view.setVisible(false);
      }
      this.onEvent(tabId, 'failed', { errorCode, errorDescription, validatedURL });
    });
    contents.on('page-title-updated', (_event, title) => this.onEvent(tabId, 'title', { title }));
    contents.on('page-favicon-updated', (_event, favicons) => this.onEvent(tabId, 'favicon', { favicon: favicons[0] || '' }));
    contents.on('found-in-page', (_event, result) => this.onEvent(tabId, 'find-result', result));
    contents.on('media-started-playing', () => this.onEvent(tabId, 'media-started-playing'));
    contents.on('media-paused', () => this.onEvent(tabId, 'media-paused'));
    contents.on('render-process-gone', (_event, details) => {
      if (this.views.get(tabId) === view) this.destroy(tabId);
      this.onEvent(tabId, 'crashed', { reason: details.reason });
    });
  }
}

module.exports = { NativeTabManager };
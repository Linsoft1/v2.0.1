package sk.linsoft.browser

import android.Manifest
import android.app.Activity
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Message
import android.text.InputType
import android.text.TextUtils
import android.util.Log
import android.view.Gravity
import android.view.ContextThemeWrapper
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import org.json.JSONArray
import org.json.JSONException
import java.io.ByteArrayInputStream
import java.io.IOException
import java.util.Locale

class MainActivity : Activity() {
    private data class BrowserTab(
        val webView: WebView,
        var title: String = "Nová karta",
        var url: String = HOME_URL,
    )

    private data class PendingDownload(
        val url: String,
        val userAgent: String,
        val contentDisposition: String?,
        val mimeType: String?,
    )

    private val tabs = mutableListOf<BrowserTab>()
    private val history = mutableListOf<String>()
    private val bookmarks = linkedMapOf<String, String>()

    private lateinit var addressInput: EditText
    private lateinit var goButton: Button
    private lateinit var webHost: FrameLayout
    private lateinit var backButton: Button
    private lateinit var forwardButton: Button
    private lateinit var bookmarkButton: Button
    private lateinit var tabsButton: Button
    private lateinit var browserRoot: LinearLayout
    private lateinit var connectionLabel: TextView
    private lateinit var menuButton: Button
    private lateinit var toolbarContainer: LinearLayout
    private val toolbarButtons = mutableListOf<Button>()
    private var selectedTab = -1
    private var pendingDownload: PendingDownload? = null
    private var fileCallback: ValueCallback<Array<Uri>>? = null
    private var fileChooserTab: WebView? = null
    @Volatile private var blockingEnabled = false
    private val blocklist by lazy {
        assets.open("blocklist-hosts.txt").reader(Charsets.UTF_8).use { DomainBlocklist(it) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.rgb(17, 24, 39)
        window.navigationBarColor = Color.rgb(17, 24, 39)
        blockingEnabled = preferences().getBoolean(KEY_BLOCKING, false)
        loadSavedLists()
        createBrowserUi()

        val savedUrls = savedInstanceState?.getStringArrayList(STATE_TABS)
            ?: loadSavedSession()
        if (savedUrls.isNullOrEmpty()) {
            createTab(homeUrl())
        } else {
            savedUrls.forEach { createTab(it) }
            val savedSelection = savedInstanceState?.getInt(STATE_SELECTED)
                ?: getSharedPreferences(PREFERENCES, MODE_PRIVATE).getInt(KEY_SELECTED, 0)
            showTab(savedSelection.coerceIn(0, tabs.lastIndex))
        }

        intent?.dataString?.let { url ->
            if (savedInstanceState == null) loadUrl(url)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.dataString?.let { loadUrl(it) }
    }

    @Suppress("DEPRECATION")
    private fun createBrowserUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.rgb(11, 18, 32))
            isFocusableInTouchMode = true
        }
        browserRoot = root
        root.setOnApplyWindowInsetsListener { view, insets ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars())
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            } else {
                view.setPadding(
                    insets.systemWindowInsetLeft,
                    insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight,
                    insets.systemWindowInsetBottom,
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) WindowInsets.CONSUMED else insets
        }

        val addressRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(12), dp(12), dp(6))
        }
        addressInput = EditText(this).apply {
            hint = "Vyhľadať alebo zadať adresu"
            isSingleLine = true
            textSize = 15f
            setTextColor(Color.WHITE)
            setHintTextColor(Color.rgb(168, 178, 195))
            setPadding(dp(16), dp(8), dp(12), dp(8))
            minHeight = dp(48)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            imeOptions = EditorInfo.IME_ACTION_GO
            setSelectAllOnFocus(true)
            setOnFocusChangeListener { _, _ -> styleAddress() }
            setOnEditorActionListener { _, actionId, _ ->
                if (actionId == EditorInfo.IME_ACTION_GO || actionId == EditorInfo.IME_ACTION_DONE) {
                    loadAddressFromInput()
                    true
                } else {
                    false
                }
            }
        }
        addressRow.addView(addressInput, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        goButton = makeButton("Otvoriť", "Otvoriť adresu").apply {
            setOnClickListener { loadAddressFromInput() }
        }
        addressRow.addView(goButton, LinearLayout.LayoutParams(dp(80), dp(48)).apply {
            marginStart = dp(8)
        })
        root.addView(addressRow)

        connectionLabel = TextView(this).apply {
            textSize = 12f
            setPadding(dp(18), 0, dp(18), dp(8))
            contentDescription = "Stav pripojenia"
        }
        root.addView(connectionLabel)

        webHost = FrameLayout(this).apply {
            setBackgroundColor(Color.WHITE)
        }
        root.addView(webHost, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            0,
            1f,
        ))

        toolbarContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(8), dp(6), dp(8), dp(8))
        }
        backButton = makeButton("‹", "Späť").apply {
            setOnClickListener { currentWebView()?.let { if (it.canGoBack()) it.goBack() } }
        }
        forwardButton = makeButton("›", "Dopredu").apply {
            setOnClickListener { currentWebView()?.let { if (it.canGoForward()) it.goForward() } }
        }
        val reloadButton = makeButton("↻", "Obnoviť").apply {
            setOnClickListener { currentWebView()?.reload() }
        }
        val homeButton = makeButton("⌂", "Domov").apply {
            setOnClickListener { loadUrl(homeUrl()) }
        }
        bookmarkButton = makeButton("☆", "Pridať záložku").apply {
            setOnClickListener { toggleBookmark() }
        }
        tabsButton = makeButton("1", "Otvorené karty").apply {
            setOnClickListener { showTabs() }
        }
        menuButton = makeButton("⋮", "Menu").apply {
            setOnClickListener { showMenu(this) }
        }
        toolbarButtons.clear()
        toolbarButtons.addAll(listOf(backButton, forwardButton, reloadButton, homeButton, bookmarkButton, tabsButton, menuButton))
        layoutToolbar(resources.configuration.screenWidthDp)
        root.addView(toolbarContainer)
        setContentView(root)
        root.requestFocus()
        applyTheme()
    }

    private fun layoutToolbar(widthDp: Int) {
        toolbarButtons.forEach { (it.parent as? ViewGroup)?.removeView(it) }
        toolbarContainer.removeAllViews()
        val groups = if (widthDp < 400) {
            listOf(toolbarButtons.take(4), toolbarButtons.drop(4))
        } else {
            listOf(toolbarButtons)
        }
        groups.forEachIndexed { index, buttons ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            buttons.forEach {
                row.addView(it, LinearLayout.LayoutParams(0, dp(48), 1f).apply {
                    marginStart = dp(2)
                    marginEnd = dp(2)
                })
            }
            toolbarContainer.addView(row, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                if (index > 0) topMargin = dp(4)
            })
        }
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        layoutToolbar(newConfig.screenWidthDp)
    }

    private fun makeButton(label: String, description: String): Button {
        return Button(this).apply {
            text = label
            contentDescription = description
            textSize = if (label.length == 1) 23f else 13f
            isAllCaps = false
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            setPadding(dp(2), 0, dp(2), 0)
            minWidth = 0
            minHeight = 0
        }
    }

    private fun roundedBackground(color: Int, radius: Int, border: Int? = null): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
            if (border != null) setStroke(dp(1), border)
        }
    }

    private fun actionBackground(color: Int, border: Int?, radius: Int): RippleDrawable {
        return RippleDrawable(
            ColorStateList.valueOf(Color.argb(40, 100, 160, 255)),
            roundedBackground(color, radius, border),
            roundedBackground(Color.WHITE, radius),
        )
    }

    private fun createTab(initialUrl: String? = homeUrl(), loadInitial: Boolean = true): WebView {
        val darkWeb = preferences().getBoolean(KEY_DARK_WEB, false)
        val context = if (darkWeb) ContextThemeWrapper(this, R.style.DarkWebViewTheme) else this
        val webView = WebView(context)
        configureWebView(webView)
        if (darkWeb && WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
            WebSettingsCompat.setAlgorithmicDarkeningAllowed(webView.settings, true)
        }
        val tab = BrowserTab(webView, url = initialUrl ?: "about:blank")
        tabs.add(tab)
        webHost.addView(webView, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT,
            ViewGroup.LayoutParams.MATCH_PARENT,
        ))
        showTab(tabs.lastIndex)
        if (loadInitial && initialUrl != null) webView.loadUrl(initialUrl)
        return webView
    }

    private fun configureWebView(webView: WebView) {
        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = false
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(true)
            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) safeBrowsingEnabled = true
        }
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, false)
        webView.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                view: WebView,
                callback: ValueCallback<Array<Uri>>,
                params: FileChooserParams,
            ): Boolean {
                if (fileCallback != null) {
                    callback.onReceiveValue(null)
                    return true
                }
                fileCallback = callback
                fileChooserTab = view
                return try {
                    startActivityForResult(params.createIntent(), REQUEST_FILE)
                    true
                } catch (error: ActivityNotFoundException) {
                    Log.w(TAG, "File chooser unavailable", error)
                    fileCallback = null
                    fileChooserTab = null
                    callback.onReceiveValue(null)
                    Toast.makeText(this@MainActivity, "Výber súboru nie je dostupný.", Toast.LENGTH_SHORT).show()
                    true
                }
            }

            override fun onCreateWindow(
                view: WebView,
                isDialog: Boolean,
                isUserGesture: Boolean,
                resultMsg: Message,
            ): Boolean {
                if (!isUserGesture || view !== currentWebView()) return false
                val transport = resultMsg.obj as? WebView.WebViewTransport ?: return false
                transport.webView = createTab(initialUrl = null, loadInitial = false)
                resultMsg.sendToTarget()
                return true
            }

            override fun onCloseWindow(window: WebView) {
                val index = tabs.indexOfFirst { it.webView === window }
                if (index >= 0) closeTab(index)
            }
        }
        webView.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                val host = request.url.host
                if (!blockingEnabled || request.isForMainFrame || host == null ||
                    request.url.scheme !in listOf("http", "https")) return null
                val blocked = try {
                    blocklist.contains(host)
                } catch (error: IOException) {
                    Log.e(TAG, "Failed to load local blocklist", error)
                    blockingEnabled = false
                    preferences().edit().putBoolean(KEY_BLOCKING, false).apply()
                    runOnUiThread {
                        Toast.makeText(this@MainActivity, "Zoznam blokovania sa nepodarilo načítať. Blokovanie bolo vypnuté.", Toast.LENGTH_LONG).show()
                    }
                    return null
                }
                return if (blocked) {
                    WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                } else {
                    null
                }
            }

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val uri = request.url
                return when (uri.scheme?.lowercase(Locale.ROOT)) {
                    "http", "https" -> false
                    "mailto", "tel", "sms", "geo" -> {
                        if (request.isForMainFrame && request.hasGesture()) openExternalUri(uri) else true
                    }
                    else -> {
                        Toast.makeText(this@MainActivity, "Tento typ odkazu nie je podporovaný.", Toast.LENGTH_SHORT).show()
                        true
                    }
                }
            }

            override fun onPageStarted(view: WebView, url: String, favicon: android.graphics.Bitmap?) {
                super.onPageStarted(view, url, favicon)
                updateTabFromWebView(view, url, null)
            }

            override fun onPageFinished(view: WebView, url: String) {
                super.onPageFinished(view, url)
                updateTabFromWebView(view, url, view.title)
                addHistory(url)
            }

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError,
            ) {
                super.onReceivedError(view, request, error)
                if (request.isForMainFrame) {
                    Toast.makeText(this@MainActivity, "Stránku sa nepodarilo načítať.", Toast.LENGTH_SHORT).show()
                }
            }
        }
        webView.setDownloadListener(DownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
            beginDownload(PendingDownload(url, userAgent, contentDisposition, mimeType))
        })
    }

    private fun updateTabFromWebView(webView: WebView, url: String, title: String?) {
        val index = tabs.indexOfFirst { it.webView === webView }
        if (index < 0) return
        tabs[index].url = url
        if (!title.isNullOrBlank()) tabs[index].title = title
        if (index == selectedTab) {
            if (!addressInput.hasFocus()) addressInput.setText(url)
            updateToolbar()
        }
    }

    private fun showTab(index: Int) {
        if (index !in tabs.indices) return
        selectedTab = index
        tabs.forEachIndexed { tabIndex, tab ->
            tab.webView.visibility = if (tabIndex == index) View.VISIBLE else View.GONE
        }
        addressInput.setText(tabs[index].url)
        updateToolbar()
    }

    private fun updateToolbar() {
        val tab = tabs.getOrNull(selectedTab)
        backButton.isEnabled = tab?.webView?.canGoBack() == true
        forwardButton.isEnabled = tab?.webView?.canGoForward() == true
        backButton.alpha = if (backButton.isEnabled) 1f else 0.45f
        forwardButton.alpha = if (forwardButton.isEnabled) 1f else 0.45f
        tabsButton.text = tabs.size.toString()
        tabsButton.contentDescription = "${tabs.size} otvorených kariet"
        val isHttp = tab?.url?.startsWith("http://", ignoreCase = true) == true
        connectionLabel.text = if (isHttp) "Nezabezpečené pripojenie HTTP" else "HTTPS alebo interná stránka"
        val light = preferences().getBoolean(KEY_LIGHT_THEME, false)
        val warningColor = if (light) Color.rgb(135, 66, 0) else Color.rgb(255, 195, 123)
        connectionLabel.setTextColor(if (isHttp) warningColor else themeTextColor())
        val bookmarked = tab?.url?.let { bookmarks.containsKey(it) } == true
        bookmarkButton.text = if (bookmarked) "★" else "☆"
        bookmarkButton.contentDescription = if (bookmarked) "Odstrániť záložku" else "Pridať záložku"
        bookmarkButton.setTextColor(if (bookmarked) {
            if (light) Color.rgb(145, 78, 0) else Color.rgb(255, 199, 98)
        } else themeTextColor())
    }

    private fun currentWebView(): WebView? = tabs.getOrNull(selectedTab)?.webView

    private fun loadAddressFromInput() {
        val value = addressInput.text.toString().trim()
        val target = resolveAddress(value)
        if (target == null) {
            Toast.makeText(this, "Zadaj platnú webovú adresu alebo vyhľadávanie.", Toast.LENGTH_SHORT).show()
            return
        }
        loadUrl(target)
        addressInput.clearFocus()
        (getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager)
            .hideSoftInputFromWindow(addressInput.windowToken, 0)
    }

    private fun resolveAddress(value: String): String? {
        return BrowserAddress.resolve(value, preferences().getString(KEY_SEARCH, "Google") ?: "Google")
    }

    private fun loadUrl(url: String) {
        val target = resolveAddress(url)
        if (target == null) {
            Toast.makeText(this, "Neplatná webová adresa.", Toast.LENGTH_SHORT).show()
            return
        }
        if (selectedTab !in tabs.indices) {
            createTab(target)
        } else {
            addressInput.setText(target)
            tabs[selectedTab].webView.loadUrl(target)
        }
    }

    private fun openExternalUri(uri: Uri): Boolean {
        return try {
            startActivity(Intent(Intent.ACTION_VIEW, uri))
            true
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "V zariadení nie je aplikácia pre tento odkaz.", Toast.LENGTH_SHORT).show()
            true
        }
    }

    private fun toggleBookmark() {
        val tab = tabs.getOrNull(selectedTab) ?: return
        if (!tab.url.startsWith("http://") && !tab.url.startsWith("https://")) {
            Toast.makeText(this, "Túto stránku nemožno uložiť medzi záložky.", Toast.LENGTH_SHORT).show()
            return
        }
        if (bookmarks.remove(tab.url) == null) bookmarks[tab.url] = tab.title
        saveBookmarks()
        updateToolbar()
        Toast.makeText(
            this,
            if (bookmarks.containsKey(tab.url)) "Záložka uložená." else "Záložka odstránená.",
            Toast.LENGTH_SHORT,
        ).show()
    }

    private fun addHistory(url: String) {
        if (!url.startsWith("http://") && !url.startsWith("https://")) return
        history.remove(url)
        history.add(0, url)
        while (history.size > MAX_HISTORY) history.removeAt(history.lastIndex)
        saveHistory()
    }

    private fun showTabs() {
        if (tabs.isEmpty()) return
        val light = preferences().getBoolean(KEY_LIGHT_THEME, false)
        val dialogTheme = if (light) {
            android.R.style.Theme_Material_Light_Dialog_Alert
        } else {
            android.R.style.Theme_Material_Dialog_Alert
        }
        val builder = android.app.AlertDialog.Builder(this, dialogTheme)
        val dialogContext = builder.context
        val list = LinearLayout(dialogContext).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(8))
        }
        val dialog = builder
            .setTitle("Otvorené karty (${tabs.size})")
            .setView(android.widget.ScrollView(dialogContext).apply { addView(list) })
            .setPositiveButton("Nová karta") { _, _ -> createTab() }
            .setNegativeButton("Zavrieť", null)
            .create()
        tabs.toList().forEachIndexed { index, tab ->
            val selected = index == selectedTab
            val surface = if (light) {
                if (selected) Color.rgb(231, 240, 255) else Color.rgb(243, 246, 251)
            } else {
                if (selected) Color.rgb(29, 48, 74) else Color.rgb(29, 40, 56)
            }
            val border = if (light) {
                if (selected) Color.rgb(132, 174, 237) else Color.rgb(220, 228, 239)
            } else {
                if (selected) Color.rgb(78, 118, 173) else Color.rgb(54, 72, 96)
            }
            val textColor = if (light) Color.rgb(28, 38, 52) else Color.WHITE
            val mutedColor = if (light) Color.rgb(75, 91, 112) else Color.rgb(188, 203, 222)
            val title = tab.title.ifBlank { "Nová karta" }
            val row = LinearLayout(dialogContext).apply {
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(4), dp(4), dp(4), dp(4))
                background = roundedBackground(surface, dp(16), border)
            }
            val select = LinearLayout(dialogContext).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), dp(8), dp(8), dp(8))
                minimumHeight = dp(48)
                isFocusable = true
                isSelected = selected
                contentDescription = "${if (selected) "Aktívna karta. " else ""}$title. ${tab.url}"
                background = actionBackground(Color.TRANSPARENT, null, dp(12))
                setOnClickListener { dialog.dismiss(); showTab(index) }
            }
            select.addView(TextView(dialogContext).apply {
                text = "${if (selected) "● " else ""}$title"
                textSize = 15f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(textColor)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            })
            select.addView(TextView(dialogContext).apply {
                text = tab.url
                textSize = 12f
                setTextColor(mutedColor)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            })
            val close = Button(dialogContext).apply {
                text = "×"
                textSize = 22f
                isAllCaps = false
                minWidth = 0
                minHeight = 0
                setPadding(0, 0, 0, 0)
                setTextColor(textColor)
                background = actionBackground(Color.TRANSPARENT, null, dp(12))
                contentDescription = "Zavrieť kartu $title"
                setOnClickListener {
                    dialog.dismiss()
                    val currentIndex = tabs.indexOf(tab)
                    if (currentIndex >= 0) closeTab(currentIndex)
                    showTabs()
                }
            }
            row.addView(select, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(close, LinearLayout.LayoutParams(dp(48), dp(48)))
            list.addView(row, LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply {
                bottomMargin = dp(8)
            })
        }
        dialog.show()
    }

    private fun showMenu(anchor: View) {
        val popup = PopupMenu(this, anchor)
        popup.menu.add(0, MENU_NEW_TAB, 0, "Nová karta")
        popup.menu.add(0, MENU_TABS, 1, "Otvorené karty (${tabs.size})")
        popup.menu.add(0, MENU_BOOKMARKS, 2, "Záložky")
        popup.menu.add(0, MENU_HISTORY, 3, "História")
        popup.menu.add(0, MENU_SHARE, 4, "Zdieľať stránku")
        popup.menu.add(0, MENU_CLEAR_HISTORY, 5, "Vymazať históriu")
        popup.menu.add(0, MENU_DOWNLOADS, 6, "Sťahovania")
        popup.menu.add(0, MENU_CLEAR_DATA, 7, "Vymazať údaje prehliadania")
        popup.menu.add(0, MENU_SETTINGS, 8, "Nastavenia")
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                MENU_NEW_TAB -> createTab()
                MENU_TABS -> showTabs()
                MENU_BOOKMARKS -> showBookmarks()
                MENU_HISTORY -> showHistory()
                MENU_SHARE -> shareCurrentPage()
                MENU_CLEAR_HISTORY -> confirmClearHistory()
                MENU_DOWNLOADS -> openDownloads()
                MENU_CLEAR_DATA -> confirmClearData()
                MENU_SETTINGS -> showSettings()
            }
            true
        }
        popup.show()
    }

    private fun showBookmarks() {
        if (bookmarks.isEmpty()) {
            Toast.makeText(this, "Zatiaľ nemáš uložené žiadne záložky.", Toast.LENGTH_SHORT).show()
            return
        }
        val entries = bookmarks.toList()
        val labels = entries.map { (url, title) -> "${title.ifBlank { url }}\n$url" }.toTypedArray()
        android.app.AlertDialog.Builder(this)
            .setTitle("Záložky")
            .setItems(labels) { _, index -> loadUrl(entries[index].first) }
            .setNegativeButton("Zavrieť", null)
            .show()
    }

    private fun showHistory() {
        if (history.isEmpty()) {
            Toast.makeText(this, "História je prázdna.", Toast.LENGTH_SHORT).show()
            return
        }
        val entries = history.toList()
        val adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, entries)
        android.app.AlertDialog.Builder(this)
            .setTitle("História")
            .setAdapter(adapter) { _, index -> loadUrl(entries[index]) }
            .setNegativeButton("Zavrieť", null)
            .show()
    }

    private fun confirmClearHistory() {
        android.app.AlertDialog.Builder(this)
            .setTitle("Vymazať históriu?")
            .setMessage("Týmto sa odstráni história uložená v Linsoft Browseri.")
            .setNegativeButton("Zrušiť", null)
            .setPositiveButton("Vymazať") { _, _ ->
                history.clear()
                tabs.forEach { it.webView.clearHistory() }
                saveHistory()
                Toast.makeText(this, "História bola vymazaná.", Toast.LENGTH_SHORT).show()
            }
            .show()
    }

    private fun confirmClearData() {
        android.app.AlertDialog.Builder(this)
            .setTitle("Vymazať údaje prehliadania?")
            .setMessage("Vymaže históriu, cookies, cache a uložené údaje webov vo všetkých kartách. Záložky a stiahnuté súbory zostanú zachované.")
            .setNegativeButton("Zrušiť", null)
            .setPositiveButton("Vymazať") { _, _ ->
                history.clear()
                saveHistory()
                tabs.forEach {
                    it.webView.clearHistory()
                    it.webView.clearCache(true)
                    it.webView.clearFormData()
                }
                WebStorage.getInstance().deleteAllData()
                CookieManager.getInstance().removeAllCookies {
                    CookieManager.getInstance().flush()
                    Toast.makeText(this, "Údaje prehliadania boli vymazané.", Toast.LENGTH_SHORT).show()
                }
            }
            .show()
    }

    private fun openDownloads() {
        try {
            startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS))
        } catch (error: ActivityNotFoundException) {
            Log.w(TAG, "Downloads application unavailable", error)
            Toast.makeText(this, "Správca sťahovania nie je dostupný.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun preferences() = getSharedPreferences(PREFERENCES, MODE_PRIVATE)

    private fun homeUrl(): String = preferences().getString(KEY_HOME, HOME_URL) ?: HOME_URL

    private fun themeTextColor(): Int =
        if (preferences().getBoolean(KEY_LIGHT_THEME, false)) Color.rgb(28, 38, 52) else Color.WHITE

    private fun styleAddress() {
        val light = preferences().getBoolean(KEY_LIGHT_THEME, false)
        val surface = if (light) Color.WHITE else Color.rgb(27, 39, 57)
        val border = if (addressInput.hasFocus()) {
            if (light) Color.rgb(45, 99, 194) else Color.rgb(121, 171, 248)
        } else {
            if (light) Color.rgb(202, 214, 230) else Color.rgb(61, 80, 107)
        }
        addressInput.background = roundedBackground(surface, dp(16), border)
        addressInput.setPadding(dp(16), dp(8), dp(12), dp(8))
    }

    private fun applyTheme() {
        val light = preferences().getBoolean(KEY_LIGHT_THEME, false)
        val background = if (light) Color.rgb(236, 242, 250) else Color.rgb(11, 18, 32)
        val control = if (light) Color.WHITE else Color.rgb(27, 39, 57)
        val border = if (light) Color.rgb(210, 221, 234) else Color.rgb(54, 72, 96)
        val text = themeTextColor()
        browserRoot.setBackgroundColor(background)
        styleAddress()
        addressInput.setTextColor(text)
        addressInput.setHintTextColor(if (light) Color.rgb(78, 94, 115) else Color.rgb(184, 199, 218))
        goButton.background = actionBackground(Color.rgb(38, 96, 196), Color.rgb(68, 128, 224), dp(14))
        goButton.setTextColor(Color.WHITE)
        toolbarButtons.forEach {
            it.background = actionBackground(control, border, dp(14))
            it.setTextColor(text)
        }
        tabsButton.background = actionBackground(
            if (light) Color.rgb(221, 235, 255) else Color.rgb(33, 56, 87),
            if (light) Color.rgb(167, 193, 231) else Color.rgb(74, 105, 148),
            dp(14),
        )
        window.statusBarColor = background
        window.navigationBarColor = background
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = if (light) {
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        } else 0
        if (selectedTab in tabs.indices) updateToolbar()
    }

    private fun showSettings() {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(12), dp(24), 0)
        }
        fun label(text: String) = TextView(this).apply {
            this.text = text
            setPadding(0, dp(10), 0, dp(4))
        }
        val home = EditText(this).apply {
            setText(homeUrl())
            hint = "https://example.com"
            isSingleLine = true
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
        }
        val searchOptions = listOf("Google", "Bing", "DuckDuckGo")
        val search = Spinner(this).apply {
            adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, searchOptions)
            setSelection(searchOptions.indexOf(preferences().getString(KEY_SEARCH, "Google")).coerceAtLeast(0))
        }
        val light = android.widget.Switch(this).apply {
            text = "Svetlá téma"
            isChecked = preferences().getBoolean(KEY_LIGHT_THEME, false)
        }
        val blocking = android.widget.Switch(this).apply {
            text = "Blokovať známe reklamné a sledovacie domény"
            isChecked = blockingEnabled
        }
        val darkWeb = android.widget.Switch(this).apply {
            text = "Tmavé webové stránky (nové karty)"
            isChecked = preferences().getBoolean(KEY_DARK_WEB, false)
        }
        content.addView(label("Domovská stránka (HTTP alebo HTTPS)"))
        content.addView(home)
        content.addView(label("Vyhľadávač"))
        content.addView(search)
        content.addView(light)
        content.addView(darkWeb)
        content.addView(blocking)
        val dialog = android.app.AlertDialog.Builder(this)
            .setTitle("Nastavenia")
            .setView(android.widget.ScrollView(this).apply { addView(content) })
            .setNegativeButton("Zrušiť", null)
            .setPositiveButton("Uložiť", null)
            .create()
        dialog.setOnShowListener {
            dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val value = home.text.toString().trim()
                if (!BrowserAddress.isWebUrl(value)) {
                    home.error = "Zadaj platnú adresu začínajúcu http:// alebo https://"
                } else {
                    val darkWebChanged = preferences().getBoolean(KEY_DARK_WEB, false) != darkWeb.isChecked
                    preferences().edit()
                        .putString(KEY_HOME, value)
                        .putString(KEY_SEARCH, search.selectedItem.toString())
                        .putBoolean(KEY_LIGHT_THEME, light.isChecked)
                        .putBoolean(KEY_BLOCKING, blocking.isChecked)
                        .putBoolean(KEY_DARK_WEB, darkWeb.isChecked)
                        .apply()
                    val blockingChanged = blockingEnabled != blocking.isChecked
                    blockingEnabled = blocking.isChecked
                    applyTheme()
                    dialog.dismiss()
                    if (blockingChanged || darkWebChanged) {
                        val notice = when {
                            blockingChanged && darkWebChanged -> "Blokovanie sa prejaví po obnovení stránky; tmavý režim v nových kartách."
                            blockingChanged -> "Zmena blokovania sa prejaví po obnovení stránky."
                            else -> "Zmena tmavého režimu webov sa prejaví v nových kartách."
                        }
                        Toast.makeText(this, notice, Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
        dialog.show()
    }

    @Deprecated("Deprecated in Android")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_FILE) {
            val callback = fileCallback
            fileCallback = null
            fileChooserTab = null
            callback?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data))
        }
    }

    private fun shareCurrentPage() {
        val tab = tabs.getOrNull(selectedTab) ?: return
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, tab.url)
        }
        startActivity(Intent.createChooser(intent, "Zdieľať stránku"))
    }

    private fun beginDownload(download: PendingDownload) {
        if (!download.url.startsWith("http://") && !download.url.startsWith("https://")) {
            Toast.makeText(this, "Sťahovanie z tohto odkazu nie je podporované.", Toast.LENGTH_SHORT).show()
            return
        }
        if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingDownload = download
            requestPermissions(arrayOf(Manifest.permission.WRITE_EXTERNAL_STORAGE), REQUEST_STORAGE)
            return
        }
        enqueueDownload(download)
    }

    private fun enqueueDownload(download: PendingDownload) {
        val fileName = android.webkit.URLUtil.guessFileName(
            download.url,
            download.contentDisposition,
            download.mimeType,
        ).replace(Regex("[\\\\/:*?\"<>|]"), "_")
        try {
            val request = DownloadManager.Request(Uri.parse(download.url))
                .setTitle(fileName)
                .setDescription(Uri.parse(download.url).host ?: "Linsoft Browser")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            if (download.userAgent.isNotBlank()) request.addRequestHeader("User-Agent", download.userAgent)
            CookieManager.getInstance().getCookie(download.url)?.let { request.addRequestHeader("Cookie", it) }
            val manager = getSystemService(DOWNLOAD_SERVICE) as DownloadManager
            manager.enqueue(request)
            Toast.makeText(this, "Sťahovanie bolo spustené.", Toast.LENGTH_SHORT).show()
        } catch (error: SecurityException) {
            Log.e(TAG, "Download permission denied", error)
            Toast.makeText(this, "Súbor sa nepodarilo uložiť. Skontroluj povolenia.", Toast.LENGTH_LONG).show()
        } catch (error: IllegalArgumentException) {
            Log.e(TAG, "Invalid download request", error)
            Toast.makeText(this, "Súbor sa nepodarilo stiahnuť.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQUEST_STORAGE) return
        val download = pendingDownload
        pendingDownload = null
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED && download != null) {
            enqueueDownload(download)
        } else {
            Toast.makeText(this, "Bez povolenia sa súbor nedá uložiť do priečinka Stiahnuté.", Toast.LENGTH_LONG).show()
        }
    }

    private fun loadSavedLists() {
        val preferences = getSharedPreferences(PREFERENCES, MODE_PRIVATE)
        history.addAll(readStringArray(preferences.getString(KEY_HISTORY, null)))
        val savedBookmarks = preferences.getString(KEY_BOOKMARKS, null) ?: return
        try {
            val array = JSONArray(savedBookmarks)
            for (index in 0 until array.length()) {
                val entry = array.getJSONObject(index)
                val url = entry.optString("url")
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    bookmarks[url] = entry.optString("title", url)
                }
            }
        } catch (error: JSONException) {
            Log.w(TAG, "Ignoring invalid saved bookmarks", error)
        }
    }

    private fun readStringArray(raw: String?): List<String> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { array.optString(it).takeIf(String::isNotBlank) }
        } catch (error: JSONException) {
            Log.w(TAG, "Ignoring invalid saved browser data", error)
            emptyList()
        }
    }

    private fun loadSavedSession(): ArrayList<String> {
        val saved = readStringArray(getSharedPreferences(PREFERENCES, MODE_PRIVATE).getString(KEY_TABS, null))
            .filter { it.startsWith("http://") || it.startsWith("https://") }
        return ArrayList(saved.ifEmpty { listOf(homeUrl()) })
    }

    private fun saveHistory() {
        getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
            .putString(KEY_HISTORY, JSONArray(history).toString())
            .apply()
    }

    private fun saveBookmarks() {
        val array = JSONArray()
        bookmarks.forEach { (url, title) ->
            array.put(org.json.JSONObject().put("url", url).put("title", title))
        }
        getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
            .putString(KEY_BOOKMARKS, array.toString())
            .apply()
    }

    private fun saveSession() {
        val array = JSONArray()
        tabs.forEach { array.put(it.url) }
        getSharedPreferences(PREFERENCES, MODE_PRIVATE).edit()
            .putString(KEY_TABS, array.toString())
            .putInt(KEY_SELECTED, selectedTab.coerceAtLeast(0))
            .apply()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putStringArrayList(STATE_TABS, ArrayList(tabs.map { it.url }))
        outState.putInt(STATE_SELECTED, selectedTab.coerceAtLeast(0))
        super.onSaveInstanceState(outState)
    }

    override fun onPause() {
        currentWebView()?.onPause()
        saveSession()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        currentWebView()?.onResume()
    }

    override fun onBackPressed() {
        val webView = currentWebView()
        if (webView?.canGoBack() == true) {
            webView.goBack()
        } else if (tabs.size > 1) {
            closeTab(selectedTab)
        } else {
            super.onBackPressed()
        }
    }

    private fun closeTab(closingIndex: Int) {
        if (closingIndex !in tabs.indices) return
        val closing = tabs.removeAt(closingIndex)
        if (fileChooserTab === closing.webView) {
            fileCallback?.onReceiveValue(null)
            fileCallback = null
            fileChooserTab = null
        }
        webHost.removeView(closing.webView)
        closing.webView.stopLoading()
        closing.webView.destroy()
        if (tabs.isEmpty()) {
            selectedTab = -1
            createTab()
        } else {
            val nextIndex = when {
                closingIndex < selectedTab -> selectedTab - 1
                closingIndex == selectedTab -> (closingIndex - 1).coerceAtLeast(0)
                else -> selectedTab
            }
            showTab(nextIndex)
        }
    }

    override fun onDestroy() {
        fileCallback?.onReceiveValue(null)
        fileCallback = null
        fileChooserTab = null
        tabs.forEach { tab ->
            tab.webView.stopLoading()
            tab.webView.destroy()
        }
        tabs.clear()
        super.onDestroy()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val TAG = "LinsoftBrowser"
        private const val HOME_URL = "https://www.google.com/"
        private const val PREFERENCES = "linsoft_browser"
        private const val KEY_HISTORY = "history"
        private const val KEY_BOOKMARKS = "bookmarks"
        private const val KEY_TABS = "tabs"
        private const val KEY_SELECTED = "selected_tab"
        private const val KEY_HOME = "home_url"
        private const val KEY_SEARCH = "search_engine"
        private const val KEY_LIGHT_THEME = "light_theme"
        private const val KEY_BLOCKING = "block_domains"
        private const val KEY_DARK_WEB = "dark_web"
        private const val STATE_TABS = "state_tabs"
        private const val STATE_SELECTED = "state_selected"
        private const val REQUEST_STORAGE = 4102
        private const val REQUEST_FILE = 4103
        private const val MAX_HISTORY = 100
        private const val MENU_NEW_TAB = 1
        private const val MENU_TABS = 2
        private const val MENU_BOOKMARKS = 3
        private const val MENU_HISTORY = 4
        private const val MENU_SHARE = 5
        private const val MENU_CLEAR_HISTORY = 6
        private const val MENU_DOWNLOADS = 7
        private const val MENU_CLEAR_DATA = 8
        private const val MENU_SETTINGS = 9
    }
}

package sk.linsoft.browser

import android.app.AlertDialog
import android.content.res.Configuration
import android.net.Uri
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.widget.Button
import android.widget.EditText
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowAlertDialog
import org.robolectric.shadows.ShadowPopupMenu

@RunWith(RobolectricTestRunner::class)
class BrowserUiTest {
    private fun find(view: View, predicate: (View) -> Boolean): View? {
        if (predicate(view)) return view
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                find(view.getChildAt(index), predicate)?.let { return it }
            }
        }
        return null
    }

    @Test
    fun tabOverviewCreatesAndCountsTabs() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            val root = controller.get().findViewById<View>(android.R.id.content)
            val tabs = find(root) { it is Button && it.contentDescription == "1 otvorených kariet" } as Button
            tabs.performClick()
            val dialog = ShadowAlertDialog.getLatestAlertDialog()
            assertNotNull(dialog)
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals("2 otvorených kariet", tabs.contentDescription)
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun httpNavigationShowsInsecureConnectionWarning() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            val root = controller.get().findViewById<View>(android.R.id.content)
            val webView = find(root) { it is WebView } as WebView
            shadowOf(webView).webViewClient.onPageStarted(webView, "http://example.test/", null)
            val warning = find(root) { it is TextView && it.text == "Nezabezpečené pripojenie HTTP" }
            assertNotNull(warning)
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun settingsPersistHomeSearchAndTheme() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            val activity = controller.get()
            val root = activity.findViewById<View>(android.R.id.content)
            (find(root) { it is Button && it.contentDescription == "Menu" } as Button).performClick()
            val menu = ShadowPopupMenu.getLatestPopupMenu()
            val item = (0 until menu.menu.size()).map { menu.menu.getItem(it) }
                .first { it.title == "Nastavenia" }
            Shadow.extract<ShadowPopupMenu>(menu).onMenuItemClickListener.onMenuItemClick(item)
            shadowOf(Looper.getMainLooper()).idle()
            val dialog = ShadowAlertDialog.getLatestAlertDialog()
            val content = shadowOf(dialog).view
            (find(content) { it is EditText } as EditText).setText("https://example.com/")
            (find(content) { it is Spinner } as Spinner).setSelection(1)
            (find(content) { it is Switch } as Switch).isChecked = true
            (find(content) { it is Switch && it.text.toString().startsWith("Tmavé webové") } as Switch).isChecked = true
            (find(content) { it is Switch && it.text.toString().startsWith("Blokovať") } as Switch).isChecked = true
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
            shadowOf(Looper.getMainLooper()).idle()
            val prefs = activity.getSharedPreferences("linsoft_browser", 0)
            assertEquals("https://example.com/", prefs.getString("home_url", null))
            assertEquals("Bing", prefs.getString("search_engine", null))
            assertEquals(true, prefs.getBoolean("light_theme", false))
            assertEquals(true, prefs.getBoolean("block_domains", false))
            assertEquals(true, prefs.getBoolean("dark_web", false))
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    @Config(qualifiers = "w320dp-h640dp")
    fun toolbarReflowsForNarrowAndWideScreens() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            val activity = controller.get()
            val root = activity.findViewById<View>(android.R.id.content)
            val back = find(root) { it is Button && it.contentDescription == "Späť" } as Button
            val menu = find(root) { it is Button && it.contentDescription == "Menu" } as Button
            assertNotSame(back.parent, menu.parent)
            activity.onConfigurationChanged(Configuration(activity.resources.configuration).apply {
                screenWidthDp = 600
            })
            assertSame(back.parent, menu.parent)
        } finally {
            controller.pause().stop().destroy()
        }
    }

    @Test
    fun blockingFiltersSubresourcesButNotTopLevelPages() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            val activity = controller.get()
            val root = activity.findViewById<View>(android.R.id.content)
            val webView = find(root) { it is WebView } as WebView
            (find(root) { it is Button && it.contentDescription == "Menu" } as Button).performClick()
            val menu = ShadowPopupMenu.getLatestPopupMenu()
            val settings = (0 until menu.menu.size()).map { menu.menu.getItem(it) }
                .first { it.title == "Nastavenia" }
            Shadow.extract<ShadowPopupMenu>(menu).onMenuItemClickListener.onMenuItemClick(settings)
            shadowOf(Looper.getMainLooper()).idle()
            val dialog = ShadowAlertDialog.getLatestAlertDialog()
            (find(shadowOf(dialog).view) {
                it is Switch && it.text.toString().startsWith("Blokovať")
            } as Switch).isChecked = true
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).performClick()
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(true, activity.getSharedPreferences("linsoft_browser", 0).getBoolean("block_domains", false))
            val client = shadowOf(webView).webViewClient
            fun request(url: String, mainFrame: Boolean) = object : WebResourceRequest {
                override fun getUrl(): Uri = Uri.parse(url)
                override fun isForMainFrame(): Boolean = mainFrame
                override fun isRedirect(): Boolean = false
                override fun hasGesture(): Boolean = false
                override fun getMethod(): String = "GET"
                override fun getRequestHeaders(): Map<String, String> = emptyMap()
            }
            assertNotNull(client.shouldInterceptRequest(webView, request("https://ad-assets.futurecdn.net/ad.js", false)))
            assertNull(client.shouldInterceptRequest(webView, request("https://ad-assets.futurecdn.net/", true)))
            assertNull(client.shouldInterceptRequest(webView, request("https://example.com/image.png", false)))
        } finally {
            controller.pause().stop().destroy()
        }
    }
}

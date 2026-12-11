package sk.linsoft.browser

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BrowserAddressTest {
    @Test
    fun addressesKeepExplicitSchemeAndDefaultToHttps() {
        assertEquals("https://example.com/path", BrowserAddress.resolve("example.com/path", "Google"))
        assertEquals("http://localhost:8080/", BrowserAddress.resolve("http://localhost:8080/", "Google"))
        assertEquals("https://localhost:8080", BrowserAddress.resolve("localhost:8080", "Google"))
    }

    @Test
    fun searchUsesChosenProviderAndEscapesQuery() {
        assertEquals("https://www.bing.com/search?q=hello%20world", BrowserAddress.resolve("hello world", "Bing"))
        assertEquals("https://duckduckgo.com/?q=test%20query", BrowserAddress.resolve("test query", "DuckDuckGo"))
        assertEquals("https://www.google.com/search?q=hello", BrowserAddress.resolve("hello", "Google"))
    }

    @Test
    fun rejectsUnsafeAndMalformedAddresses() {
        assertNull(BrowserAddress.resolve("", "Google"))
        assertNull(BrowserAddress.resolve("file://example.com/path", "Google"))
        assertNull(BrowserAddress.resolve("https://user:pass@example.com/", "Google"))
        assertNull(BrowserAddress.resolve("https://example.com/with space", "Google"))
        assertFalse(BrowserAddress.isWebUrl("https://"))
        assertTrue(BrowserAddress.isWebUrl("https://example.com/"))
    }
}

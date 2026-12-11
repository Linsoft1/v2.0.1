package sk.linsoft.browser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class BrowserAddressUnitTest {
    @Test
    fun resolvesAddressesAndSearchQueries() {
        assertEquals("https://example.com/path", BrowserAddress.resolve("example.com/path", "Google"))
        assertEquals("http://localhost:8080/", BrowserAddress.resolve("http://localhost:8080/", "Google"))
        assertEquals("https://www.bing.com/search?q=hello%20world", BrowserAddress.resolve("hello world", "Bing"))
        assertEquals("https://duckduckgo.com/?q=test%20query", BrowserAddress.resolve("test query", "DuckDuckGo"))
    }

    @Test
    fun rejectsUnsafeAndMalformedAddresses() {
        assertNull(BrowserAddress.resolve("", "Google"))
        assertNull(BrowserAddress.resolve("file://example.com/path", "Google"))
        assertNull(BrowserAddress.resolve("https://user:pass@example.com/", "Google"))
        assertNull(BrowserAddress.resolve("https://example.com/with space", "Google"))
    }
}

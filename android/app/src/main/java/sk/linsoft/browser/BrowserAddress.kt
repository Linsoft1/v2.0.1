package sk.linsoft.browser

import android.net.Uri
import java.util.Locale

internal object BrowserAddress {
    fun resolve(input: String, searchEngine: String): String? {
        val value = input.trim()
        if (value.isBlank()) return null
        val lower = value.lowercase(Locale.ROOT)
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return value.takeIf(::isWebUrl)
        }
        if (value.contains("://")) return null
        if (value.any(Char::isWhitespace) ||
            (!value.contains('.') && !value.startsWith("localhost", ignoreCase = true))
        ) {
            val searchUrl = when (searchEngine) {
                "Bing" -> "https://www.bing.com/search?q="
                "DuckDuckGo" -> "https://duckduckgo.com/?q="
                else -> "https://www.google.com/search?q="
            }
            return searchUrl + Uri.encode(value)
        }
        val candidate = "https://$value"
        return candidate.takeIf(::isWebUrl)
    }

    fun isWebUrl(value: String): Boolean {
        if (value.any(Char::isWhitespace)) return false
        val uri = Uri.parse(value)
        return uri.scheme?.lowercase(Locale.ROOT) in listOf("http", "https") &&
            !uri.host.isNullOrBlank() && uri.userInfo == null
    }
}

package sk.linsoft.browser

import java.io.Reader
import java.util.Locale

internal class DomainBlocklist(reader: Reader) {
    private val domains = reader.buffered().useLines { lines ->
        lines.mapNotNull { line ->
            val fields = line.trim().split(WHITESPACE, limit = 3)
            if (fields.size >= 2 && fields[0] == "0.0.0.0" && fields[1] != "0.0.0.0") {
                fields[1].lowercase(Locale.ROOT)
            } else {
                null
            }
        }.toHashSet()
    }

    fun contains(host: String): Boolean {
        var domain = host.trimEnd('.').lowercase(Locale.ROOT)
        while (domain.isNotEmpty()) {
            if (domain in domains) return true
            val dot = domain.indexOf('.')
            if (dot < 0) break
            domain = domain.substring(dot + 1)
        }
        return false
    }

    companion object {
        private val WHITESPACE = Regex("\\s+")
    }
}

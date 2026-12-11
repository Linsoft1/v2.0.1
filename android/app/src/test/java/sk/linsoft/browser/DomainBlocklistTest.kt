package sk.linsoft.browser

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DomainBlocklistTest {
    @Test
    fun matchesListedDomainsAndSubdomainsWithoutMatchingSuffixLookalikes() {
        val list = DomainBlocklist(
            "# comment\n0.0.0.0 ads.example\n0.0.0.0 tracker.test # comment\n127.0.0.1 localhost\n".reader(),
        )
        assertTrue(list.contains("ADS.EXAMPLE"))
        assertTrue(list.contains("cdn.ads.example."))
        assertTrue(list.contains("tracker.test"))
        assertFalse(list.contains("notads.example"))
        assertFalse(list.contains("ads.example.other"))
        assertFalse(list.contains("localhost"))
    }
}

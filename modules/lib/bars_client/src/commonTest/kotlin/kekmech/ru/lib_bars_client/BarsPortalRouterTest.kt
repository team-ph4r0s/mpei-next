package kekmech.ru.lib_bars_client

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BarsPortalRouterTest {

    @Test
    fun `allows valid full https bars urls`() {
        assertTrue(BarsPortalRouter.isAllowedPortalUrl("https://bars.mpei.ru"))
        assertTrue(BarsPortalRouter.isAllowedPortalUrl("https://bars.mpei.ru/"))
        assertTrue(BarsPortalRouter.isAllowedPortalUrl("https://bars.mpei.ru/bars_web/ST_Study/Main/Main"))
        assertTrue(BarsPortalRouter.isAllowedPortalUrl("https://bars.mpei.ru/BARS_Web/ST_Study/Main/Main"))
        assertTrue(BarsPortalRouter.isAllowedPortalUrl("https://BARS.MPEI.RU/bars_web/ST_Study/Main/Summary?semester=1#top"))
        assertTrue(BarsPortalRouter.isAllowedPortalUrl("https://bars.mpei.ru:443/bars_web/ST_Study/Main/Main"))
        assertTrue(BarsPortalRouter.isAllowedPortalUrl("https://bars.mpei.ru/bars_web/search?q=%D0%98%D0%B2%D0%B0%D0%BD%20%D0%9F"))
    }

    @Test
    fun `resolves valid relative and full urls`() {
        assertEquals(
            "https://bars.mpei.ru/bars_web",
            BarsPortalRouter.resolveSafeUrl("/bars_web"),
        )
        assertEquals(
            "https://bars.mpei.ru/bars_web/ST_Study/Main/Summary",
            BarsPortalRouter.resolveSafeUrl("/bars_web/ST_Study/Main/Summary"),
        )
        assertEquals(
            "https://bars.mpei.ru/BARS_Web/ST_Study/Main/Main",
            BarsPortalRouter.resolveSafeUrl("/BARS_Web/ST_Study/Main/Main"),
        )
        assertEquals(
            "https://bars.mpei.ru/bars_web/ST_Study/Main/Main?tab=1",
            BarsPortalRouter.resolveSafeUrl("HTTPS://BARS.MPEI.RU/bars_web/ST_Study/Main/Main?tab=1"),
        )
        assertEquals(
            "https://bars.mpei.ru/bars_web/ST_Study/Main/Main",
            BarsPortalRouter.resolveSafeUrl("https://bars.mpei.ru:443/bars_web/ST_Study/Main/Main"),
        )
    }

    @Test
    fun `rejects relative paths outside bars_web and protocol relative urls`() {
        assertFalse(BarsPortalRouter.isAllowedPortalUrl("/bars_web/ST_Study/Main/Main"))
        assertNull(BarsPortalRouter.resolveSafeUrl("/bars_web_evil/steal"))
        assertNull(BarsPortalRouter.resolveSafeUrl("/other/path"))
        assertNull(BarsPortalRouter.resolveSafeUrl("//bars.mpei.ru/bars_web/ST_Study/Main/Main"))
        assertNull(BarsPortalRouter.resolveSafeUrl("//evil.example/bars_web"))
    }

    @Test
    fun `rejects phishing domains and subdomains`() {
        val disallowed = listOf(
            "https://bars.mpei.ru.evil.com/bars_web",
            "https://evil.bars.mpei.ru/bars_web",
            "https://bars.mpei.ru./bars_web",
            "https://mpei.ru/bars_web",
            "https://bars-mpei.ru/bars_web",
            "https://evil.example/bars_web",
            "https://b\u0430rs.mpei.ru/bars_web",
            "https://bars.mpei.ru%00.evil.com/bars_web",
        )
        for (url in disallowed) {
            assertFalse(BarsPortalRouter.isAllowedPortalUrl(url), "Expected rejected: $url")
            assertNull(BarsPortalRouter.resolveSafeUrl(url), "Expected null: $url")
        }
    }

    @Test
    fun `rejects non https schemes`() {
        val disallowed = listOf(
            "http://bars.mpei.ru/bars_web/ST_Study/Main/Main",
            "javascript:alert(1)",
            "JAVASCRIPT://bars.mpei.ru/%0aalert(1)",
            "data:text/html,<script>alert(1)</script>",
            "file:///etc/passwd",
            "intent://bars.mpei.ru/bars_web#Intent;scheme=https;end",
            "ftp://bars.mpei.ru/bars_web",
        )
        for (url in disallowed) {
            assertFalse(BarsPortalRouter.isAllowedPortalUrl(url), "Expected rejected: $url")
            assertNull(BarsPortalRouter.resolveSafeUrl(url), "Expected null: $url")
        }
    }

    @Test
    fun `rejects non standard ports`() {
        val disallowed = listOf(
            "https://bars.mpei.ru:80/bars_web",
            "https://bars.mpei.ru:8080/bars_web",
            "https://bars.mpei.ru:8443/bars_web",
            "https://bars.mpei.ru:0443/bars_web",
            "https://bars.mpei.ru:/bars_web",
            "https://bars.mpei.ru:abc/bars_web",
            "https://[::1]:443/bars_web",
        )
        for (url in disallowed) {
            assertFalse(BarsPortalRouter.isAllowedPortalUrl(url), "Expected rejected: $url")
            assertNull(BarsPortalRouter.resolveSafeUrl(url), "Expected null: $url")
        }
    }

    @Test
    fun `rejects userinfo at sign in authority`() {
        val disallowed = listOf(
            "https://bars.mpei.ru@evil.com/bars_web",
            "https://user:pass@bars.mpei.ru/bars_web",
            "https://bars.mpei.ru:443@evil.com/bars_web",
            "https://bars.mpei.ru%40evil.com/bars_web",
        )
        for (url in disallowed) {
            assertFalse(BarsPortalRouter.isAllowedPortalUrl(url), "Expected rejected: $url")
            assertNull(BarsPortalRouter.resolveSafeUrl(url), "Expected null: $url")
        }
    }

    @Test
    fun `rejects backslashes and control characters`() {
        val disallowed = listOf(
            "https://bars.mpei.ru\\@evil.com",
            "https://bars.mpei.ru/bars_web\\..\\admin",
            "https://bars.mpei.ru/bars_web%5cadmin",
            "https://bars.mpei.ru/bars_web%5Cadmin",
            "https://bars.mpei.ru/bars_web/page\u0000",
            "https://bars.mpei.ru/bars_web/page\r\nSet-Cookie:a=b",
            "https://bars.mpei.ru/bars_web/page\t",
            "https://bars.mpei.ru/bars_web/page\u001f",
            "https://bars.mpei.ru/bars_web/page\u007f",
            "https://bars.mpei.ru/bars_web/page%00",
            "https://bars.mpei.ru/bars_web/page%0a",
            "https://bars.mpei.ru/bars_web/page%7f",
            "https://bars.mpei.ru/bars_web/page%2%00",
            " https://bars.mpei.ru/bars_web",
            "https://bars.mpei.ru/bars_web ",
            "",
        )
        for (url in disallowed) {
            assertFalse(BarsPortalRouter.isAllowedPortalUrl(url), "Expected rejected: $url")
            assertNull(BarsPortalRouter.resolveSafeUrl(url), "Expected null: $url")
        }
    }

    @Test
    fun `rejects raw and encoded path traversal`() {
        val disallowed = listOf(
            "https://bars.mpei.ru/bars_web/../admin",
            "https://bars.mpei.ru/bars_web/..",
            "https://bars.mpei.ru/bars_web/%2e%2e/admin",
            "https://bars.mpei.ru/bars_web/%2E%2E/admin",
            "https://bars.mpei.ru/bars_web/%2e./admin",
            "https://bars.mpei.ru/bars_web/.%2e/admin",
            "https://bars.mpei.ru/bars_web/%252e%252e/admin",
            "https://bars.mpei.ru/bars_web/page?next=../evil",
            "https://bars.mpei.ru/bars_web/page?next=%2e%2e/evil",
            "/bars_web/../admin",
            "/bars_web/%2e%2e/admin",
        )
        for (url in disallowed) {
            assertNull(BarsPortalRouter.resolveSafeUrl(url), "Expected null: $url")
            if (url.startsWith("https://")) {
                assertFalse(BarsPortalRouter.isAllowedPortalUrl(url), "Expected rejected: $url")
            }
        }
    }

    @Test
    fun `enforces maximum url length`() {
        val prefix = "https://bars.mpei.ru/bars_web/"
        val exactMax = prefix + "a".repeat(BarsPortalRouter.MAX_URL_LENGTH - prefix.length)
        val overMax = exactMax + "a"

        assertEquals(BarsPortalRouter.MAX_URL_LENGTH, exactMax.length)
        assertTrue(BarsPortalRouter.isAllowedPortalUrl(exactMax))
        assertEquals(exactMax, BarsPortalRouter.resolveSafeUrl(exactMax))

        assertFalse(BarsPortalRouter.isAllowedPortalUrl(overMax))
        assertNull(BarsPortalRouter.resolveSafeUrl(overMax))

        val relativeCausesOverflow = "/bars_web/" + "a".repeat(BarsPortalRouter.MAX_URL_LENGTH - 15)
        assertTrue(relativeCausesOverflow.length <= BarsPortalRouter.MAX_URL_LENGTH)
        assertNull(BarsPortalRouter.resolveSafeUrl(relativeCausesOverflow))
    }

    @Test
    fun `every catalog entry passes allowlist and covers all categories`() {
        assertTrue(BarsPortalRouter.CATALOG.isNotEmpty())
        val ids = BarsPortalRouter.CATALOG.map { it.id }
        assertEquals(ids.size, ids.toSet().size, "Catalog ids must be unique")

        for (entry in BarsPortalRouter.CATALOG) {
            assertTrue(entry.id.isNotBlank(), "Entry id must not be blank")
            assertTrue(entry.title.isNotBlank(), "Entry title must not be blank")
            assertTrue(entry.subtitle.isNotBlank(), "Entry subtitle must not be blank")
            assertTrue(
                BarsPortalRouter.isAllowedPortalUrl(entry.url),
                "Catalog entry ${entry.id} has disallowed url: ${entry.url}",
            )
            assertEquals(
                entry.url,
                BarsPortalRouter.resolveSafeUrl(entry.url),
                "Catalog entry ${entry.id} url must already be canonical",
            )
        }

        for (category in BarsPortalCategory.entries) {
            val entries = BarsPortalRouter.entriesFor(category)
            assertTrue(entries.isNotEmpty(), "Category $category must have at least one entry")
            assertTrue(entries.all { it.category == category })
        }
    }
}

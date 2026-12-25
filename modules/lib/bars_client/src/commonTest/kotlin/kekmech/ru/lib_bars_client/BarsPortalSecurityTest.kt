package kekmech.ru.lib_bars_client

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BarsPortalSecurityTest {

    @Test
    fun `rejects idn and cyrillic homoglyph lookalike hosts`() {
        val disallowed = listOf(
            "https://b\u0430rs.mpei.ru/bars_web",
            "https://bars.mp\u0435i.ru/bars_web",
            "https://b\u0430rs.mp\u0435i.ru/bars_web/ST_Study/Main/Main",
            "https://bars.m\u0440ei.ru/bars_web",
            "https://\u0430bars.mpei.ru/bars_web",
            "https://xn--brs-7cd.mpei.ru/bars_web",
            "https://xn--bars-43d.mpei.ru/bars_web",
            "https://bars.mpei.ru\u3002evil.com/bars_web",
            "https://bars\uFF0Empei.ru/bars_web",
        )
        assertAllRejected(disallowed)
    }

    @Test
    fun `rejects protocol relative urls`() {
        val disallowed = listOf(
            "//bars.mpei.ru/bars_web",
            "//bars.mpei.ru/bars_web/ST_Study/Main/Main",
            "//BARS.MPEI.RU/bars_web",
            "//evil.example/bars_web",
            "///bars.mpei.ru/bars_web",
            "//bars.mpei.ru:443/bars_web",
        )
        assertAllRejected(disallowed)
    }

    @Test
    fun `rejects mixed case dangerous schemes`() {
        val disallowed = listOf(
            "JaVaScRiPt:alert(1)",
            "jAvAsCrIpT://bars.mpei.ru/%0aalert(1)",
            "DATA:text/html,<script>alert(1)</script>",
            "DaTa:text/html;base64,PHNjcmlwdD5hbGVydCgxKTwvc2NyaXB0Pg==",
            "VbScRiPt:msgbox(1)",
            "vBsCrIpT:Execute(\"alert(1)\")",
            "InTeNt://bars.mpei.ru/bars_web#Intent;scheme=https;end",
            "FiLe:///etc/passwd",
            "HtTp://bars.mpei.ru/bars_web",
            "BlOb:https://bars.mpei.ru/bars_web",
        )
        assertAllRejected(disallowed)
    }

    @Test
    fun `rejects single and double encoded path traversal`() {
        val disallowed = listOf(
            "https://bars.mpei.ru/bars_web/%2e%2e/admin",
            "https://bars.mpei.ru/bars_web/%2E%2E/admin",
            "https://bars.mpei.ru/bars_web/%252e%252e/admin",
            "https://bars.mpei.ru/bars_web/%252E%252E/admin",
            "https://bars.mpei.ru/bars_web/%252fadmin",
            "https://bars.mpei.ru/bars_web/%252Fadmin",
            "https://bars.mpei.ru/bars_web/..%252fadmin",
            "https://bars.mpei.ru/bars_web/page?next=%252e%252e/evil",
            "https://bars.mpei.ru/bars_web/page?next=%2e%2e/evil",
            "https://bars.mpei.ru/bars_web/page?next=%252fadmin",
            "/bars_web/%252e%252e/admin",
            "/bars_web/%252fadmin",
            "/bars_web/%2e%2e/admin",
        )
        assertAllRejected(disallowed)
    }

    @Test
    fun `rejects encoded control chars and raw crlf`() {
        val disallowed = listOf(
            "https://bars.mpei.ru/bars_web/page%00",
            "https://bars.mpei.ru/bars_web/page%00.html",
            "https://bars.mpei.ru/bars_web/page%0a",
            "https://bars.mpei.ru/bars_web/page%0A",
            "https://bars.mpei.ru/bars_web/page%0d",
            "https://bars.mpei.ru/bars_web/page%0D",
            "https://bars.mpei.ru/bars_web/page%0d%0aSet-Cookie:a=b",
            "https://bars.mpei.ru/bars_web/page%7f",
            "https://bars.mpei.ru/bars_web/page%7F",
            "https://bars.mpei.ru/bars_web/page\r",
            "https://bars.mpei.ru/bars_web/page\n",
            "https://bars.mpei.ru/bars_web/page\r\nHeader:value",
            "https://bars.mpei.ru/bars_web/page?q=a\r\nb",
            "https://bars.mpei.ru/bars_web/page?q=a%00b",
            "https://bars.mpei.ru/bars_web/page?q=a%0db",
            "https://bars.mpei.ru/bars_web/page?q=a%0ab",
            "https://bars.mpei.ru/bars_web/page?q=a%7fb",
        )
        assertAllRejected(disallowed)
    }

    @Test
    fun `rejects authority confusion trailing dot and non 443 ports`() {
        val disallowed = listOf(
            "https://bars.mpei.ru@evil.example/bars_web",
            "https://user:pass@bars.mpei.ru/bars_web",
            "https://bars.mpei.ru:443@evil.example/bars_web",
            "https://bars.mpei.ru%40evil.example/bars_web",
            "https://user%40bars.mpei.ru/bars_web",
            "https://bars.mpei.ru./bars_web",
            "https://bars.mpei.ru.:443/bars_web",
            "https://bars.mpei.ru:80/bars_web",
            "https://bars.mpei.ru:8080/bars_web",
            "https://bars.mpei.ru:8443/bars_web",
            "https://bars.mpei.ru:0443/bars_web",
            "https://bars.mpei.ru:4430/bars_web",
            "https://bars.mpei.ru:/bars_web",
            "https://bars.mpei.ru:abc/bars_web",
        )
        assertAllRejected(disallowed)
    }

    @Test
    fun `allows legitimate https port 443 and cyrillic utf8 query strings`() {
        val canonicalCases = listOf(
            "https://bars.mpei.ru:443/bars_web/ST_Study/Main/Main" to
                "https://bars.mpei.ru/bars_web/ST_Study/Main/Main",
            "https://BARS.MPEI.RU:443/bars_web/ST_Study/Main/Summary?semester=2#grades" to
                "https://bars.mpei.ru/bars_web/ST_Study/Main/Summary?semester=2#grades",
            "https://bars.mpei.ru/bars_web/search?q=%D0%98%D0%B2%D0%B0%D0%BD%20%D0%9F" to
                "https://bars.mpei.ru/bars_web/search?q=%D0%98%D0%B2%D0%B0%D0%BD%20%D0%9F",
            "https://bars.mpei.ru:443/bars_web/Common/Directory?department=%D0%AD%D0%BD%D0%B5%D1%80%D0%B3%D0%B5%D1%82%D0%B8%D0%BA%D0%B0&name=%D0%9F%D0%B5%D1%82%D1%80%D0%BE%D0%B2" to
                "https://bars.mpei.ru/bars_web/Common/Directory?department=%D0%AD%D0%BD%D0%B5%D1%80%D0%B3%D0%B5%D1%82%D0%B8%D0%BA%D0%B0&name=%D0%9F%D0%B5%D1%82%D1%80%D0%BE%D0%B2",
            "https://bars.mpei.ru/bars_web/ST_Study/Main/Main?q=%d0%bc%d1%8d%d0%b8" to
                "https://bars.mpei.ru/bars_web/ST_Study/Main/Main?q=%d0%bc%d1%8d%d0%b8",
        )
        for ((input, expected) in canonicalCases) {
            assertTrue(BarsPortalRouter.isAllowedPortalUrl(input), "Expected allowed: $input")
            assertEquals(expected, BarsPortalRouter.resolveSafeUrl(input), "Unexpected canonical url for: $input")
        }
    }

    private fun assertAllRejected(urls: List<String>) {
        for (url in urls) {
            assertFalse(BarsPortalRouter.isAllowedPortalUrl(url), "Expected rejected: $url")
            assertNull(BarsPortalRouter.resolveSafeUrl(url), "Expected null: $url")
        }
    }
}

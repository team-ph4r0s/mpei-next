package kekmech.ru.lib_bars_client

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.forms.FormDataContent
import io.ktor.http.Cookie
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.Url
import io.ktor.utils.io.ByteReadChannel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class BarsSecurityHardeningTest {

    private val bars = Url("https://bars.mpei.ru/bars_web/ST_Study/Main/Main")
    private val jar = BarsCookieJar(now = { 1_000_000L })

    @Test
    fun `foreign redirect host is blocked`() = runTest {
        val log = mutableListOf<HttpRequestData>()
        val client = BarsClient(
            engine = MockEngine { request ->
                log += request
                respond(
                    content = "",
                    status = HttpStatusCode.Found,
                    headers = Headers.build { append(HttpHeaders.Location, "https://evil.example/steal") },
                )
            },
        )

        assertFailsWith<BarsNetworkException> { client.login("user", "pass") }
        assertEquals(1, log.size)
    }

    @Test
    fun `https to http downgrade redirect is blocked`() = runTest {
        val log = mutableListOf<HttpRequestData>()
        val client = BarsClient(
            engine = MockEngine { request ->
                log += request
                respond(
                    content = "",
                    status = HttpStatusCode.Found,
                    headers = Headers.build { append(HttpHeaders.Location, "http://bars.mpei.ru/BARS_Web") },
                )
            },
        )

        assertFailsWith<BarsNetworkException> { client.login("user", "pass") }
        assertEquals(1, log.size)
    }

    @Test
    fun `protocol relative redirect to foreign host is blocked`() = runTest {
        val log = mutableListOf<HttpRequestData>()
        val client = BarsClient(
            engine = MockEngine { request ->
                log += request
                respond(
                    content = "",
                    status = HttpStatusCode.Found,
                    headers = Headers.build { append(HttpHeaders.Location, "//evil.example/phish") },
                )
            },
        )

        assertFailsWith<BarsNetworkException> { client.login("user", "pass") }
        assertEquals(1, log.size)
    }

    @Test
    fun `redirect to different port is blocked`() = runTest {
        val log = mutableListOf<HttpRequestData>()
        val client = BarsClient(
            engine = MockEngine { request ->
                log += request
                respond(
                    content = "",
                    status = HttpStatusCode.Found,
                    headers = Headers.build { append(HttpHeaders.Location, "https://bars.mpei.ru:8443/BARS_Web") },
                )
            },
        )

        assertFailsWith<BarsNetworkException> { client.login("user", "pass") }
        assertEquals(1, log.size)
    }

    @Test
    fun `foreign login form action is blocked`() = runTest {
        val log = mutableListOf<HttpRequestData>()
        val client = BarsClient(
            engine = MockEngine { request ->
                log += request
                respond(loginPage(action = "https://evil.example/capture"), HttpStatusCode.OK, htmlHeaders())
            },
        )

        assertFailsWith<BarsNetworkException> { client.login("user", "pass") }
        assertEquals(1, log.size)
    }

    @Test
    fun `http downgrade in two factor form action is blocked`() = runTest {
        val log = mutableListOf<HttpRequestData>()
        val client = BarsClient(
            engine = MockEngine { request ->
                log += request
                val path = request.url.encodedPath.lowercase()
                when {
                    request.method == HttpMethod.Get && path == "/bars_web" ->
                        respond(loginPage(action = "/bars_web/"), HttpStatusCode.OK, htmlHeaders())
                    request.method == HttpMethod.Post && path == "/bars_web/" ->
                        respond(
                            twoFactorPage(
                                action = "http://bars.mpei.ru/bars_web/Auth/LoginCode",
                                sendCodeUrl = "/bars_web/Auth/JSON_SendAF2_Code",
                            ),
                            HttpStatusCode.OK,
                            htmlHeaders(),
                        )
                    else -> respond("", HttpStatusCode.NotFound)
                }
            },
        )

        assertIs<BarsLoginResult.TwoFactorRequired>(client.login("user", "pass", sendCode = false))
        val requestsBefore = log.size
        assertFailsWith<BarsNetworkException> { client.submitCode("123456") }
        assertEquals(requestsBefore, log.size)
    }

    @Test
    fun `status 307 preserves post method and form body`() = runTest {
        val log = mutableListOf<HttpRequestData>()
        val client = BarsClient(
            engine = MockEngine { request ->
                log += request
                val path = request.url.encodedPath.lowercase()
                when {
                    request.method == HttpMethod.Get && path == "/bars_web" ->
                        respond(loginPage(action = "/bars_web/"), HttpStatusCode.OK, htmlHeaders())
                    request.method == HttpMethod.Post && path == "/bars_web/" ->
                        respond(
                            content = "",
                            status = HttpStatusCode.TemporaryRedirect,
                            headers = Headers.build { append(HttpHeaders.Location, "/bars_web/Auth/LoginStep2") },
                        )
                    request.method == HttpMethod.Post && path == "/bars_web/auth/loginstep2" ->
                        respond(twoFactorPage(action = "/bars_web/Auth/LoginCode", sendCodeUrl = "/bars_web/Auth/JSON_SendAF2_Code"), HttpStatusCode.OK, htmlHeaders())
                    else -> respond("", HttpStatusCode.NotFound)
                }
            },
        )

        assertIs<BarsLoginResult.TwoFactorRequired>(client.login("user", "secret", sendCode = false))
        assertEquals(3, log.size)
        val redirected = log[2]
        assertEquals(HttpMethod.Post, redirected.method)
        val form = (redirected.body as FormDataContent).formData
        assertEquals("user", form["Account"])
        assertEquals("secret", form["Password"])
        assertEquals("tok1", form["__RequestVerificationToken"])
    }

    @Test
    fun `status 308 preserves post method and form body`() = runTest {
        val log = mutableListOf<HttpRequestData>()
        val client = BarsClient(
            engine = MockEngine { request ->
                log += request
                val path = request.url.encodedPath.lowercase()
                when {
                    request.method == HttpMethod.Get && path == "/bars_web" ->
                        respond(loginPage(action = "/bars_web/"), HttpStatusCode.OK, htmlHeaders())
                    request.method == HttpMethod.Post && path == "/bars_web/" ->
                        respond(
                            content = "",
                            status = HttpStatusCode.PermanentRedirect,
                            headers = Headers.build { append(HttpHeaders.Location, "/bars_web/Auth/LoginStep2") },
                        )
                    request.method == HttpMethod.Post && path == "/bars_web/auth/loginstep2" ->
                        respond(twoFactorPage(action = "/bars_web/Auth/LoginCode", sendCodeUrl = "/bars_web/Auth/JSON_SendAF2_Code"), HttpStatusCode.OK, htmlHeaders())
                    else -> respond("", HttpStatusCode.NotFound)
                }
            },
        )

        assertIs<BarsLoginResult.TwoFactorRequired>(client.login("user", "secret", sendCode = false))
        assertEquals(3, log.size)
        val redirected = log[2]
        assertEquals(HttpMethod.Post, redirected.method)
        val form = (redirected.body as FormDataContent).formData
        assertEquals("user", form["Account"])
        assertEquals("secret", form["Password"])
    }

    @Test
    fun `status 303 switches post to get and drops form body`() = runTest {
        val log = mutableListOf<HttpRequestData>()
        val client = BarsClient(
            engine = MockEngine { request ->
                log += request
                val path = request.url.encodedPath.lowercase()
                when {
                    request.method == HttpMethod.Get && path == "/bars_web" ->
                        respond(loginPage(action = "/bars_web/"), HttpStatusCode.OK, htmlHeaders())
                    request.method == HttpMethod.Post && path == "/bars_web/" ->
                        respond(
                            content = "",
                            status = HttpStatusCode.SeeOther,
                            headers = Headers.build { append(HttpHeaders.Location, "/bars_web/Auth/Next") },
                        )
                    request.method == HttpMethod.Get && path == "/bars_web/auth/next" ->
                        respond(twoFactorPage(action = "/bars_web/Auth/LoginCode", sendCodeUrl = "/bars_web/Auth/JSON_SendAF2_Code"), HttpStatusCode.OK, htmlHeaders())
                    else -> respond("", HttpStatusCode.NotFound)
                }
            },
        )

        assertIs<BarsLoginResult.TwoFactorRequired>(client.login("user", "secret", sendCode = false))
        assertEquals(3, log.size)
        val redirected = log[2]
        assertEquals(HttpMethod.Get, redirected.method)
        assertTrue(redirected.body !is FormDataContent)
    }

    @Test
    fun `existing query params are merged without double question mark`() = runTest {
        val log = mutableListOf<HttpRequestData>()
        val client = BarsClient(
            engine = MockEngine { request ->
                log += request
                val path = request.url.encodedPath.lowercase()
                when {
                    request.method == HttpMethod.Get && path == "/bars_web" ->
                        respond(loginPage(action = "/bars_web/"), HttpStatusCode.OK, htmlHeaders())
                    request.method == HttpMethod.Post && path == "/bars_web/" ->
                        respond(
                            twoFactorPage(
                                action = "/bars_web/Auth/LoginCode",
                                sendCodeUrl = "/bars_web/Auth/JSON_SendAF2_Code?existing=1",
                            ),
                            HttpStatusCode.OK,
                            htmlHeaders(),
                        )
                    path == "/bars_web/auth/json_sendaf2_code" ->
                        respond("""{"success":true,"message":"sent"}""", HttpStatusCode.OK, htmlHeaders())
                    else -> respond("", HttpStatusCode.NotFound)
                }
            },
        )

        assertIs<BarsLoginResult.TwoFactorRequired>(client.login("user", "pass", sendCode = true))
        val codeUrl = log.last().url.toString()
        assertEquals(1, codeUrl.count { it == '?' }, codeUrl)
        assertEquals("1", log.last().url.parameters["existing"])
        assertEquals("5", log.last().url.parameters["tid"])
    }

    @Test
    fun `matching localhost http base url works and foreign host is blocked`() = runTest {
        val client = BarsClient(
            endpoints = BarsEndpoints(baseUrl = "http://localhost:8080"),
            engine = MockEngine { request ->
                when (request.url.encodedPath) {
                    "/BARS_Web" -> respond(loginPage(action = "/BARS_Web/"), HttpStatusCode.OK, htmlHeaders())
                    "/BARS_Web/" -> respond(
                        content = "",
                        status = HttpStatusCode.Found,
                        headers = Headers.build { append(HttpHeaders.Location, "http://evil.example/BARS_Web") },
                    )
                    else -> respond("", HttpStatusCode.NotFound)
                }
            },
        )

        assertFailsWith<BarsNetworkException> { client.login("user", "pass") }
    }

    @Test
    fun `oversized declared content length is rejected`() = runTest {
        val client = BarsClient(
            engine = MockEngine {
                respond(
                    content = "small",
                    status = HttpStatusCode.OK,
                    headers = Headers.build {
                        append(HttpHeaders.ContentType, "text/html; charset=utf-8")
                        append(HttpHeaders.ContentLength, (5 * 1024 * 1024 + 1).toString())
                    },
                )
            },
        )

        assertFailsWith<BarsNetworkException> { client.login("user", "pass") }
    }

    @Test
    fun `oversized streaming response body without content length is rejected`() = runTest {
        val oversized = ByteArray(5 * 1024 * 1024 + 1) { 'a'.code.toByte() }
        val client = BarsClient(
            engine = MockEngine {
                respond(
                    content = ByteReadChannel(oversized),
                    status = HttpStatusCode.OK,
                    headers = htmlHeaders(),
                )
            },
        )

        assertFailsWith<BarsNetworkException> { client.login("user", "pass") }
    }

    @Test
    fun `case insensitive cookie path matches bars web endpoints`() = runTest {
        jar.addCookie(bars, Cookie("sess", "1", path = "/BARS_Web"))

        assertEquals(listOf("sess"), jar.get(Url("https://bars.mpei.ru/bars_web/ST_Study/Main/Summary")).map { it.name })
        assertEquals(listOf("sess"), jar.get(Url("https://bars.mpei.ru/bars_web")).map { it.name })
        assertTrue(jar.get(Url("https://bars.mpei.ru/bars_web_other")).isEmpty())
    }

    @Test
    fun `case insensitive cookie replacement avoids duplicates`() = runTest {
        jar.addCookie(bars, Cookie("sess", "old", path = "/BARS_Web"))
        jar.addCookie(bars, Cookie("sess", "new", path = "/bars_web"))

        val matched = jar.get(Url("https://bars.mpei.ru/bars_web/ST_Study/Main/Main"))
        assertEquals(listOf("new"), matched.map { it.value })
    }

    @Test
    fun `host only cookie is not sent to subdomain`() = runTest {
        jar.addCookie(bars, Cookie("sess", "1", path = "/"))

        assertEquals(listOf("sess"), jar.get(Url("https://bars.mpei.ru/bars_web")).map { it.name })
        assertTrue(jar.get(Url("https://sub.bars.mpei.ru/bars_web")).isEmpty())
    }

    @Test
    fun `restored v1 cookie defaults to host only`() = runTest {
        val restored = BarsCookieJar(
            initial = listOf(BarsCookie("sess", "1", "bars.mpei.ru", "/", null, secure = false, httpOnly = true)),
            now = { 1_000_000L },
        )

        assertEquals(listOf("sess"), restored.get(Url("https://bars.mpei.ru/")).map { it.name })
        assertTrue(restored.get(Url("https://sub.bars.mpei.ru/")).isEmpty())
    }

    @Test
    fun `foreign and public suffix cookie domains are rejected`() = runTest {
        var changes = 0
        jar.onChanged = { changes++ }

        jar.addCookie(bars, Cookie("a", "1", domain = "evil.com", path = "/"))
        jar.addCookie(bars, Cookie("b", "1", domain = "notmpei.ru", path = "/"))
        jar.addCookie(bars, Cookie("c", "1", domain = ".ru", path = "/"))
        jar.addCookie(bars, Cookie("d", "1", domain = "ru", path = "/"))
        jar.addCookie(bars, Cookie("e", "1", domain = ".com.ru", path = "/"))
        jar.addCookie(bars, Cookie("f", "1", domain = "mpei.ru.", path = "/"))
        jar.addCookie(bars, Cookie("g", "1", domain = "..mpei.ru", path = "/"))
        jar.addCookie(Url("http://127.0.0.1/"), Cookie("h", "1", domain = "0.0.1", path = "/"))

        assertTrue(jar.snapshot().isEmpty())
        assertEquals(0, changes)
    }

    @Test
    fun `concurrent snapshot and add cookie stay consistent`() = runTest {
        coroutineScope {
            repeat(20) { index ->
                launch {
                    jar.addCookie(bars, Cookie("c$index", "$index", path = "/"))
                }
                launch {
                    jar.snapshot()
                }
            }
        }
        assertEquals(20, jar.snapshot().size)
    }

    private companion object {
        fun htmlHeaders() = Headers.build { append(HttpHeaders.ContentType, "text/html; charset=utf-8") }

        fun loginPage(action: String) = """
<html><body><form action="$action" method="post">
  <input name="__RequestVerificationToken" type="hidden" value="tok1">
  <input id="Account" name="Account" type="text">
  <input id="Password" name="Password" type="password">
</form></body></html>
"""

        fun twoFactorPage(action: String, sendCodeUrl: String) = """
<html><body>
<form action="$action" method="post">
  <input name="__RequestVerificationToken" type="hidden" value="tok2">
  <input id="Account" name="Account" type="hidden" value="user">
  <input id="AF2_Code" name="AF2_Code" type="text" maxlength="6">
  <a id="btnSend" href="#" onclick="af2_code_send('btnSend', '$sendCodeUrl', '5', '6');" data-text="Войти по одноразовому коду">Код</a>
</form>
<script>
  function af2_code_send(btnId, url, tid, af2_len) { }
  jQuery(document).ready(function() { af2_code_send('btnSend', '$sendCodeUrl', '5', '6'); });
</script>
</body></html>
"""
    }
}

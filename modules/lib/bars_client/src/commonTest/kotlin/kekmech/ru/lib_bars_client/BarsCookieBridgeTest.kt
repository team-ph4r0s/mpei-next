package kekmech.ru.lib_bars_client

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.util.date.getTimeMillis
import kekmech.ru.lib_bars_parser.BarsMarksPage
import kekmech.ru.lib_bars_parser.BarsMarksPart
import kekmech.ru.lib_bars_parser.BarsRating
import kekmech.ru.lib_bars_parser.BarsSendCodeResult
import kekmech.ru.lib_bars_parser.BarsSummaryPage
import kekmech.ru.lib_bars_parser.BarsTwoFactorProvider
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class BarsCookieBridgeTest {

    @Test
    fun `default portalCookies implementation returns empty list`() {
        val api: BarsApi = FakeBarsApi()
        assertTrue(api.portalCookies().isEmpty())
    }

    @Test
    fun `portalCookies is empty before sign in`() {
        val client = BarsClient(
            engine = MockEngine { respond("", HttpStatusCode.NotFound) },
        )
        assertTrue(client.portalCookies().isEmpty())
    }

    @Test
    fun `portalCookies returns only active bars mpei ru cookies after restore`() = runTest {
        val futureMillis = getTimeMillis() + 600_000L
        val pastMillis = getTimeMillis() - 600_000L
        val store = InMemoryBarsSessionStore()
        store.save(
            BarsStoredSession(
                cookies = listOf(
                    BarsCookie("sid", "s-val", "bars.mpei.ru", "/", null, secure = true, httpOnly = true),
                    BarsCookie("auth", "a-val", "BARS.MPEI.RU", "/bars_web", futureMillis, secure = true, httpOnly = true),
                    BarsCookie("dot", "d-val", ".bars.mpei.ru", "/", futureMillis, secure = true, httpOnly = false),
                    BarsCookie("expired", "old", "bars.mpei.ru", "/", pastMillis, secure = true, httpOnly = true),
                    BarsCookie("parent", "p-val", "mpei.ru", "/", futureMillis, secure = true, httpOnly = true),
                    BarsCookie("parentDot", "pd-val", ".mpei.ru", "/", futureMillis, secure = true, httpOnly = true),
                    BarsCookie("sub", "sub-val", "sub.bars.mpei.ru", "/", futureMillis, secure = true, httpOnly = true),
                    BarsCookie("lookalike", "l-val", "notbars.mpei.ru", "/", futureMillis, secure = true, httpOnly = true),
                    BarsCookie("doubleDot", "dd-val", "..bars.mpei.ru", "/", futureMillis, secure = true, httpOnly = true),
                    BarsCookie("trailingDot", "td-val", "bars.mpei.ru.", "/", futureMillis, secure = true, httpOnly = true),
                    BarsCookie("foreign", "f-val", "evil.example.com", "/", futureMillis, secure = true, httpOnly = true),
                ),
                studentId = STUDENT_ID,
            ),
        )
        val client = BarsClient(
            engine = MockEngine { respond("", HttpStatusCode.NotFound) },
            sessionStore = store,
        )

        assertTrue(client.restoreSession())
        val cookies = client.portalCookies()
        assertEquals(setOf("sid", "auth", "dot"), cookies.map { it.name }.toSet())
    }

    @Test
    fun `portalCookies excludes broader domain cookies received during login`() = runTest {
        val client = BarsClient(
            engine = MockEngine { request ->
                val path = request.url.encodedPath.lowercase()
                when {
                    request.method == HttpMethod.Get && path == "/bars_web" -> respond(
                        LOGIN_PAGE,
                        HttpStatusCode.OK,
                        Headers.build {
                            append(HttpHeaders.ContentType, "text/html; charset=utf-8")
                            append(HttpHeaders.SetCookie, "ASP.NET_SessionId=sess1; Path=/; Secure; HttpOnly")
                            append(HttpHeaders.SetCookie, "shared=nope; Domain=.mpei.ru; Path=/; Secure; HttpOnly")
                        },
                    )
                    request.method == HttpMethod.Post && path == "/bars_web/" -> respond(
                        MARKS_PAGE,
                        HttpStatusCode.OK,
                        Headers.build {
                            append(HttpHeaders.ContentType, "text/html; charset=utf-8")
                            append(HttpHeaders.SetCookie, ".ASPXAUTH=tok1; Path=/; Secure; HttpOnly")
                        },
                    )
                    else -> respond("", HttpStatusCode.NotFound)
                }
            },
        )

        assertIs<BarsLoginResult.LoggedIn>(client.login("student", "placeholder", sendCode = false))
        assertEquals(
            mapOf("ASP.NET_SessionId" to "sess1", ".ASPXAUTH" to "tok1"),
            client.portalCookies().associate { it.name to it.value },
        )
    }

    @Test
    fun `portalCookies updates on renewal and clears on session expiry`() = runTest {
        var expired = false
        val client = BarsClient(
            engine = MockEngine { request ->
                val path = request.url.encodedPath.lowercase()
                when {
                    request.method == HttpMethod.Get && path == "/bars_web" -> respond(
                        LOGIN_PAGE,
                        HttpStatusCode.OK,
                        Headers.build {
                            append(HttpHeaders.ContentType, "text/html; charset=utf-8")
                            append(HttpHeaders.SetCookie, "sid=v1; Path=/; Secure; HttpOnly")
                        },
                    )
                    request.method == HttpMethod.Post && path == "/bars_web/" -> respond(
                        MARKS_PAGE,
                        HttpStatusCode.OK,
                        Headers.build {
                            append(HttpHeaders.ContentType, "text/html; charset=utf-8")
                        },
                    )
                    path == "/bars_web/st_study/main/main" -> if (expired) {
                        respond(LOGIN_PAGE, HttpStatusCode.OK, htmlHeaders())
                    } else {
                        respond(
                            MARKS_PAGE,
                            HttpStatusCode.OK,
                            Headers.build {
                                append(HttpHeaders.ContentType, "text/html; charset=utf-8")
                                append(HttpHeaders.SetCookie, "sid=v2; Path=/; Secure; HttpOnly")
                            },
                        )
                    }
                    else -> respond("", HttpStatusCode.NotFound)
                }
            },
        )

        assertIs<BarsLoginResult.LoggedIn>(client.login("student", "placeholder", sendCode = false))
        assertEquals("v1", client.portalCookies().single().value)

        client.loadMarksPage()
        assertEquals("v2", client.portalCookies().single().value)

        expired = true
        assertFailsWith<BarsSessionExpiredException> { client.loadMarksPage() }
        assertTrue(client.portalCookies().isEmpty())
    }

    @Test
    fun `portalCookies is empty after logout`() = runTest {
        var logoutCalled = false
        val store = InMemoryBarsSessionStore()
        store.save(
            BarsStoredSession(
                cookies = listOf(
                    BarsCookie("sid", "s-val", "bars.mpei.ru", "/", null, secure = true, httpOnly = true),
                ),
                studentId = STUDENT_ID,
            ),
        )
        val client = BarsClient(
            engine = MockEngine { request ->
                if (request.url.encodedPath.lowercase() == "/bars_web/auth/exit") {
                    logoutCalled = true
                    respond(LOGIN_PAGE, HttpStatusCode.OK, htmlHeaders())
                } else {
                    respond("", HttpStatusCode.NotFound)
                }
            },
            sessionStore = store,
        )

        assertTrue(client.restoreSession())
        assertEquals(1, client.portalCookies().size)

        client.logout()
        assertTrue(logoutCalled)
        assertTrue(client.portalCookies().isEmpty())
    }

    private class FakeBarsApi : BarsApi {
        override val studentId: String? = null
        override suspend fun login(
            login: String,
            password: String,
            rememberMe: Boolean,
            sendCode: Boolean,
        ): BarsLoginResult = error("unused")
        override suspend fun sendCode(provider: BarsTwoFactorProvider?): BarsSendCodeResult = error("unused")
        override suspend fun submitCode(code: String): BarsLoginResult = error("unused")
        override suspend fun restoreSession(): Boolean = false
        override suspend fun loadMarksPage(studentId: String?): BarsMarksPage = error("unused")
        override suspend fun loadSummary(semesterId: String?, studentId: String?): BarsSummaryPage = error("unused")
        override suspend fun loadSemesterMarks(semesterId: String, studentId: String?): BarsMarksPart = error("unused")
        override suspend fun loadRating(semesterId: String, studentId: String?): BarsRating? = error("unused")
        override suspend fun loadAttendance(semesterId: String?, studentId: String?): BarsAttendance = error("unused")
        override suspend fun logout() = Unit
    }

    private companion object {
        const val STUDENT_ID = "11111111-2222-3333-4444-555555555555"

        fun htmlHeaders() = Headers.build { append(HttpHeaders.ContentType, "text/html; charset=utf-8") }

        const val LOGIN_PAGE = """
<html><body><form action="/bars_web/" method="post">
  <input name="__RequestVerificationToken" type="hidden" value="tok1">
  <input id="Account" name="Account" type="text">
  <input id="Password" name="Password" type="password">
</form></body></html>
"""

        const val MARKS_PAGE = """
<html><body>
<a href="/bars_web/ST_Study/Main/Main?studentID=11111111-2222-3333-4444-555555555555">Оценки</a>
<div id="div-FormHeader"><div class="row"><div class="col-sm"><span class="fw-bold">Иванов Иван Иванович (№ЗК - 0)</span></div></div></div>
<div id="div-Student_SemesterSheet__Mark">
  <div class="my-2"><div data-bs-toggle="collapse" data-bs-target="#s_ss_0">Химия, Орлов О.О., экзамен, 2ЗЕ</div></div>
  <div id="s_ss_0" class="collapse"><table><tbody>
    <tr><td>1. КМ</td><td>100</td><td>5</td><td>4  (01.01.26)</td></tr>
  </tbody></table></div>
</div>
</body></html>
"""
    }
}

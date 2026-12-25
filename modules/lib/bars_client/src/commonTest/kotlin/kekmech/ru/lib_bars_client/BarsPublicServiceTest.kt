package kekmech.ru.lib_bars_client

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kekmech.ru.lib_bars_parser.BarsPublicParser
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BarsPublicServiceTest {

    @Test
    fun `online load populates cache and returns fromCache false`() = runTest {
        val requests = mutableListOf<HttpRequestData>()
        val cache = InMemoryPublicTextCache()
        val payload = """[{"id":"1","text":"ИВТИ","disabled":false}]"""
        val engine = MockEngine { request ->
            requests += request
            respond(
                content = payload,
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val service = BarsPublicService(engine = engine, cache = cache)

        val result = service.loadInstitutes()

        assertFalse(result.fromCache)
        assertNull(result.error)
        assertEquals(BarsPublicParser.parseInstitutesJson(payload), result.data)
        assertEquals(payload, cache.get("bars_public_v1:institutes"))
        assertEquals(1, requests.size)
        assertEquals("/bars_web/Open/EmployeeSchedule/JSON_AE_inst", requests.single().url.encodedPath)
        service.close()
    }

    @Test
    fun `server failure falls back to cached response`() = runTest {
        val requests = mutableListOf<HttpRequestData>()
        val cache = InMemoryPublicTextCache()
        val html = "<table><tr><td>Иванов И.И.</td></tr></table>"
        var failNext = false
        val engine = MockEngine { request ->
            requests += request
            if (failNext) {
                respond(content = "Internal Server Error", status = HttpStatusCode.InternalServerError)
            } else {
                respond(
                    content = html,
                    status = HttpStatusCode.OK,
                    headers = headersOf(HttpHeaders.ContentType, ContentType.Text.Html.toString()),
                )
            }
        }
        val service = BarsPublicService(engine = engine, cache = cache)

        val online = service.loadEmployeeSchedule(instituteId = "inst-42")
        assertFalse(online.fromCache)
        assertNull(online.error)
        assertEquals(html, cache.get("bars_public_v1:employee_schedule:inst-42"))

        failNext = true
        val fallback = service.loadEmployeeSchedule(instituteId = "inst-42")

        assertTrue(fallback.fromCache)
        assertNotNull(fallback.error)
        assertEquals(online.data, fallback.data)
        assertEquals(2, requests.size)
        assertEquals("inst-42", requests[0].url.parameters["instID"])
        assertEquals("inst-42", requests[1].url.parameters["instID"])
        service.close()
    }

    @Test
    fun `failure with empty cache returns empty list and error`() = runTest {
        val engine = MockEngine {
            respond(content = "Service Unavailable", status = HttpStatusCode.ServiceUnavailable)
        }
        val service = BarsPublicService(engine = engine, cache = InMemoryPublicTextCache())

        val result = service.loadDirectory(BarsDirectoryKind.COORDINATORS)

        assertTrue(result.data.isEmpty())
        assertFalse(result.fromCache)
        assertNotNull(result.error)
        service.close()
    }

    @Test
    fun `invalid instituteId is rejected without hitting http engine`() = runTest {
        val requests = mutableListOf<HttpRequestData>()
        val engine = MockEngine { request ->
            requests += request
            respond(content = "<table></table>", status = HttpStatusCode.OK)
        }
        val service = BarsPublicService(engine = engine, cache = InMemoryPublicTextCache())
        val invalidIds = listOf("../evil", "a&b=c", "")

        for (invalidId in invalidIds) {
            val result = service.loadEmployeeSchedule(instituteId = invalidId)
            assertTrue(result.data.isEmpty())
            assertFalse(result.fromCache)
            assertEquals("Некорректный идентификатор института", result.error)
        }

        assertTrue(requests.isEmpty())
        service.close()
    }

    @Test
    fun `public requests never send cookie header`() = runTest {
        val requests = mutableListOf<HttpRequestData>()
        val engine = MockEngine { request ->
            requests += request
            respond(
                content = "[]",
                status = HttpStatusCode.OK,
                headers = headersOf(
                    HttpHeaders.SetCookie to listOf("ASP.NET_SessionId=secret; Path=/; HttpOnly"),
                ),
            )
        }
        val service = BarsPublicService(engine = engine, cache = InMemoryPublicTextCache())

        // Execute multiple sequential requests after server tries to set a cookie.
        service.loadInstitutes()
        service.loadEmployeeSchedule(instituteId = "123")
        service.loadDirectory(BarsDirectoryKind.COORDINATORS)
        service.loadDirectory(BarsDirectoryKind.SF_RESPONSIBLES)

        assertEquals(4, requests.size)
        for (request in requests) {
            assertNull(request.headers[HttpHeaders.Cookie])
            assertTrue(request.headers.getAll(HttpHeaders.Cookie).isNullOrEmpty())
        }
        assertEquals(
            "/bars_web/OpenR/PermissionGroup_coordinator/Main",
            requests[2].url.encodedPath,
        )
        assertEquals(
            "/bars_web/OpenR/PermissionGroup_sf_resp/Main",
            requests[3].url.encodedPath,
        )
        service.close()
    }
}

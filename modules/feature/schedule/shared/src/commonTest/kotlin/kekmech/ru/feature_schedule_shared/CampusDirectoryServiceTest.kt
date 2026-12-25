package kekmech.ru.feature_schedule_shared

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.ServerResponseException
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kekmech.ru.lib_http.ClientIdentity
import kekmech.ru.lib_http.createHttpClient
import kekmech.ru.lib_mpei_api.MpeiScheduleApi
import kekmech.ru.lib_settings.InMemoryKeyValueStore
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

internal class CampusDirectoryServiceTest {

    private val jsonHeaders = headersOf(HttpHeaders.ContentType, "application/json")
    private val requests = mutableListOf<String>()

    private var status: HttpStatusCode = HttpStatusCode.OK
    private var buildingsBody: String = """[
        {"buildingOid":1,"name":"Корпус М","abbr":"М","address":"Красноказарменная 17","hidden":0,"availableforgetfreeauditorium":1,"latitude":55.75,"longitude":37.70},
        {"buildingOid":2,"name":"Скрытый","hidden":1},
        {"buildingOid":3,"name":"Корпус А","abbr":"А","address":"Красноказарменная 14","hidden":0,"availableforgetfreeauditorium":0,"latitude":55.76,"longitude":37.71}
    ]"""
    private var auditoriumsBody: String = """[
        {"auditoriumOid":10,"number":"205","name":"Е-205","buildingOid":7,"building":"Е","amount":60,"typeOfAuditorium":"Лекционная","computerEquipment":0,"mediaEquipment":1},
        {"auditoriumOid":11,"name":"-"}
    ]"""
    private var facultiesBody: String = """[
        {"facultyOid":20,"name":"ИЭТ","abbr":"ИЭТ","institute":"НИУ МЭИ"},
        {"facultyOid":21,"name":"!Не определена"}
    ]"""
    private var chairsBody: String = """[
        {"chairOid":30,"name":"Физика","abbr":"Физ","facultyOid":20,"faculty":"ИЭТ"},
        {"chairOid":31,"name":"!Не определена"}
    ]"""

    private fun service(store: InMemoryKeyValueStore = InMemoryKeyValueStore()): CampusDirectoryService {
        val engine = MockEngine { request ->
            val path = request.url.encodedPath
            requests += path
            if (status != HttpStatusCode.OK) {
                return@MockEngine respond("", status, jsonHeaders)
            }
            val body = when {
                path.endsWith("/dictionary/buildings") -> buildingsBody
                path.endsWith("/dictionary/auditoriums") -> auditoriumsBody
                path.endsWith("/dictionary/faculties") -> facultiesBody
                path.endsWith("/dictionary/chairs") -> chairsBody
                else -> "[]"
            }
            respond(body, HttpStatusCode.OK, jsonHeaders)
        }
        val api = MpeiScheduleApi(
            client = createHttpClient(ClientIdentity("test/1.0", "iOS", "ru", "0.5.2"), engine),
            baseUrl = { "https://ts.mpei.ru/api/" },
        )
        return CampusDirectoryService(api, store)
    }

    @Test
    fun `second call without forceRefresh hits memory with zero extra HTTP requests`() = runTest {
        val store = InMemoryKeyValueStore()
        val directory = service(store)

        val firstBuildings = directory.buildings()
        val secondBuildings = directory.buildings()
        val firstAuditoriums = directory.auditoriums()
        val secondAuditoriums = directory.auditoriums()
        val firstFaculties = directory.faculties()
        val secondFaculties = directory.faculties()
        val firstChairs = directory.chairs()
        val secondChairs = directory.chairs()

        assertEquals(firstBuildings, secondBuildings)
        assertEquals(listOf("Корпус А", "Корпус М"), firstBuildings.map { it.name })
        assertEquals(firstAuditoriums, secondAuditoriums)
        assertEquals(listOf("Е-205"), firstAuditoriums.map { it.name })
        assertEquals(firstFaculties, secondFaculties)
        assertEquals(listOf("ИЭТ"), firstFaculties.map { it.name })
        assertEquals(firstChairs, secondChairs)
        assertEquals(listOf("Физика"), firstChairs.map { it.name })
        assertEquals(
            listOf(
                "/api/dictionary/buildings",
                "/api/dictionary/auditoriums",
                "/api/dictionary/faculties",
                "/api/dictionary/chairs",
            ),
            requests,
        )
    }

    @Test
    fun `forceRefresh re-fetches and updates KeyValueStore`() = runTest {
        val store = InMemoryKeyValueStore()
        val directory = service(store)

        val initial = directory.buildings()
        assertEquals(listOf("Корпус А", "Корпус М"), initial.map { it.name })

        buildingsBody = """[
            {"buildingOid":9,"name":"Корпус В","abbr":"В","address":"Энергетический пр. 3","hidden":0,"availableforgetfreeauditorium":1,"latitude":55.77,"longitude":37.72}
        ]"""
        val refreshed = directory.buildings(forceRefresh = true)
        assertEquals(listOf("Корпус В"), refreshed.map { it.name })
        assertEquals(2, requests.size)

        // A new instance backed by the same store reads the updated persisted copy without hitting the network.
        requests.clear()
        val reopened = service(store)
        assertEquals(listOf("Корпус В"), reopened.cachedBuildings().map { it.name })
        assertEquals(listOf("Корпус В"), reopened.buildings().map { it.name })
        assertTrue(requests.isEmpty())
    }

    @Test
    fun `offline fallback returns persisted cached list on HTTP 500`() = runTest {
        val store = InMemoryKeyValueStore()
        val warm = service(store)
        val expectedBuildings = warm.buildings()
        val expectedAuditoriums = warm.auditoriums()
        val expectedFaculties = warm.faculties()
        val expectedChairs = warm.chairs()

        // Simulate app restart with network returning HTTP 500.
        status = HttpStatusCode.InternalServerError
        val cold = service(store)
        requests.clear()

        assertEquals(expectedBuildings, cold.buildings(forceRefresh = true))
        assertEquals(expectedAuditoriums, cold.auditoriums(forceRefresh = true))
        assertEquals(expectedFaculties, cold.faculties(forceRefresh = true))
        assertEquals(expectedChairs, cold.chairs(forceRefresh = true))
        assertEquals(4, requests.size)
    }

    @Test
    fun `initial load without cache propagates HTTP 500`() = runTest {
        status = HttpStatusCode.InternalServerError
        val directory = service()

        assertFailsWith<ServerResponseException> {
            directory.buildings()
        }
    }

    @Test
    fun `clearCache wipes memory and persisted store`() = runTest {
        val store = InMemoryKeyValueStore()
        val directory = service(store)

        directory.buildings()
        directory.auditoriums()
        directory.faculties()
        directory.chairs()
        assertEquals(2, directory.cachedBuildings().size)
        assertEquals(1, directory.cachedAuditoriums().size)

        directory.clearCache()

        assertTrue(directory.cachedBuildings().isEmpty())
        assertTrue(directory.cachedAuditoriums().isEmpty())

        // A fresh instance sharing the store also sees nothing cached and must hit the network.
        requests.clear()
        val reopened = service(store)
        assertTrue(reopened.cachedBuildings().isEmpty())
        assertTrue(reopened.cachedAuditoriums().isEmpty())
        assertEquals(2, reopened.buildings().size)
        assertEquals(1, reopened.auditoriums().size)
        assertEquals(1, reopened.faculties().size)
        assertEquals(1, reopened.chairs().size)
        assertEquals(4, requests.size)
    }
}

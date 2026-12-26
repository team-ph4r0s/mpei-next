package kekmech.ru.feature_map_shared

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.ServerResponseException
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kekmech.ru.lib_http.ClientIdentity
import kekmech.ru.lib_http.createHttpClient
import kekmech.ru.lib_settings.InMemoryKeyValueStore
import kotlinx.coroutines.test.runTest
import kotlinx.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class MapMarkersBundledFallbackTest {

    private val plainHeaders = headersOf(HttpHeaders.ContentType, "text/plain; charset=utf-8")

    private val bundledJson = """[
        {"uid":"b-25","name":"Корпус А","address":"Красноказарменная ул., 14","location":{"lat":55.755,"lng":37.708},"type":"BUILDING","buildingOid":25},
        {"uid":"b-12","name":"Корпус М","address":"Красноказарменная ул., 17","location":{"lat":55.756,"lng":37.710},"type":"BUILDING","buildingOid":12},
        {"uid":"f-1","name":"Столовая","address":"Энергетическая ул., 13","location":{"lat":55.757,"lng":37.711},"type":"FOOD"}
    ]"""

    private val remoteJson = """[
        {"uid":"cached-99","name":"Корпус Г","address":"Красноказарменная ул., 13","location":{"lat":55.754,"lng":37.706},"type":"BUILDING","buildingOid":99}
    ]"""

    private fun buildRepository(
        store: InMemoryKeyValueStore,
        engine: MockEngine,
        bundled: () -> String? = { null },
    ): MapMarkersRepository = MapMarkersRepository(
        client = createHttpClient(TEST_IDENTITY, engine),
        store = store,
        baseUrl = { TEST_BASE_URL },
        bundled = bundled,
    )

    private fun http500Engine(): MockEngine =
        MockEngine { respond("internal error", HttpStatusCode.InternalServerError) }

    private fun ioFailureEngine(message: String = "Network unreachable"): MockEngine =
        MockEngine { throw IOException(message) }

    @Test
    fun `bundled markers with buildingOid load with fromCache true on HTTP 500`() = runTest {
        val store = InMemoryKeyValueStore()
        val repository = buildRepository(
            store = store,
            engine = http500Engine(),
            bundled = { bundledJson },
        )

        val loaded = repository.load()

        assertTrue(loaded.fromCache)
        assertEquals(3, loaded.markers.size)
        assertEquals(BUILDING_A_OID, loaded.markers[0].buildingOid)
        assertEquals(BUILDING_M_OID, loaded.markers[1].buildingOid)
        assertNull(loaded.markers[2].buildingOid)
        assertNull(repository.cached())
    }

    @Test
    fun `bundled markers with buildingOid load with fromCache true on IOException`() = runTest {
        val store = InMemoryKeyValueStore()
        val repository = buildRepository(
            store = store,
            engine = ioFailureEngine(),
            bundled = { bundledJson },
        )

        val loaded = repository.load()

        assertTrue(loaded.fromCache)
        assertEquals(listOf("b-25", "b-12", "f-1"), loaded.markers.map { it.uid })
        assertEquals(listOf(BUILDING_A_OID, BUILDING_M_OID, null), loaded.markers.map { it.buildingOid })
        assertNull(repository.cached())
    }

    @Test
    fun `cached markers win over bundled copy on HTTP 500`() = runTest {
        val store = InMemoryKeyValueStore()
        var online = true
        val engine = MockEngine {
            if (online) {
                respond(remoteJson, HttpStatusCode.OK, plainHeaders)
            } else {
                respond("server error", HttpStatusCode.InternalServerError)
            }
        }
        val repository = buildRepository(store = store, engine = engine, bundled = { bundledJson })

        val fresh = repository.load()
        assertEquals(false, fresh.fromCache)

        online = false
        val fallback = repository.load()

        assertTrue(fallback.fromCache)
        assertEquals(listOf("cached-99"), fallback.markers.map { it.uid })
        assertEquals(listOf(BUILDING_G_OID), fallback.markers.map { it.buildingOid })
    }

    @Test
    fun `cached markers win over bundled copy on IOException`() = runTest {
        val store = InMemoryKeyValueStore()
        var online = true
        val engine = MockEngine {
            if (online) {
                respond(remoteJson, HttpStatusCode.OK, plainHeaders)
            } else {
                throw IOException("Connection reset")
            }
        }
        val repository = buildRepository(store = store, engine = engine, bundled = { bundledJson })

        repository.load()
        online = false
        val fallback = repository.load()

        assertTrue(fallback.fromCache)
        assertEquals(listOf("cached-99"), fallback.markers.map { it.uid })
        assertEquals(listOf(BUILDING_G_OID), fallback.markers.map { it.buildingOid })
    }

    @Test
    fun `HTTP 500 propagates when both cache and bundled are absent`() = runTest {
        val store = InMemoryKeyValueStore()
        val repository = buildRepository(store = store, engine = http500Engine(), bundled = { null })

        assertFailsWith<ServerResponseException> { repository.load() }
        assertNull(repository.cached())
    }

    @Test
    fun `IOException propagates when both cache and bundled are absent`() = runTest {
        val store = InMemoryKeyValueStore()
        val repository = buildRepository(store = store, engine = ioFailureEngine(), bundled = { null })

        assertFailsWith<IOException> { repository.load() }
        assertNull(repository.cached())
    }

    @Test
    fun `corrupt bundled JSON falls through without crash when no cache exists`() = runTest {
        val store = InMemoryKeyValueStore()
        val repository = buildRepository(
            store = store,
            engine = http500Engine(),
            bundled = { "{invalid-json" },
        )

        assertFailsWith<ServerResponseException> { repository.load() }
        assertNull(repository.cached())
    }

    @Test
    fun `throwing bundled provider falls through cleanly to original network error`() = runTest {
        val store = InMemoryKeyValueStore()
        val repository = buildRepository(
            store = store,
            engine = ioFailureEngine("offline"),
            bundled = { error("bundled asset unreadable") },
        )

        assertFailsWith<IOException> { repository.load() }
        assertNull(repository.cached())
    }

    @Test
    fun `corrupt cached JSON falls through to bundled markers on network failure`() = runTest {
        val store = InMemoryKeyValueStore()
        store.putString(KEY_MARKERS, "{corrupt-cache")
        val repository = buildRepository(
            store = store,
            engine = http500Engine(),
            bundled = { bundledJson },
        )

        val loaded = repository.load()

        assertTrue(loaded.fromCache)
        assertEquals(3, loaded.markers.size)
        assertEquals(BUILDING_A_OID, loaded.markers[0].buildingOid)
    }

    private companion object {
        const val TEST_BASE_URL = "https://example.org/map/"
        const val KEY_MARKERS = "mpeix_map_markers"
        const val BUILDING_A_OID = 25L
        const val BUILDING_M_OID = 12L
        const val BUILDING_G_OID = 99L
        val TEST_IDENTITY = ClientIdentity("test/1.0", "iOS", "ru", "0.5.2")
    }
}

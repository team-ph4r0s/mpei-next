package kekmech.ru.feature_map_shared

import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kekmech.ru.lib_http.ClientIdentity
import kekmech.ru.lib_http.createHttpClient
import kekmech.ru.lib_settings.InMemoryKeyValueStore
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class MapMarkerOidTest {

    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
    }

    @Test
    fun `decodes marker json with buildingOid`() {
        val raw = """
            {
                "uid": "b-25",
                "name": "Main Building",
                "address": "Krasnokazarmennaya 14",
                "location": {"lat": 55.755, "lng": 37.708},
                "type": "BUILDING",
                "icon": "building",
                "tag": "MPEI",
                "buildingOid": 25
            }
        """.trimIndent()

        val marker = json.decodeFromString(MapMarker.serializer(), raw)

        assertEquals("b-25", marker.uid)
        assertEquals("Main Building", marker.name)
        assertEquals("Krasnokazarmennaya 14", marker.address)
        assertEquals(Location(lat = 55.755, lng = 37.708), marker.location)
        assertEquals(MarkerType.BUILDING, marker.type)
        assertEquals("building", marker.icon)
        assertEquals("MPEI", marker.tag)
        assertEquals(25L, marker.buildingOid)
    }

    @Test
    fun `decodes legacy marker json without buildingOid defaulting to null`() {
        val raw = """
            {
                "uid": "legacy-1",
                "name": "Canteen",
                "location": {"lat": 55.757, "lng": 37.71},
                "type": "FOOD"
            }
        """.trimIndent()

        val marker = json.decodeFromString(MapMarker.serializer(), raw)

        assertEquals("legacy-1", marker.uid)
        assertEquals("Canteen", marker.name)
        assertEquals("", marker.address)
        assertEquals(MarkerType.FOOD, marker.type)
        assertNull(marker.icon)
        assertNull(marker.tag)
        assertNull(marker.buildingOid)
    }

    @Test
    fun `ignores unknown json keys when decoding marker`() {
        val raw = """
            {
                "uid": "b-42",
                "name": "Building E",
                "location": {"lat": 55.755, "lng": 37.709},
                "type": "BUILDING",
                "buildingOid": 42,
                "futureField": "ignored",
                "nestedMeta": {"version": 2}
            }
        """.trimIndent()

        val marker = json.decodeFromString(MapMarker.serializer(), raw)

        assertEquals("b-42", marker.uid)
        assertEquals(42L, marker.buildingOid)
        assertEquals(MarkerType.BUILDING, marker.type)
    }

    @Test
    fun `lookingAt clamps zoom within valid bounds`() {
        val target = Location(lat = 55.756, lng = 37.710)
        val camera = MapCamera(center = CampusCenter, zoom = DEFAULT_ZOOM)

        val belowMin = camera.lookingAt(target, zoom = MIN_ZOOM - 5.0)
        val aboveMax = camera.lookingAt(target, zoom = MAX_ZOOM + 5.0)
        val withinRange = camera.lookingAt(target, zoom = 16.25)
        val keepZoom = camera.lookingAt(target)

        assertEquals(MapCamera(center = target, zoom = MIN_ZOOM), belowMin)
        assertEquals(MapCamera(center = target, zoom = MAX_ZOOM), aboveMax)
        assertEquals(MapCamera(center = target, zoom = 16.25), withinRange)
        assertEquals(MapCamera(center = target, zoom = DEFAULT_ZOOM), keepZoom)
    }

    @Test
    fun `enrichBuildingOids fills missing buildingOid from fallback map`() {
        val remote = listOf(
            buildingMarker(uid = BUILDING_A_UID, name = "Корпус А", buildingOid = null),
            buildingMarker(uid = BUILDING_M_UID, name = "Корпус М", buildingOid = null),
        )
        val fallback = mapOf(
            BUILDING_A_UID to BUILDING_A_OID,
            BUILDING_M_UID to BUILDING_M_OID,
        )

        val enriched = enrichBuildingOids(remote, fallback)

        assertEquals(listOf(BUILDING_A_OID, BUILDING_M_OID), enriched.map { it.buildingOid })
        assertNull(remote[0].buildingOid)
        assertNull(remote[1].buildingOid)
    }

    @Test
    fun `enrichBuildingOids preserves existing non-null remote buildingOid`() {
        val remoteOverrideOid = 999L
        val remote = listOf(
            buildingMarker(uid = BUILDING_A_UID, name = "Корпус А", buildingOid = remoteOverrideOid),
            buildingMarker(uid = BUILDING_M_UID, name = "Корпус М", buildingOid = null),
        )
        val fallback = mapOf(
            BUILDING_A_UID to BUILDING_A_OID,
            BUILDING_M_UID to BUILDING_M_OID,
        )

        val enriched = enrichBuildingOids(remote, fallback)

        assertEquals(remoteOverrideOid, enriched[0].buildingOid)
        assertEquals(BUILDING_M_OID, enriched[1].buildingOid)
    }

    @Test
    fun `enrichBuildingOids leaves unknown markers as null`() {
        val remote = listOf(
            buildingMarker(uid = UNKNOWN_UID, name = "Корпус Р", buildingOid = null),
            buildingMarker(uid = BUILDING_A_UID, name = "Корпус А", buildingOid = null),
        )
        val fallback = mapOf(BUILDING_A_UID to BUILDING_A_OID)

        val enriched = enrichBuildingOids(remote, fallback)

        assertNull(enriched[0].buildingOid)
        assertEquals(BUILDING_A_OID, enriched[1].buildingOid)
    }

    @Test
    fun `load enriches remote markers missing buildingOid from bundled copy`() = runTest {
        val remoteOverrideOid = 777L
        val remoteJson = """[
            {"uid":"$BUILDING_A_UID","name":"Корпус А","location":{"lat":55.755898,"lng":37.707607},"type":"BUILDING"},
            {"uid":"$BUILDING_M_UID","name":"Корпус М","location":{"lat":55.756165,"lng":37.704384},"type":"BUILDING","buildingOid":$remoteOverrideOid},
            {"uid":"$UNKNOWN_UID","name":"Корпус Р","location":{"lat":55.753757,"lng":37.70681},"type":"BUILDING"}
        ]"""
        val store = InMemoryKeyValueStore()
        val repository = buildRepository(
            store = store,
            engine = MockEngine { respond(remoteJson, HttpStatusCode.OK, PLAIN_HEADERS) },
            bundled = { ACADEMIC_BUILDINGS_SNAPSHOT_JSON },
        )

        val loaded = repository.load()

        assertFalse(loaded.fromCache)
        assertEquals(BUILDING_A_OID, loaded.markers[0].buildingOid)
        assertEquals(remoteOverrideOid, loaded.markers[1].buildingOid)
        assertNull(loaded.markers[2].buildingOid)
        assertEquals(listOf(BUILDING_A_OID, remoteOverrideOid, null), repository.cached()?.map { it.buildingOid })
    }

    @Test
    fun `load enriches legacy cached markers missing buildingOid when offline`() = runTest {
        val store = InMemoryKeyValueStore()
        val legacyCachedJson = """[
            {"uid":"$BUILDING_A_UID","name":"Корпус А","location":{"lat":55.755898,"lng":37.707607},"type":"BUILDING"},
            {"uid":"$UNKNOWN_UID","name":"Корпус Р","location":{"lat":55.753757,"lng":37.70681},"type":"BUILDING"}
        ]"""
        store.putString(KEY_MARKERS, legacyCachedJson)
        val repository = buildRepository(
            store = store,
            engine = MockEngine { respond("offline", HttpStatusCode.ServiceUnavailable) },
            bundled = { ACADEMIC_BUILDINGS_SNAPSHOT_JSON },
        )

        val loaded = repository.load()

        assertTrue(loaded.fromCache)
        assertEquals(BUILDING_A_OID, loaded.markers[0].buildingOid)
        assertNull(loaded.markers[1].buildingOid)
    }

    @Test
    fun `academic building snapshot parses cleanly with verified OIDs`() {
        val markers = json.decodeFromString(ListSerializer(MapMarker.serializer()), ACADEMIC_BUILDINGS_SNAPSHOT_JSON)
        val oidByUid = markers.associate { it.uid to it.buildingOid }

        assertEquals(19, markers.size)
        assertTrue(markers.all { it.type == MarkerType.BUILDING })
        VERIFIED_BUILDING_OIDS.forEach { (uid, expectedOid) ->
            assertEquals(expectedOid, oidByUid[uid], "Unexpected buildingOid for uid=$uid")
        }
        UNMAPPED_BUILDING_UIDS.forEach { uid ->
            assertNull(oidByUid[uid], "Expected null buildingOid for unmapped uid=$uid")
        }
    }

    private fun buildingMarker(uid: String, name: String, buildingOid: Long?): MapMarker =
        MapMarker(
            uid = uid,
            name = name,
            location = DEFAULT_LOCATION,
            type = MarkerType.BUILDING,
            buildingOid = buildingOid,
        )

    private fun buildRepository(
        store: InMemoryKeyValueStore,
        engine: MockEngine,
        bundled: () -> String?,
    ): MapMarkersRepository = MapMarkersRepository(
        client = createHttpClient(TEST_IDENTITY, engine),
        store = store,
        baseUrl = { TEST_BASE_URL },
        bundled = bundled,
    )

    private companion object {
        const val KEY_MARKERS = "mpeix_map_markers"
        const val TEST_BASE_URL = "https://example.org/map/"
        const val BUILDING_A_UID = "fecd30f7-be48-46c9-b777-cd8de998f1cd"
        const val BUILDING_M_UID = "3015d6f3-7cb5-47a3-8755-386ccb17a415"
        const val UNKNOWN_UID = "bb4ee1c6-c501-4f8d-b94a-c00586a6087a"
        const val BUILDING_A_OID = 25L
        const val BUILDING_M_OID = 34L
        val DEFAULT_LOCATION = Location(lat = 55.755, lng = 37.708)
        val PLAIN_HEADERS = headersOf(HttpHeaders.ContentType, "text/plain; charset=utf-8")
        val TEST_IDENTITY = ClientIdentity("test/1.0", "iOS", "ru", "0.5.2")

        // Verified directly from modules/feature/map/impl/src/main/assets/markers.json
        val VERIFIED_BUILDING_OIDS = mapOf(
            "fecd30f7-be48-46c9-b777-cd8de998f1cd" to 25L,
            "a4ee5d45-9b31-4cc4-bd40-6bf43d277806" to 26L,
            "d0a51687-c36e-48d1-acda-572864e88ed0" to 27L,
            "d1c3819b-fedf-4fb1-addd-7a92385859f1" to 28L,
            "61506e37-7dcd-4637-9a99-a8f3bf521687" to 29L,
            "60f4a0f1-d04e-48b4-bca4-9e05667951aa" to 30L,
            "9d1176ca-9c79-453b-8894-f777834d80c2" to 32L,
            "45d71165-c2c8-471c-8f09-a3efefb0e7a6" to 31L,
            "29cf1ed6-0ce7-4d79-ab15-a23f2f5da1ea" to 32L,
            "e5e6a456-bf68-40bf-8e62-8d31a48e491a" to 32L,
            "e200cdc5-fce7-4fe1-9cdc-8b299f96a7e2" to 33L,
            "3015d6f3-7cb5-47a3-8755-386ccb17a415" to 34L,
            "e0f8eb9f-779e-473a-b01f-5d2e3007ed4f" to 35L,
            "cbb5df45-8c6d-4f97-aa64-3e382bb06b26" to 36L,
            "7d50c2d5-cc6a-4f26-8571-cece500bdb3f" to 39L,
            "6bfdcf78-4b47-4b65-b261-bffddbd1df46" to 38L,
        )

        val UNMAPPED_BUILDING_UIDS = listOf(
            "bb4ee1c6-c501-4f8d-b94a-c00586a6087a", // Корпус Р
            "b78ded15-6b7f-4f95-895c-e3e911d752bf", // Корпус Ф
            "87bfb19b-f705-4848-9af7-514453db66f6", // Корпус Э
        )

        const val ACADEMIC_BUILDINGS_SNAPSHOT_JSON = """[
            {"uid":"fecd30f7-be48-46c9-b777-cd8de998f1cd","name":"Корпус А","icon":"А","location":{"lat":55.755898,"lng":37.707607},"type":"BUILDING","buildingOid":25},
            {"uid":"a4ee5d45-9b31-4cc4-bd40-6bf43d277806","name":"Корпус Б","icon":"Б","location":{"lat":55.755272,"lng":37.707478},"type":"BUILDING","buildingOid":26},
            {"uid":"d0a51687-c36e-48d1-acda-572864e88ed0","name":"Корпус В","icon":"В","location":{"lat":55.75526,"lng":37.708523},"type":"BUILDING","buildingOid":27},
            {"uid":"d1c3819b-fedf-4fb1-addd-7a92385859f1","name":"Корпус Г","icon":"Г","location":{"lat":55.754757,"lng":37.709007},"type":"BUILDING","buildingOid":28},
            {"uid":"61506e37-7dcd-4637-9a99-a8f3bf521687","name":"Корпус Д","icon":"Д","location":{"lat":55.755035,"lng":37.70995},"type":"BUILDING","buildingOid":29},
            {"uid":"60f4a0f1-d04e-48b4-bca4-9e05667951aa","name":"Корпус Е","icon":"Е","location":{"lat":55.756657,"lng":37.703217},"type":"BUILDING","buildingOid":30},
            {"uid":"9d1176ca-9c79-453b-8894-f777834d80c2","name":"Корпус Ж","icon":"Ж","location":{"lat":55.754436,"lng":37.707382},"type":"BUILDING","buildingOid":32},
            {"uid":"45d71165-c2c8-471c-8f09-a3efefb0e7a6","name":"Корпус З","icon":"З","location":{"lat":55.75436,"lng":37.706696},"type":"BUILDING","buildingOid":31},
            {"uid":"29cf1ed6-0ce7-4d79-ab15-a23f2f5da1ea","name":"Корпус И","icon":"И","location":{"lat":55.75386,"lng":37.708202},"type":"BUILDING","buildingOid":32},
            {"uid":"e5e6a456-bf68-40bf-8e62-8d31a48e491a","name":"Корпус К","icon":"К","location":{"lat":55.753716,"lng":37.70947},"type":"BUILDING","buildingOid":32},
            {"uid":"e200cdc5-fce7-4fe1-9cdc-8b299f96a7e2","name":"Корпус Л","icon":"Л","location":{"lat":55.75338,"lng":37.70971},"type":"BUILDING","buildingOid":33},
            {"uid":"3015d6f3-7cb5-47a3-8755-386ccb17a415","name":"Корпус М","icon":"М","location":{"lat":55.756165,"lng":37.704384},"type":"BUILDING","buildingOid":34},
            {"uid":"e0f8eb9f-779e-473a-b01f-5d2e3007ed4f","name":"Корпус Н","icon":"Н","location":{"lat":55.757244,"lng":37.703747},"type":"BUILDING","buildingOid":35},
            {"uid":"bb4ee1c6-c501-4f8d-b94a-c00586a6087a","name":"Корпус Р","icon":"Р","location":{"lat":55.753757,"lng":37.70681},"type":"BUILDING"},
            {"uid":"cbb5df45-8c6d-4f97-aa64-3e382bb06b26","name":"Корпус С","icon":"С","location":{"lat":55.757496,"lng":37.70253},"type":"BUILDING","buildingOid":36},
            {"uid":"7d50c2d5-cc6a-4f26-8571-cece500bdb3f","name":"Корпус Т","icon":"Т","location":{"lat":55.756386,"lng":37.70901},"type":"BUILDING","buildingOid":39},
            {"uid":"b78ded15-6b7f-4f95-895c-e3e911d752bf","name":"Корпус Ф","icon":"Ф","location":{"lat":55.757786,"lng":37.7056},"type":"BUILDING"},
            {"uid":"6bfdcf78-4b47-4b65-b261-bffddbd1df46","name":"Корпус Х","icon":"Х","location":{"lat":55.755997,"lng":37.708282},"type":"BUILDING","buildingOid":38},
            {"uid":"87bfb19b-f705-4848-9af7-514453db66f6","name":"Корпус Э","icon":"Э","location":{"lat":55.756287,"lng":37.703957},"type":"BUILDING"}
        ]"""
    }
}

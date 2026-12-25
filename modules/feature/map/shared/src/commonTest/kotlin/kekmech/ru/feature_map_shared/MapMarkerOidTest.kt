package kekmech.ru.feature_map_shared

import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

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
}

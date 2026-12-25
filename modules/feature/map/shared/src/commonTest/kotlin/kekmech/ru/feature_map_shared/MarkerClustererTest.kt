package kekmech.ru.feature_map_shared

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal class MarkerClustererTest {

    private val campus = Location(lat = 55.755060, lng = 37.708431)

    private fun marker(uid: String, location: Location): MapMarker =
        MapMarker(uid = uid, name = "Marker $uid", location = location)

    private fun assertNear(expected: Double, actual: Double, delta: Double = 1e-6) =
        assertTrue(abs(expected - actual) <= delta, "expected $expected but was $actual")

    private fun locationInCell(cellX: Long, cellY: Long, offsetX: Double, offsetY: Double, zoom: Double, cellSize: Double = 64.0): Location =
        WebMercator.unproject(
            WorldPoint(
                x = cellX * cellSize + offsetX,
                y = cellY * cellSize + offsetY,
            ),
            zoom = zoom,
        )

    @Test
    fun `empty list returns empty list`() {
        assertEquals(emptyList(), clusterMarkers(emptyList(), zoom = 10.0))
        assertEquals(emptyList(), clusterMarkers(emptyList(), zoom = 18.0))
    }

    @Test
    fun `single marker at low zoom stays single`() {
        val m = marker("a", campus)

        val result = clusterMarkers(listOf(m), zoom = 10.0)

        assertEquals(listOf(MapItem.Single(m)), result)
    }

    @Test
    fun `zoom at or above threshold keeps all markers as singles`() {
        val zoom = DEFAULT_CLUSTER_THRESHOLD_ZOOM
        val m1 = marker("a", campus)
        val m2 = marker("b", campus)

        val atThreshold = clusterMarkers(listOf(m1, m2), zoom = zoom)
        val aboveThreshold = clusterMarkers(listOf(m1, m2), zoom = zoom + 1.5)

        assertEquals(listOf(MapItem.Single(m1), MapItem.Single(m2)), atThreshold)
        assertEquals(listOf(MapItem.Single(m1), MapItem.Single(m2)), aboveThreshold)
    }

    @Test
    fun `low zoom merges nearby markers into cluster at centroid`() {
        val zoom = 12.0
        val m1 = marker("b", locationInCell(cellX = 9900, cellY = 5100, offsetX = 16.0, offsetY = 16.0, zoom = zoom))
        val m2 = marker("a", locationInCell(cellX = 9900, cellY = 5100, offsetX = 48.0, offsetY = 48.0, zoom = zoom))
        val m3 = marker("c", locationInCell(cellX = 9900, cellY = 5100, offsetX = 32.0, offsetY = 24.0, zoom = zoom))

        val result = clusterMarkers(listOf(m1, m2, m3), zoom = zoom)

        assertEquals(1, result.size)
        val cluster = assertIs<MapItem.Cluster>(result.single())
        assertEquals(listOf("a", "b", "c"), cluster.markers.map { it.uid })
        val expectedLat = (m1.location.lat + m2.location.lat + m3.location.lat) / 3.0
        val expectedLng = (m1.location.lng + m2.location.lng + m3.location.lng) / 3.0
        assertNear(expectedLat, cluster.location.lat)
        assertNear(expectedLng, cluster.location.lng)
    }

    @Test
    fun `distant markers remain separate singles`() {
        val zoom = 12.0
        val m1 = marker("moscow", Location(lat = 55.755060, lng = 37.708431))
        val m2 = marker("spb", Location(lat = 59.934280, lng = 30.335099))
        val m3 = marker("kazan", Location(lat = 55.796127, lng = 49.106414))

        val result = clusterMarkers(listOf(m1, m2, m3), zoom = zoom)

        assertEquals(3, result.size)
        assertTrue(result.all { it is MapItem.Single })
        assertEquals(setOf("moscow", "spb", "kazan"), result.map { (it as MapItem.Single).marker.uid }.toSet())
    }

    @Test
    fun `single marker bucket stays single while neighbor bucket clusters`() {
        val zoom = 12.0
        val clusterA = marker("1", locationInCell(cellX = 9900, cellY = 5100, offsetX = 20.0, offsetY = 20.0, zoom = zoom))
        val clusterB = marker("2", locationInCell(cellX = 9900, cellY = 5100, offsetX = 40.0, offsetY = 40.0, zoom = zoom))
        val lonely = marker("3", locationInCell(cellX = 9902, cellY = 5100, offsetX = 32.0, offsetY = 32.0, zoom = zoom))

        val result = clusterMarkers(listOf(lonely, clusterB, clusterA), zoom = zoom)

        assertEquals(2, result.size)
        val cluster = assertIs<MapItem.Cluster>(result[0])
        assertEquals(listOf(clusterA, clusterB), cluster.markers)
        val single = assertIs<MapItem.Single>(result[1])
        assertEquals(lonely, single.marker)
    }

    @Test
    fun `output and cluster order are deterministic across input permutations`() {
        val zoom = 12.0
        val a = marker("a", locationInCell(cellX = 9900, cellY = 5100, offsetX = 12.0, offsetY = 12.0, zoom = zoom))
        val b = marker("b", locationInCell(cellX = 9900, cellY = 5100, offsetX = 40.0, offsetY = 40.0, zoom = zoom))
        val c = marker("c", locationInCell(cellX = 9901, cellY = 5100, offsetX = 32.0, offsetY = 32.0, zoom = zoom))

        val first = clusterMarkers(listOf(c, b, a), zoom = zoom)
        val second = clusterMarkers(listOf(a, c, b), zoom = zoom)

        assertEquals(first, second)
    }

    @Test
    fun `non positive or non finite cell size throws`() {
        val markers = listOf(marker("a", campus), marker("b", campus))

        assertFailsWith<IllegalArgumentException> {
            clusterMarkers(markers, zoom = 12.0, cellSizePixels = 0.0)
        }
        assertFailsWith<IllegalArgumentException> {
            clusterMarkers(markers, zoom = 12.0, cellSizePixels = -16.0)
        }
        assertFailsWith<IllegalArgumentException> {
            clusterMarkers(markers, zoom = 12.0, cellSizePixels = Double.NaN)
        }
    }
}

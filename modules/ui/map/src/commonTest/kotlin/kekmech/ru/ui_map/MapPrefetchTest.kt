package kekmech.ru.ui_map

import kekmech.ru.feature_map_shared.Location
import kekmech.ru.feature_map_shared.TILE_SIZE
import kekmech.ru.feature_map_shared.TileId
import kekmech.ru.feature_map_shared.WebMercator
import kekmech.ru.feature_map_shared.WorldPoint
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class MapPrefetchTest {

    private val testLayer = TileLayer(
        id = "test-prefetch",
        maxLevel = 19,
        url = { tile -> "https://tiles.invalid/${tile.z}/${tile.x}/${tile.y}.png" },
    )

    @Test
    fun `computePrefetchTileIds returns parent first then one tile border excluding visible`() {
        val zoom = 3.0
        val center = WebMercator.unproject(WorldPoint(3.5 * TILE_SIZE, 3.5 * TILE_SIZE), zoom)

        val result = computePrefetchTileIds(
            center = center,
            zoom = zoom,
            widthPx = 100f,
            heightPx = 100f,
            maxLevel = 3,
        )

        val expectedParent = TileId(2, 1, 1)
        val expectedOverscan = setOf(
            TileId(3, 2, 2),
            TileId(3, 3, 2),
            TileId(3, 4, 2),
            TileId(3, 2, 3),
            TileId(3, 4, 3),
            TileId(3, 2, 4),
            TileId(3, 3, 4),
            TileId(3, 4, 4),
        )
        assertEquals(9, result.size)
        assertEquals(result.size, result.toSet().size)
        assertEquals(expectedParent, result.first())
        assertFalse(TileId(3, 3, 3) in result)
        assertEquals(expectedOverscan, result.drop(1).toSet())
    }

    @Test
    fun `computePrefetchTileIds wraps x across antimeridian without spanning interior columns`() {
        val result = computePrefetchTileIds(
            center = Location(lat = 0.0, lng = 180.0),
            zoom = 3.0,
            widthPx = 256f,
            heightPx = 256f,
            maxLevel = 3,
        )

        val expectedParents = setOf(
            TileId(2, 3, 1),
            TileId(2, 0, 1),
            TileId(2, 3, 2),
            TileId(2, 0, 2),
        )
        val visible = setOf(
            TileId(3, 7, 3),
            TileId(3, 0, 3),
            TileId(3, 7, 4),
            TileId(3, 0, 4),
        )
        val expectedOverscanColumns = setOf(6, 7, 0, 1)

        assertEquals(16, result.size)
        assertEquals(result.size, result.toSet().size)
        assertEquals(expectedParents, result.take(expectedParents.size).toSet())

        val overscan = result.drop(expectedParents.size)
        assertTrue(overscan.none { it in visible })
        assertTrue(overscan.all { it.z == 3 && it.x in expectedOverscanColumns && it.y in 2..5 })
        assertTrue(TileId(3, 6, 3) in overscan)
        assertTrue(TileId(3, 1, 4) in overscan)
    }

    @Test
    fun `computePrefetchTileIds clamps y to valid bounds near north and south poles`() {
        val maxCoord = (1 shl 2) - 1
        val north = computePrefetchTileIds(
            center = Location(lat = 85.05, lng = 0.0),
            zoom = 2.0,
            widthPx = 100f,
            heightPx = 100f,
            maxLevel = 2,
        )
        val south = computePrefetchTileIds(
            center = Location(lat = -85.05, lng = 0.0),
            zoom = 2.0,
            widthPx = 100f,
            heightPx = 100f,
            maxLevel = 2,
        )

        val northLevelTiles = north.filter { it.z == 2 }
        val southLevelTiles = south.filter { it.z == 2 }

        assertTrue(northLevelTiles.isNotEmpty())
        assertTrue(northLevelTiles.all { it.y in 0..maxCoord })
        assertEquals(setOf(TileId(1, 0, 0), TileId(1, 1, 0)), north.filter { it.z == 1 }.toSet())
        assertFalse(TileId(2, 1, 0) in northLevelTiles)
        assertFalse(TileId(2, 2, 0) in northLevelTiles)
        assertEquals(north.size, north.toSet().size)

        assertTrue(southLevelTiles.isNotEmpty())
        assertTrue(southLevelTiles.all { it.y in 0..maxCoord })
        assertEquals(setOf(TileId(1, 0, 1), TileId(1, 1, 1)), south.filter { it.z == 1 }.toSet())
        assertFalse(TileId(2, 1, 3) in southLevelTiles)
        assertFalse(TileId(2, 2, 3) in southLevelTiles)
        assertEquals(south.size, south.toSet().size)
    }

    @Test
    fun `computePrefetchTileIds returns empty for invalid viewport or zoom zero`() {
        val origin = Location(lat = 0.0, lng = 0.0)

        assertEquals(emptyList(), computePrefetchTileIds(origin, 3.0, widthPx = 0f, heightPx = 256f, maxLevel = 3))
        assertEquals(emptyList(), computePrefetchTileIds(origin, 3.0, widthPx = 256f, heightPx = 0f, maxLevel = 3))
        assertEquals(
            emptyList(),
            computePrefetchTileIds(origin, zoom = Double.NaN, widthPx = 256f, heightPx = 256f, maxLevel = 3),
        )
        assertEquals(
            emptyList(),
            computePrefetchTileIds(origin, Double.POSITIVE_INFINITY, widthPx = 256f, heightPx = 256f, maxLevel = 3),
        )
        assertEquals(emptyList(), computePrefetchTileIds(origin, 3.0, widthPx = 256f, heightPx = 256f, maxLevel = -1))
        assertEquals(emptyList(), computePrefetchTileIds(origin, 0.0, widthPx = 256f, heightPx = 256f, maxLevel = 19))
    }

    @Test
    fun `prefetch deduplicates repeated tile IDs and tracks pendingCount`() = runTest {
        val gate = CompletableDeferred<ByteArray>()
        val fetched = ArrayList<String>()
        val loader = TileLoader(
            scope = this,
            fetch = { url ->
                fetched += url
                gate.await()
            },
        )
        val ids = listOf(
            TileId(16, 10, 20),
            TileId(16, 10, 20),
            TileId(16, 11, 20),
            TileId(16, 11, 20),
        )

        loader.prefetch(testLayer, ids)
        assertEquals(2, loader.pendingCount())
        runCurrent()
        assertEquals(2, fetched.size)
        assertEquals(2, fetched.toSet().size)

        loader.prefetch(testLayer, ids)
        runCurrent()
        assertEquals(2, loader.pendingCount())
        assertEquals(2, fetched.size)

        gate.completeExceptionally(IllegalStateException("offline"))
        advanceUntilIdle()
        assertEquals(0, loader.pendingCount())
    }

    @Test
    fun `prefetch suppresses immediate retry after failure`() = runTest {
        var calls = 0
        val loader = TileLoader(
            scope = this,
            fetch = {
                calls++
                throw IllegalStateException("offline")
            },
        )
        val ids = listOf(TileId(16, 1, 2))

        loader.prefetch(testLayer, ids)
        advanceUntilIdle()
        assertEquals(1, calls)
        assertEquals(0, loader.pendingCount())

        loader.prefetch(testLayer, ids)
        advanceUntilIdle()
        assertEquals(1, calls)
    }

    @Test
    fun `prefetch allows up to eight parallel requests by default`() = runTest {
        val gate = CompletableDeferred<ByteArray>()
        var active = 0
        var maxActive = 0
        var totalCalls = 0
        val loader = TileLoader(
            scope = this,
            fetch = {
                active++
                if (active > maxActive) maxActive = active
                totalCalls++
                try {
                    gate.await()
                } finally {
                    active--
                }
            },
        )
        val ids = (0 until 10).map { x -> TileId(16, x, 10) }

        loader.prefetch(testLayer, ids)
        assertEquals(10, loader.pendingCount())
        runCurrent()
        assertEquals(8, active)
        assertEquals(8, maxActive)

        gate.completeExceptionally(IllegalStateException("done"))
        advanceUntilIdle()
        assertEquals(10, totalCalls)
        assertEquals(0, active)
        assertEquals(0, loader.pendingCount())
    }
}

package kekmech.ru.ui_map

import kekmech.ru.feature_map_shared.TileId
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
internal class CampusOfflineDownloaderTest {

    private val testLayer = TileLayer(
        id = "test-osm",
        maxLevel = 19,
        url = { tile -> "https://tiles.invalid/${tile.z}/${tile.x}/${tile.y}.png" },
    )

    private class FakeDiskTileCache : DiskTileCache {
        private val store = LinkedHashMap<String, ByteArray>()

        override fun get(key: String): ByteArray? = store[key]?.copyOf()

        override fun put(key: String, bytes: ByteArray) {
            store[key] = bytes.copyOf()
        }

        override fun contains(key: String): Boolean = store.containsKey(key)

        override fun sizeBytes(): Long = store.values.sumOf { it.size.toLong() }

        override fun clear() {
            store.clear()
        }
    }

    @Test
    fun `estimateTiles returns sane bounded tiles for Lefortovo z15 to z18`() = runTest {
        val cache = FakeDiskTileCache()
        val downloader = CampusOfflineDownloader(
            fetch = { ByteArray(0) },
            diskCache = cache,
            scope = this,
        )

        val tiles = downloader.estimateTiles()

        assertTrue(tiles.isNotEmpty())
        assertTrue(tiles.size in 100..600, "unexpected tile count: ${tiles.size}")
        assertEquals(tiles.size, tiles.toSet().size)
        assertTrue(tiles.all { it.z in DEFAULT_MIN_ZOOM..DEFAULT_MAX_ZOOM })
        // MPEI campus anchor from WebMercatorTest at zoom 17
        assertTrue(TileId(17, 79_265, 40_973) in tiles)
    }

    @Test
    fun `estimateTiles rejects invalid zoom bounds`() = runTest {
        val downloader = CampusOfflineDownloader(
            fetch = { ByteArray(0) },
            diskCache = FakeDiskTileCache(),
            scope = this,
        )

        assertFailsWith<IllegalArgumentException> { downloader.estimateTiles(minZoom = 18, maxZoom = 15) }
        assertFailsWith<IllegalArgumentException> { downloader.estimateTiles(minZoom = -1, maxZoom = 15) }
    }

    @Test
    fun `download skips already cached tiles and counts them toward total`() = runTest {
        val cache = FakeDiskTileCache()
        val fetchedUrls = ArrayList<String>()
        val downloader = CampusOfflineDownloader(
            fetch = { url ->
                fetchedUrls += url
                ByteArray(10) { 1 }
            },
            diskCache = cache,
            scope = this,
        )

        val tiles = downloader.estimateTiles(minZoom = 15, maxZoom = 15)
        assertTrue(tiles.size >= 3)
        val cachedTiles = tiles.take(2)
        for (tile in cachedTiles) {
            cache.put(tileCacheKey(testLayer, tile), ByteArray(4) { 9 })
        }

        downloader.download(layer = testLayer, minZoom = 15, maxZoom = 15)
        advanceUntilIdle()

        val cachedUrls = cachedTiles.map(testLayer.url).toSet()
        val expectedMissing = tiles.size - cachedTiles.size
        assertEquals(expectedMissing, fetchedUrls.size)
        assertTrue(fetchedUrls.none { it in cachedUrls })
        assertTrue(tiles.all { cache.contains(tileCacheKey(testLayer, it)) })

        val state = assertIs<OfflineDownloadState.Completed>(downloader.state.value)
        assertEquals(tiles.size, state.total)
        assertEquals(expectedMissing * 10L, state.bytes)
    }

    @Test
    fun `download fetches missing tiles limits concurrency to two and emits Completed`() = runTest {
        val cache = FakeDiskTileCache()
        var active = 0
        var maxActive = 0
        val payload = ByteArray(16) { 7 }

        val downloader = CampusOfflineDownloader(
            fetch = {
                active++
                if (active > maxActive) {
                    maxActive = active
                }
                delay(10L)
                active--
                payload
            },
            diskCache = cache,
            scope = this,
        )

        val tiles = downloader.estimateTiles(minZoom = 15, maxZoom = 15)
        val expectedBytes = tiles.size * payload.size.toLong()

        downloader.download(layer = testLayer, minZoom = 15, maxZoom = 15)
        advanceUntilIdle()

        assertTrue(maxActive <= 2, "expected max concurrency <= 2 but was $maxActive")
        assertEquals(2, maxActive)
        val state = assertIs<OfflineDownloadState.Completed>(downloader.state.value)
        assertEquals(tiles.size, state.total)
        assertEquals(expectedBytes, state.bytes)
        assertEquals(expectedBytes, cache.sizeBytes())
    }

    @Test
    fun `download emits Error when fetching a tile fails`() = runTest {
        val cache = FakeDiskTileCache()
        var calls = 0
        val downloader = CampusOfflineDownloader(
            fetch = {
                calls++
                if (calls == 2) {
                    throw IllegalStateException("network down")
                }
                ByteArray(8)
            },
            diskCache = cache,
            scope = this,
        )

        val tiles = downloader.estimateTiles(minZoom = 15, maxZoom = 15)
        downloader.download(layer = testLayer, minZoom = 15, maxZoom = 15)
        advanceUntilIdle()

        val state = assertIs<OfflineDownloadState.Error>(downloader.state.value)
        assertEquals("network down", state.message)
        assertEquals(tiles.size, state.total)
    }

    @Test
    fun `cancel stops active download and resets state to Idle`() = runTest {
        val cache = FakeDiskTileCache()
        val gate = CompletableDeferred<ByteArray>()
        val downloader = CampusOfflineDownloader(
            fetch = { gate.await() },
            diskCache = cache,
            scope = this,
        )

        downloader.download(layer = testLayer, minZoom = 15, maxZoom = 15)
        runCurrent()
        assertIs<OfflineDownloadState.Downloading>(downloader.state.value)

        downloader.cancel()
        assertEquals(OfflineDownloadState.Idle, downloader.state.value)

        gate.complete(ByteArray(32))
        advanceUntilIdle()

        assertEquals(OfflineDownloadState.Idle, downloader.state.value)
        assertEquals(0L, cache.sizeBytes())
    }

    @Test
    fun `clearCache wipes disk cache and resets state to Idle`() = runTest {
        val cache = FakeDiskTileCache()
        val downloader = CampusOfflineDownloader(
            fetch = { ByteArray(12) { 3 } },
            diskCache = cache,
            scope = this,
        )

        downloader.download(layer = testLayer, minZoom = 15, maxZoom = 15)
        advanceUntilIdle()
        assertIs<OfflineDownloadState.Completed>(downloader.state.value)
        assertTrue(cache.sizeBytes() > 0L)

        downloader.clearCache()

        assertEquals(0L, cache.sizeBytes())
        assertEquals(OfflineDownloadState.Idle, downloader.state.value)
    }
}

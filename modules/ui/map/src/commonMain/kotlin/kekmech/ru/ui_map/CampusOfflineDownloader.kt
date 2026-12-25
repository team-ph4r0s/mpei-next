package kekmech.ru.ui_map

import kekmech.ru.feature_map_shared.Location
import kekmech.ru.feature_map_shared.TILE_SIZE
import kekmech.ru.feature_map_shared.TileId
import kekmech.ru.feature_map_shared.WebMercator
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlin.concurrent.Volatile
import kotlin.math.floor

public const val LEFORTOVO_MIN_LAT: Double = 55.7495
public const val LEFORTOVO_MAX_LAT: Double = 55.7605
public const val LEFORTOVO_MIN_LON: Double = 37.6980
public const val LEFORTOVO_MAX_LON: Double = 37.7175
public const val DEFAULT_MIN_ZOOM: Int = 15
public const val DEFAULT_MAX_ZOOM: Int = 18

private const val MAX_CONCURRENT_REQUESTS: Int = 2
private const val MAX_TILE_ZOOM: Int = 30

public sealed interface OfflineDownloadState {
    public data object Idle : OfflineDownloadState
    public data class Downloading(public val done: Int, public val total: Int, public val bytes: Long) : OfflineDownloadState
    public data class Completed(public val total: Int, public val bytes: Long) : OfflineDownloadState
    public data class Error(public val message: String, public val done: Int, public val total: Int) : OfflineDownloadState
}

/**
 * Downloads raster map tiles covering the Lefortovo MPEI campus into [diskCache] with bounded
 * concurrency ([MAX_CONCURRENT_REQUESTS]) so public tile servers are used politely.
 */
public class CampusOfflineDownloader(
    private val fetch: TileFetcher,
    private val diskCache: DiskTileCache,
    private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow<OfflineDownloadState>(OfflineDownloadState.Idle)
    public val state: StateFlow<OfflineDownloadState> = _state.asStateFlow()

    @Volatile
    private var activeJob: Job? = null

    @Volatile
    private var currentGeneration: Long = 0L

    /** Returns every [TileId] covering the Lefortovo bounding box for each zoom in [minZoom]..[maxZoom]. */
    public fun estimateTiles(
        minZoom: Int = DEFAULT_MIN_ZOOM,
        maxZoom: Int = DEFAULT_MAX_ZOOM,
    ): List<TileId> {
        require(minZoom in 0..MAX_TILE_ZOOM) { "minZoom out of range: $minZoom" }
        require(maxZoom in minZoom..MAX_TILE_ZOOM) { "maxZoom out of range: $maxZoom (minZoom=$minZoom)" }

        val tiles = ArrayList<TileId>()
        for (zoom in minZoom..maxZoom) {
            val zoomDouble = zoom.toDouble()
            val maxIndex = (1 shl zoom) - 1
            // In Web Mercator, y increases southward, so max lat maps to min y.
            val northWest = WebMercator.project(
                location = Location(lat = LEFORTOVO_MAX_LAT, lng = LEFORTOVO_MIN_LON),
                zoom = zoomDouble,
            )
            val southEast = WebMercator.project(
                location = Location(lat = LEFORTOVO_MIN_LAT, lng = LEFORTOVO_MAX_LON),
                zoom = zoomDouble,
            )
            val minX = floor(northWest.x / TILE_SIZE).toInt().coerceIn(0, maxIndex)
            val maxX = floor(southEast.x / TILE_SIZE).toInt().coerceIn(0, maxIndex)
            val minY = floor(northWest.y / TILE_SIZE).toInt().coerceIn(0, maxIndex)
            val maxY = floor(southEast.y / TILE_SIZE).toInt().coerceIn(0, maxIndex)
            for (y in minY..maxY) {
                for (x in minX..maxX) {
                    tiles += TileId(z = zoom, x = x, y = y)
                }
            }
        }
        return tiles
    }

    /**
     * Starts downloading all missing campus tiles for [layer] across [minZoom]..[maxZoom].
     * Any previously active download is cancelled before the new one begins.
     */
    public fun download(
        layer: TileLayer,
        minZoom: Int = DEFAULT_MIN_ZOOM,
        maxZoom: Int = DEFAULT_MAX_ZOOM,
    ) {
        val tiles = estimateTiles(minZoom, maxZoom)
        val generation = ++currentGeneration
        activeJob?.cancel()
        activeJob = null

        val total = tiles.size
        if (total == 0) {
            _state.value = OfflineDownloadState.Completed(total = 0, bytes = 0L)
            return
        }

        _state.value = OfflineDownloadState.Downloading(done = 0, total = total, bytes = 0L)
        activeJob = scope.launch {
            runDownload(
                layer = layer,
                tiles = tiles,
                generation = generation,
            )
        }
    }

    /** Cancels an active download, if any, and resets [state] to [OfflineDownloadState.Idle]. */
    public fun cancel() {
        currentGeneration++
        val job = activeJob
        activeJob = null
        job?.cancel()
        _state.value = OfflineDownloadState.Idle
    }

    /** Cancels any active download, clears [diskCache], and resets [state] to [OfflineDownloadState.Idle]. */
    public fun clearCache() {
        cancel()
        diskCache.clear()
    }

    private suspend fun runDownload(
        layer: TileLayer,
        tiles: List<TileId>,
        generation: Long,
    ) {
        val total = tiles.size
        val semaphore = Semaphore(MAX_CONCURRENT_REQUESTS)
        val progressMutex = Mutex()
        var done = 0
        var downloadedBytes = 0L

        try {
            coroutineScope {
                for (tile in tiles) {
                    ensureActive()
                    val key = tileCacheKey(layer, tile)
                    if (diskCache.contains(key)) {
                        progressMutex.withLock {
                            done++
                            if (currentGeneration == generation) {
                                _state.value = OfflineDownloadState.Downloading(
                                    done = done,
                                    total = total,
                                    bytes = downloadedBytes,
                                )
                            }
                        }
                        continue
                    }
                    launch {
                        val bytes = semaphore.withPermit {
                            ensureActive()
                            fetch(layer.url(tile))
                        }
                        ensureActive()
                        if (currentGeneration != generation) return@launch
                        diskCache.put(key, bytes)
                        progressMutex.withLock {
                            done++
                            downloadedBytes += bytes.size.toLong()
                            if (currentGeneration == generation) {
                                _state.value = OfflineDownloadState.Downloading(
                                    done = done,
                                    total = total,
                                    bytes = downloadedBytes,
                                )
                            }
                        }
                    }
                }
            }
            if (currentGeneration == generation) {
                _state.value = OfflineDownloadState.Completed(
                    total = total,
                    bytes = downloadedBytes,
                )
            }
        } catch (e: CancellationException) {
            if (currentGeneration == generation) {
                _state.value = OfflineDownloadState.Idle
            }
            throw e
        } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
            val currentDone = progressMutex.withLock { done }
            if (currentGeneration == generation) {
                _state.value = OfflineDownloadState.Error(
                    message = e.message ?: e::class.simpleName ?: "Download failed",
                    done = currentDone,
                    total = total,
                )
            }
        } finally {
            if (currentGeneration == generation) {
                activeJob = null
            }
        }
    }
}

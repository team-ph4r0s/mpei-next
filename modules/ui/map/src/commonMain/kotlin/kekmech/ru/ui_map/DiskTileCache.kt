package kekmech.ru.ui_map

/**
 * Persistent byte-level cache for map raster tiles keyed by an ASCII identifier (such as [tileCacheKey]).
 *
 * Implementations must be thread-safe because [TileLoader] invokes reads and writes from background dispatchers.
 */
public interface DiskTileCache {
    public fun get(key: String): ByteArray?
    public fun put(key: String, bytes: ByteArray)
    public fun contains(key: String): Boolean
    public fun sizeBytes(): Long
    public fun clear()
}

/** In-memory no-op implementation used when disk caching is disabled or unavailable. */
public class NoOpDiskTileCache : DiskTileCache {
    override fun get(key: String): ByteArray? = null
    override fun put(key: String, bytes: ByteArray): Unit = Unit
    override fun contains(key: String): Boolean = false
    override fun sizeBytes(): Long = 0L
    override fun clear(): Unit = Unit
}

/** Creates the platform-backed [DiskTileCache] bounded by [maxBytes]. */
public expect fun createDiskTileCache(maxBytes: Long = DEFAULT_DISK_TILE_CACHE_BYTES): DiskTileCache

internal const val TILE_CACHE_DIR_NAME: String = "mpei_tiles"
internal const val TILE_INDEX_FILE_NAME: String = "index.tsv"
private const val TILE_FILE_EXTENSION: String = ".tile"
private const val FNV_OFFSET_BASIS: ULong = 0xcbf29ce484222325uL
private const val FNV_PRIME: ULong = 0x100000001b3uL
private const val BYTE_MASK: Int = 0xFF
private const val HEX_RADIX: Int = 16
private const val HEX_LENGTH_64BIT: Int = 16

/**
 * Maps an arbitrary cache key to a fixed-length lowercase hex filename (`[0-9a-f]{16}.tile`)
 * using 64-bit FNV-1a, eliminating path traversal and control-character hazards.
 */
internal fun tileCacheFileName(key: String): String? {
    if (key.isBlank()) return null
    val bytes = key.encodeToByteArray()
    var hash = FNV_OFFSET_BASIS
    for (byte in bytes) {
        hash = hash xor (byte.toInt() and BYTE_MASK).toULong()
        hash *= FNV_PRIME
    }
    val hex = hash.toString(HEX_RADIX).padStart(HEX_LENGTH_64BIT, '0')
    return "$hex$TILE_FILE_EXTENSION"
}

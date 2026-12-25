package kekmech.ru.ui_map

public const val DEFAULT_DISK_TILE_CACHE_BYTES: Long = 80L * 1024L * 1024L

private const val FIELD_SEPARATOR = '\t'
private const val LINE_SEPARATOR = '\n'
private const val CARRIAGE_RETURN = '\r'

/**
 * Pure-Kotlin LRU byte-size index for cached map tiles.
 *
 * Entries are kept in insertion order with the least-recently-used key at the head and the
 * most-recently-used key at the tail. Callers coordinate thread safety externally.
 */
public class TileCacheIndex(
    public val maxBytes: Long = DEFAULT_DISK_TILE_CACHE_BYTES,
) {
    private val entries = LinkedHashMap<String, Long>()
    private var totalBytes: Long = 0L

    init {
        require(maxBytes >= 0L) { "maxBytes must be non-negative: $maxBytes" }
    }

    /** Marks [key] as most recently used if present. */
    public fun recordHit(key: String) {
        val sizeBytes = entries.remove(key) ?: return
        entries[key] = sizeBytes
    }

    /**
     * Records [key] with [sizeBytes] at the most-recently-used tail and evicts least-recently-used
     * entries until total stored bytes fit within [maxBytes].
     *
     * If [sizeBytes] exceeds [maxBytes], any prior entry for [key] is removed, the new entry is
     * not stored, and `[key]` is returned so callers can discard it cleanly.
     */
    public fun recordPut(key: String, sizeBytes: Long): List<String> {
        require(sizeBytes >= 0L) { "sizeBytes must be non-negative: $sizeBytes" }
        val previousSize = entries.remove(key)
        if (previousSize != null) {
            totalBytes -= previousSize
        }
        if (sizeBytes > maxBytes) {
            return listOf(key)
        }
        val evicted = evictUntilFits(sizeBytes)
        entries[key] = sizeBytes
        totalBytes += sizeBytes
        return evicted
    }

    /** Removes [key] and returns its previously tracked size in bytes, or `null` if absent. */
    public fun remove(key: String): Long? {
        val removed = entries.remove(key) ?: return null
        totalBytes -= removed
        return removed
    }

    /** Returns `true` if [key] is currently tracked in the index. */
    public fun contains(key: String): Boolean = entries.containsKey(key)

    /** Returns the sum of byte sizes of all tracked entries. */
    public fun totalBytes(): Long = totalBytes

    /** Returns the number of tracked entries. */
    public fun entryCount(): Int = entries.size

    /** Returns tracked keys ordered from least-recently-used to most-recently-used. */
    public fun keys(): List<String> = entries.keys.toList()

    /** Removes all tracked entries and resets total tracked bytes to zero. */
    public fun clear() {
        entries.clear()
        totalBytes = 0L
    }

    /** Serializes entries in LRU-to-MRU order as `key\tsizeBytes\n` lines. */
    public fun serialize(): String = buildString {
        for ((key, sizeBytes) in entries) {
            if (!isSerializableKey(key)) continue
            append(key)
            append(FIELD_SEPARATOR)
            append(sizeBytes)
            append(LINE_SEPARATOR)
        }
    }

    /**
     * Replaces current index contents by parsing `key\tsizeBytes\n` lines in LRU-to-MRU order.
     * Blank, malformed, negative-size, and oversized lines are ignored safely.
     */
    public fun loadFrom(raw: String) {
        clear()
        if (raw.isEmpty()) return
        for (line in raw.lineSequence()) {
            val parsed = parseLine(line) ?: continue
            recordPut(parsed.first, parsed.second)
        }
    }

    private fun evictUntilFits(incomingSizeBytes: Long): List<String> {
        val limit = maxBytes - incomingSizeBytes
        if (totalBytes <= limit) return emptyList()
        val evicted = ArrayList<String>()
        val iterator = entries.entries.iterator()
        while (iterator.hasNext() && totalBytes > limit) {
            val oldest = iterator.next()
            iterator.remove()
            totalBytes -= oldest.value
            evicted.add(oldest.key)
        }
        return evicted
    }

    private fun parseLine(line: String): Pair<String, Long>? {
        if (line.isBlank()) return null
        val tabIndex = line.indexOf(FIELD_SEPARATOR)
        if (tabIndex <= 0) return null
        if (line.indexOf(FIELD_SEPARATOR, startIndex = tabIndex + 1) != -1) return null
        val key = line.substring(0, tabIndex)
        if (key.isBlank()) return null
        val sizeBytes = line.substring(tabIndex + 1).toLongOrNull() ?: return null
        if (sizeBytes < 0L) return null
        return key to sizeBytes
    }

    private fun isSerializableKey(key: String): Boolean =
        key.isNotBlank() &&
            FIELD_SEPARATOR !in key &&
            LINE_SEPARATOR !in key &&
            CARRIAGE_RETURN !in key
}

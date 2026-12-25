package kekmech.ru.ui_map

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class TileCacheIndexTest {

    @Test
    fun `default max bytes equals 80 MiB`() {
        assertEquals(80L * 1024L * 1024L, DEFAULT_DISK_TILE_CACHE_BYTES)
        assertEquals(DEFAULT_DISK_TILE_CACHE_BYTES, TileCacheIndex().maxBytes)
    }

    @Test
    fun `negative max bytes is rejected`() {
        assertFailsWith<IllegalArgumentException> {
            TileCacheIndex(maxBytes = -1L)
        }
    }

    @Test
    fun `negative put size is rejected`() {
        val index = TileCacheIndex(maxBytes = 100L)
        assertFailsWith<IllegalArgumentException> {
            index.recordPut("tile-1", -10L)
        }
    }

    @Test
    fun `put and hit maintain LRU order and evict oldest entries`() {
        val index = TileCacheIndex(maxBytes = 100L)

        assertEquals(emptyList(), index.recordPut("a", 40L))
        assertEquals(emptyList(), index.recordPut("b", 40L))
        assertEquals(listOf("a", "b"), index.keys())
        assertEquals(80L, index.totalBytes())
        assertEquals(2, index.entryCount())

        index.recordHit("a")
        assertEquals(listOf("b", "a"), index.keys())

        val evicted = index.recordPut("c", 50L)
        assertEquals(listOf("b"), evicted)
        assertFalse(index.contains("b"))
        assertTrue(index.contains("a"))
        assertTrue(index.contains("c"))
        assertEquals(listOf("a", "c"), index.keys())
        assertEquals(90L, index.totalBytes())
        assertEquals(2, index.entryCount())
    }

    @Test
    fun `hit on missing key is a no op`() {
        val index = TileCacheIndex(maxBytes = 100L)
        index.recordPut("a", 20L)

        index.recordHit("missing")

        assertEquals(listOf("a"), index.keys())
        assertEquals(20L, index.totalBytes())
        assertEquals(1, index.entryCount())
    }

    @Test
    fun `single put can evict multiple LRU entries in order`() {
        val index = TileCacheIndex(maxBytes = 100L)
        index.recordPut("a", 25L)
        index.recordPut("b", 25L)
        index.recordPut("c", 25L)
        index.recordPut("d", 25L)

        val evicted = index.recordPut("e", 60L)

        assertEquals(listOf("a", "b", "c"), evicted)
        assertEquals(listOf("d", "e"), index.keys())
        assertEquals(85L, index.totalBytes())
        assertEquals(2, index.entryCount())
    }

    @Test
    fun `overwrite updates total bytes and moves key to MRU tail`() {
        val index = TileCacheIndex(maxBytes = 100L)
        index.recordPut("a", 40L)
        index.recordPut("b", 40L)
        index.recordPut("c", 20L)

        val evictedGrow = index.recordPut("a", 60L)
        assertEquals(listOf("b"), evictedGrow)
        assertEquals(listOf("c", "a"), index.keys())
        assertEquals(80L, index.totalBytes())

        val evictedShrink = index.recordPut("c", 10L)
        assertEquals(emptyList(), evictedShrink)
        assertEquals(listOf("a", "c"), index.keys())
        assertEquals(70L, index.totalBytes())
        assertEquals(2, index.entryCount())
    }

    @Test
    fun `entry equal to max bytes is kept and evicts previous entries`() {
        val index = TileCacheIndex(maxBytes = 100L)
        index.recordPut("a", 40L)
        index.recordPut("b", 40L)

        val evicted = index.recordPut("full", 100L)

        assertEquals(listOf("a", "b"), evicted)
        assertEquals(listOf("full"), index.keys())
        assertEquals(100L, index.totalBytes())
        assertTrue(index.contains("full"))
    }

    @Test
    fun `oversized single entry is not stored and is returned as evicted`() {
        val index = TileCacheIndex(maxBytes = 100L)
        index.recordPut("a", 30L)
        index.recordPut("b", 40L)

        val evicted = index.recordPut("huge", 101L)

        assertEquals(listOf("huge"), evicted)
        assertFalse(index.contains("huge"))
        assertEquals(listOf("a", "b"), index.keys())
        assertEquals(70L, index.totalBytes())
        assertEquals(2, index.entryCount())
    }

    @Test
    fun `overwriting existing key with oversized entry removes prior entry`() {
        val index = TileCacheIndex(maxBytes = 100L)
        index.recordPut("a", 30L)
        index.recordPut("b", 40L)

        val evicted = index.recordPut("a", 150L)

        assertEquals(listOf("a"), evicted)
        assertFalse(index.contains("a"))
        assertEquals(listOf("b"), index.keys())
        assertEquals(40L, index.totalBytes())
        assertEquals(1, index.entryCount())
    }

    @Test
    fun `remove updates total bytes and returns removed size or null`() {
        val index = TileCacheIndex(maxBytes = 100L)
        index.recordPut("a", 30L)
        index.recordPut("b", 45L)

        assertEquals(30L, index.remove("a"))
        assertNull(index.remove("a"))
        assertNull(index.remove("missing"))
        assertFalse(index.contains("a"))
        assertEquals(listOf("b"), index.keys())
        assertEquals(45L, index.totalBytes())
        assertEquals(1, index.entryCount())
    }

    @Test
    fun `clear empties index and resets counters`() {
        val index = TileCacheIndex(maxBytes = 100L)
        index.recordPut("a", 30L)
        index.recordPut("b", 40L)

        index.clear()

        assertEquals(emptyList(), index.keys())
        assertEquals(0L, index.totalBytes())
        assertEquals(0, index.entryCount())
        assertFalse(index.contains("a"))
        assertEquals("", index.serialize())
    }

    @Test
    fun `serialize and loadFrom roundtrip preserves LRU order and totals`() {
        val source = TileCacheIndex(maxBytes = 200L)
        source.recordPut("osm/16/1/2", 50L)
        source.recordPut("osm/16/3/4", 70L)
        source.recordPut("esri/16/5/6", 30L)
        source.recordHit("osm/16/1/2")

        val raw = source.serialize()
        assertEquals(
            "osm/16/3/4\t70\nesri/16/5/6\t30\nosm/16/1/2\t50\n",
            raw,
        )

        val restored = TileCacheIndex(maxBytes = 200L)
        restored.recordPut("stale", 99L)
        restored.loadFrom(raw)

        assertEquals(source.keys(), restored.keys())
        assertEquals(source.totalBytes(), restored.totalBytes())
        assertEquals(source.entryCount(), restored.entryCount())
        assertFalse(restored.contains("stale"))
    }

    @Test
    fun `loadFrom ignores blank malformed negative and oversized lines`() {
        val index = TileCacheIndex(maxBytes = 100L)
        val raw = buildString {
            appendLine("")
            appendLine("   ")
            appendLine("no-tab-separator")
            appendLine("\t20")
            appendLine("   \t20")
            appendLine("extra\t10\tcolumn")
            appendLine("not-a-number\tabc")
            appendLine("negative\t-15")
            appendLine("overflow\t999999999999999999999999")
            appendLine("too-big\t101")
            append("valid-1\t40\r\n")
            append("valid-2\t50\n")
        }

        index.loadFrom(raw)

        assertEquals(listOf("valid-1", "valid-2"), index.keys())
        assertEquals(90L, index.totalBytes())
        assertEquals(2, index.entryCount())
    }

    @Test
    fun `loadFrom enforces maxBytes eviction when serialized total exceeds capacity`() {
        val index = TileCacheIndex(maxBytes = 100L)
        val raw = "a\t40\nb\t40\nc\t40\n"

        index.loadFrom(raw)

        assertEquals(listOf("b", "c"), index.keys())
        assertEquals(80L, index.totalBytes())
        assertEquals(2, index.entryCount())
    }
}

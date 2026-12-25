package kekmech.ru.feature_bars_shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class QrMatrixEncoderTest {

    @Test
    fun `empty string returns null`() {
        assertNull(QrMatrixEncoder.encode(""))
    }

    @Test
    fun `payload exceeding max bytes returns null`() {
        val tooLong = "a".repeat(QrMatrixEncoder.MAX_BYTES + 1)
        assertNull(QrMatrixEncoder.encode(tooLong))
    }

    @Test
    fun `cyrillic payload exceeding max utf8 bytes returns null`() {
        // Each Cyrillic character encodes to 2 UTF-8 bytes: 136 * 2 = 272 > 271.
        val tooLongCyrillic = "я".repeat(136)
        assertNull(QrMatrixEncoder.encode(tooLongCyrillic))
    }

    @Test
    fun `exact max byte payload encodes as version 10 with size 57`() {
        val maxPayload = "A".repeat(QrMatrixEncoder.MAX_BYTES)
        val matrix = assertNotNull(QrMatrixEncoder.encode(maxPayload))
        assertEquals(10, matrix.version)
        assertEquals(57, matrix.size)
        assertEquals(57 * 57, matrix.modules.size)
    }

    @Test
    fun `version selection matches ISO byte capacities for EC level L`() {
        val cases = listOf(
            1 to 1,
            17 to 1,
            18 to 2,
            32 to 2,
            33 to 3,
            53 to 3,
            54 to 4,
            78 to 4,
            79 to 5,
            106 to 5,
            107 to 6,
            134 to 6,
            135 to 7,
            154 to 7,
            155 to 8,
            192 to 8,
            193 to 9,
            230 to 9,
            231 to 10,
            271 to 10,
        )
        for ((byteCount, expectedVersion) in cases) {
            val matrix = assertNotNull(QrMatrixEncoder.encode("x".repeat(byteCount)))
            val expectedSize = 21 + (expectedVersion - 1) * 4
            assertEquals(expectedVersion, matrix.version, "Unexpected version for $byteCount bytes")
            assertEquals(expectedSize, matrix.size, "Unexpected size for $byteCount bytes")
        }
    }

    @Test
    fun `sizes match formula across short medium cyrillic and long BARS URL inputs`() {
        val inputs = listOf(
            "42",
            "https://bars.mpei.ru/bars_web/",
            "Привет МЭИ Посещаемость ИЭЭ",
            "https://bars.mpei.ru/bars_web/?student=123456&semester=2026&group=A-01-23&token=" +
                "0123456789abcdef".repeat(6),
        )
        for (input in inputs) {
            val matrix = assertNotNull(QrMatrixEncoder.encode(input))
            assertEquals(21 + (matrix.version - 1) * 4, matrix.size)
        }
    }

    @Test
    fun `all three finder patterns and white separators match ISO spec`() {
        val matrix = assertNotNull(QrMatrixEncoder.encode("https://bars.mpei.ru/qr?code=abc123"))
        val size = matrix.size
        val origins = listOf(
            0 to 0,
            size - 7 to 0,
            0 to size - 7,
        )
        for ((ox, oy) in origins) {
            assertFinderPattern(matrix, ox, oy)
        }

        // Top-left separator (col 7 rows 0..7 and row 7 cols 0..7)
        for (i in 0..7) {
            assertFalse(matrix.get(7, i), "Expected white separator at (7, $i)")
            assertFalse(matrix.get(i, 7), "Expected white separator at ($i, 7)")
        }
        // Top-right separator (col size-8 rows 0..7 and row 7 cols size-8..size-1)
        for (i in 0..7) {
            assertFalse(matrix.get(size - 8, i), "Expected white separator at (${size - 8}, $i)")
            assertFalse(matrix.get(size - 8 + i, 7), "Expected white separator at (${size - 8 + i}, 7)")
        }
        // Bottom-left separator (row size-8 cols 0..7 and col 7 rows size-8..size-1)
        for (i in 0..7) {
            assertFalse(matrix.get(i, size - 8), "Expected white separator at ($i, ${size - 8})")
            assertFalse(matrix.get(7, size - 8 + i), "Expected white separator at (7, ${size - 8 + i})")
        }
    }

    @Test
    fun `timing patterns alternate starting dark on row 6 and column 6`() {
        val inputs = listOf("a", "b".repeat(40), "c".repeat(160))
        for (input in inputs) {
            val matrix = assertNotNull(QrMatrixEncoder.encode(input))
            for (i in 6 until matrix.size - 6) {
                val expectedDark = i % 2 == 0
                assertEquals(expectedDark, matrix.get(i, 6), "Row 6 mismatch at x=$i")
                assertEquals(expectedDark, matrix.get(6, i), "Col 6 mismatch at y=$i")
            }
        }
    }

    @Test
    fun `dark module is set at spec coordinate for all versions 1 to 10`() {
        val lengths = listOf(1, 20, 40, 60, 90, 120, 140, 170, 210, 250)
        for (length in lengths) {
            val matrix = assertNotNull(QrMatrixEncoder.encode("m".repeat(length)))
            val darkY = 4 * matrix.version + 9
            assertTrue(matrix.get(8, darkY), "Dark module missing for version ${matrix.version}")
        }
    }

    @Test
    fun `alignment patterns match exact 5x5 structure for version 2 and version 7`() {
        val v2 = assertNotNull(QrMatrixEncoder.encode("x".repeat(25)))
        assertEquals(2, v2.version)
        assertAlignmentPattern(v2, 18, 18)

        val v7 = assertNotNull(QrMatrixEncoder.encode("x".repeat(140)))
        assertEquals(7, v7.version)
        val v7Centers = listOf(
            22 to 6,
            6 to 22,
            22 to 22,
            38 to 22,
            22 to 38,
            38 to 38,
        )
        for ((cx, cy) in v7Centers) {
            assertAlignmentPattern(v7, cx, cy)
        }
    }

    @Test
    fun `format info bits match EC level L mask 0 word 0x77C4 on both copies`() {
        val expectedWord = 0x77C4
        val inputs = listOf("ok", "x".repeat(150))
        for (input in inputs) {
            val matrix = assertNotNull(QrMatrixEncoder.encode(input))
            val size = matrix.size

            val topLeftWord = readTopLeftFormatWord(matrix)
            assertEquals(expectedWord, topLeftWord, "Top-left format mismatch for v${matrix.version}")

            val splitWord = readSplitFormatWord(matrix, size)
            assertEquals(expectedWord, splitWord, "Split format mismatch for v${matrix.version}")
        }
    }

    @Test
    fun `version info blocks match BCH 18-6 values for version 7 and version 10`() {
        val v7 = assertNotNull(QrMatrixEncoder.encode("v".repeat(140)))
        assertEquals(7, v7.version)
        assertVersionInfo(v7, 0x07C94)

        val v10 = assertNotNull(QrMatrixEncoder.encode("v".repeat(260)))
        assertEquals(10, v10.version)
        assertVersionInfo(v10, 0x0A4D3)
    }

    @Test
    fun `encoding is deterministic and distinct inputs produce distinct matrices`() {
        val first = assertNotNull(QrMatrixEncoder.encode("MPEI-BARS-TOKEN-001"))
        val second = assertNotNull(QrMatrixEncoder.encode("MPEI-BARS-TOKEN-001"))
        val different = assertNotNull(QrMatrixEncoder.encode("MPEI-BARS-TOKEN-002"))

        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
        assertNotEquals(first, different)
    }

    @Test
    fun `dark module ratio stays within balanced scannable bounds`() {
        val inputs = listOf(
            "1",
            "https://bars.mpei.ru/bars_web/",
            "Студент МЭИ посещаемость пары",
            "B".repeat(QrMatrixEncoder.MAX_BYTES),
        )
        for (input in inputs) {
            val matrix = assertNotNull(QrMatrixEncoder.encode(input))
            val darkCount = matrix.modules.count { it }
            val ratio = darkCount.toDouble() / matrix.modules.size
            assertTrue(ratio in 0.30..0.70, "Unexpected dark ratio $ratio for length ${input.length}")
        }
    }

    @Test
    fun `out of bounds module access throws IllegalArgumentException`() {
        val matrix = assertNotNull(QrMatrixEncoder.encode("test"))
        assertFailsWith<IllegalArgumentException> { matrix.get(-1, 0) }
        assertFailsWith<IllegalArgumentException> { matrix.get(0, -1) }
        assertFailsWith<IllegalArgumentException> { matrix.get(matrix.size, 0) }
        assertFailsWith<IllegalArgumentException> { matrix.get(0, matrix.size) }
    }

    private fun assertFinderPattern(matrix: QrMatrix, originX: Int, originY: Int) {
        val pattern = arrayOf(
            "1111111",
            "1000001",
            "1011101",
            "1011101",
            "1011101",
            "1000001",
            "1111111",
        )
        for (dy in 0 until 7) {
            for (dx in 0 until 7) {
                val expected = pattern[dy][dx] == '1'
                assertEquals(
                    expected,
                    matrix.get(originX + dx, originY + dy),
                    "Finder mismatch at (${originX + dx}, ${originY + dy})",
                )
            }
        }
    }

    private fun assertAlignmentPattern(matrix: QrMatrix, centerX: Int, centerY: Int) {
        val pattern = arrayOf(
            "11111",
            "10001",
            "10101",
            "10001",
            "11111",
        )
        for (dy in -2..2) {
            for (dx in -2..2) {
                val expected = pattern[dy + 2][dx + 2] == '1'
                assertEquals(
                    expected,
                    matrix.get(centerX + dx, centerY + dy),
                    "Alignment mismatch at (${centerX + dx}, ${centerY + dy})",
                )
            }
        }
    }

    private fun readTopLeftFormatWord(matrix: QrMatrix): Int {
        var word = 0
        for (i in 0..5) {
            if (matrix.get(8, i)) word = word or (1 shl i)
        }
        if (matrix.get(8, 7)) word = word or (1 shl 6)
        if (matrix.get(8, 8)) word = word or (1 shl 7)
        if (matrix.get(7, 8)) word = word or (1 shl 8)
        for (i in 9 until 15) {
            if (matrix.get(14 - i, 8)) word = word or (1 shl i)
        }
        return word
    }

    private fun readSplitFormatWord(matrix: QrMatrix, size: Int): Int {
        var word = 0
        for (i in 0..7) {
            if (matrix.get(size - 1 - i, 8)) word = word or (1 shl i)
        }
        for (i in 8 until 15) {
            if (matrix.get(8, size - 15 + i)) word = word or (1 shl i)
        }
        return word
    }

    private fun assertVersionInfo(matrix: QrMatrix, expectedBits: Int) {
        val size = matrix.size
        var bottomLeft = 0
        var topRight = 0
        for (i in 0 until 18) {
            val a = size - 11 + i % 3
            val b = i / 3
            if (matrix.get(b, a)) bottomLeft = bottomLeft or (1 shl i)
            if (matrix.get(a, b)) topRight = topRight or (1 shl i)
        }
        assertEquals(expectedBits, bottomLeft, "Bottom-left version info mismatch")
        assertEquals(expectedBits, topRight, "Top-right version info mismatch")
    }
}

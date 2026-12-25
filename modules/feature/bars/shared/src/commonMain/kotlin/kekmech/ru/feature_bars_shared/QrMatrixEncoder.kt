package kekmech.ru.feature_bars_shared

import kotlin.math.abs

/**
 * Immutable representation of an encoded ISO/IEC 18004 QR Code matrix.
 *
 * Modules are stored in row-major order where `true` represents a dark module
 * and `false` represents a light module. Coordinates use `(x, y)` with `(0, 0)`
 * at the top-left corner.
 *
 * @property size Matrix width and height in modules (`21 + (version - 1) * 4`).
 * @property version QR symbol version (`1..10`).
 * @property modules Flattened row-major array of length `size * size`.
 */
public class QrMatrix(
    public val size: Int,
    public val version: Int,
    public val modules: BooleanArray,
) {
    init {
        require(size > 0) { "QR size must be positive, got $size" }
        require(version in MIN_VERSION..MAX_VERSION) {
            "QR version must be in $MIN_VERSION..$MAX_VERSION, got $version"
        }
        require(modules.size == size * size) {
            "QR modules length (${modules.size}) must equal size * size (${size * size})"
        }
    }

    /**
     * Returns `true` if the module at column [x], row [y] is dark.
     */
    public fun get(x: Int, y: Int): Boolean {
        require(x in 0 until size && y in 0 until size) {
            "QR coordinate ($x, $y) out of bounds for size $size"
        }
        return modules[y * size + x]
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is QrMatrix) return false
        return size == other.size &&
            version == other.version &&
            modules.contentEquals(other.modules)
    }

    override fun hashCode(): Int {
        var result = size
        result = HASH_MULTIPLIER * result + version
        result = HASH_MULTIPLIER * result + modules.contentHashCode()
        return result
    }

    override fun toString(): String =
        "QrMatrix(version=$version, size=$size, modules=${modules.size})"

    private companion object {
        const val MIN_VERSION = 1
        const val MAX_VERSION = 10
        const val HASH_MULTIPLIER = 31
    }
}

/**
 * Pure-Kotlin ISO/IEC 18004 Byte-mode QR Code encoder (Error Correction Level L, Versions 1..10).
 *
 * Zero external dependencies; safe for all Kotlin Multiplatform targets.
 * Uses UTF-8 payload encoding and mask pattern 0 (`(row + col) % 2 == 0`).
 */
public object QrMatrixEncoder {
    /** Maximum UTF-8 payload size supported by Version 10, Error Correction Level L, Byte mode. */
    public const val MAX_BYTES: Int = 271

    private const val VERSION_INFO_MIN_VERSION = 7
    private const val BASE_SIZE = 17
    private const val SIZE_STEP = 4
    private const val BITS_PER_BYTE = 8

    private const val BYTE_MODE_INDICATOR = 0b0100
    private const val MODE_INDICATOR_BITS = 4
    private const val CHAR_COUNT_BITS_SHORT = 8
    private const val CHAR_COUNT_BITS_LONG = 16
    private const val CHAR_COUNT_THRESHOLD_VERSION = 10
    private const val TERMINATOR_BITS = 4

    private const val EC_LEVEL_L_BITS = 0b01
    private const val MASK_PATTERN_0 = 0b000
    private const val FORMAT_GENERATOR_POLY = 0x537
    private const val FORMAT_MASK = 0x5412
    private const val FORMAT_BCH_BITS = 10
    private const val VERSION_GENERATOR_POLY = 0x1F25
    private const val VERSION_BCH_BITS = 12
    private const val VERSION_INFO_BIT_COUNT = 18

    private const val FINDER_SIZE = 7
    private const val TIMING_INDEX = 6
    private const val FORMAT_COORD_INDEX = 8
    private const val ALIGNMENT_RADIUS = 2
    private const val ALIGNMENT_INNER_RING = 1
    private const val ALIGNMENT_FINDER_MARGIN = 8
    private const val VERSION_BLOCK_OFFSET = 11
    private const val VERSION_BLOCK_THICKNESS = 3
    private const val FORMAT_TOP_LEFT_VERTICAL_END = 5
    private const val FORMAT_SPLIT_START_OFFSET = 8
    private const val FORMAT_BOTTOM_LEFT_START = 8
    private const val FORMAT_TOP_LEFT_MSB_INDEX = 14
    private const val FORMAT_BOTTOM_LEFT_OFFSET = 15
    private const val FORMAT_BIT_COUNT = 15
    private const val FORMAT_HALF_SPLIT = 7
    private const val DARK_MODULE_OFFSET = 9

    private const val GF_SIZE = 256
    private const val GF_MODULUS = 255
    private const val GF_PRIMITIVE_POLY = 0x11D
    private const val BYTE_MASK = 0xFF

    private val PAD_BYTES = byteArrayOf(0xEC.toByte(), 0x11.toByte())

    private val VERSION_SPECS = arrayOf(
        VersionSpec(1, 17, 19, 7, 1, 19, 0, 0, intArrayOf()),
        VersionSpec(2, 32, 34, 10, 1, 34, 0, 0, intArrayOf(6, 18)),
        VersionSpec(3, 53, 55, 15, 1, 55, 0, 0, intArrayOf(6, 22)),
        VersionSpec(4, 78, 80, 20, 1, 80, 0, 0, intArrayOf(6, 26)),
        VersionSpec(5, 106, 108, 26, 1, 108, 0, 0, intArrayOf(6, 30)),
        VersionSpec(6, 134, 136, 18, 2, 68, 0, 0, intArrayOf(6, 34)),
        VersionSpec(7, 154, 156, 20, 2, 78, 0, 0, intArrayOf(6, 22, 38)),
        VersionSpec(8, 192, 194, 24, 2, 97, 0, 0, intArrayOf(6, 24, 42)),
        VersionSpec(9, 230, 232, 30, 2, 116, 0, 0, intArrayOf(6, 26, 46)),
        VersionSpec(10, 271, 274, 18, 2, 68, 2, 69, intArrayOf(6, 28, 50)),
    )

    private val FORMAT_BITS_EC_L_MASK_0: Int = computeFormatBits(EC_LEVEL_L_BITS, MASK_PATTERN_0)

    /**
     * Encodes [text] as a UTF-8 Byte-mode QR Code (EC Level L, Versions 1..10).
     *
     * @return Encoded [QrMatrix], or `null` if [text] is empty or exceeds [MAX_BYTES] UTF-8 bytes.
     */
    public fun encode(text: String): QrMatrix? {
        if (text.isEmpty()) return null
        val payload = text.encodeToByteArray()
        val spec = selectVersion(payload.size) ?: return null

        val dataCodewords = buildDataCodewords(payload, spec)
        val finalCodewords = interleaveWithErrorCorrection(dataCodewords, spec)
        val size = BASE_SIZE + spec.version * SIZE_STEP

        val grid = QrGrid(size)
        drawFunctionPatterns(grid, spec)
        placeDataBits(grid, finalCodewords)
        applyMaskZero(grid)
        drawFormatBits(grid, FORMAT_BITS_EC_L_MASK_0)
        if (spec.version >= VERSION_INFO_MIN_VERSION) {
            drawVersionBits(grid, computeVersionBits(spec.version))
        }
        return QrMatrix(size = size, version = spec.version, modules = grid.modules)
    }

    private fun selectVersion(byteLength: Int): VersionSpec? {
        if (byteLength <= 0 || byteLength > MAX_BYTES) return null
        return VERSION_SPECS.firstOrNull { byteLength <= it.maxBytes }
    }

    private fun buildDataCodewords(payload: ByteArray, spec: VersionSpec): ByteArray {
        val bits = BitBuffer()
        bits.append(BYTE_MODE_INDICATOR, MODE_INDICATOR_BITS)
        bits.append(payload.size, spec.charCountBits)
        for (byte in payload) {
            bits.append(byte.toInt() and BYTE_MASK, BITS_PER_BYTE)
        }

        val totalDataBits = spec.totalDataCodewords * BITS_PER_BYTE
        val terminatorBits = minOf(TERMINATOR_BITS, totalDataBits - bits.size)
        if (terminatorBits > 0) {
            bits.append(0, terminatorBits)
        }

        val remainder = bits.size % BITS_PER_BYTE
        if (remainder != 0) {
            bits.append(0, BITS_PER_BYTE - remainder)
        }

        val codewords = bits.toByteArray(spec.totalDataCodewords)
        var byteIndex = bits.size / BITS_PER_BYTE
        var padIndex = 0
        while (byteIndex < spec.totalDataCodewords) {
            codewords[byteIndex] = PAD_BYTES[padIndex and 1]
            byteIndex++
            padIndex++
        }
        return codewords
    }

    private fun interleaveWithErrorCorrection(
        dataCodewords: ByteArray,
        spec: VersionSpec,
    ): ByteArray {
        val dataBlocks = splitIntoBlocks(dataCodewords, spec)
        val generator = ReedSolomon.buildGeneratorPolynomial(spec.ecCodewordsPerBlock)
        val ecBlocks = dataBlocks.map { block ->
            ReedSolomon.computeRemainders(block, generator, spec.ecCodewordsPerBlock)
        }

        val totalBytes = spec.totalDataCodewords + spec.totalBlocks * spec.ecCodewordsPerBlock
        val result = ByteArray(totalBytes)
        var writeIndex = 0

        val maxDataLen = maxOf(spec.group1DataCodewords, spec.group2DataCodewords)
        for (col in 0 until maxDataLen) {
            for (block in dataBlocks) {
                if (col < block.size) {
                    result[writeIndex++] = block[col]
                }
            }
        }
        for (col in 0 until spec.ecCodewordsPerBlock) {
            for (ecBlock in ecBlocks) {
                result[writeIndex++] = ecBlock[col].toByte()
            }
        }
        return result
    }

    private fun splitIntoBlocks(dataCodewords: ByteArray, spec: VersionSpec): List<ByteArray> {
        val blocks = ArrayList<ByteArray>(spec.totalBlocks)
        var offset = 0
        repeat(spec.group1Blocks) {
            blocks.add(dataCodewords.copyOfRange(offset, offset + spec.group1DataCodewords))
            offset += spec.group1DataCodewords
        }
        repeat(spec.group2Blocks) {
            blocks.add(dataCodewords.copyOfRange(offset, offset + spec.group2DataCodewords))
            offset += spec.group2DataCodewords
        }
        return blocks
    }

    private fun drawFunctionPatterns(grid: QrGrid, spec: VersionSpec) {
        val size = grid.size
        drawFinderPattern(grid, 0, 0)
        drawFinderPattern(grid, size - FINDER_SIZE, 0)
        drawFinderPattern(grid, 0, size - FINDER_SIZE)
        drawAlignmentPatterns(grid, spec.alignmentCenters)
        drawTimingPatterns(grid)
        grid.setFunction(FORMAT_COORD_INDEX, SIZE_STEP * spec.version + DARK_MODULE_OFFSET, true)
        reserveFormatAreas(grid)
        if (spec.version >= VERSION_INFO_MIN_VERSION) {
            reserveVersionAreas(grid)
        }
    }

    private fun drawFinderPattern(grid: QrGrid, originX: Int, originY: Int) {
        for (dy in -1..FINDER_SIZE) {
            for (dx in -1..FINDER_SIZE) {
                val x = originX + dx
                val y = originY + dy
                if (x in 0 until grid.size && y in 0 until grid.size) {
                    val isDark = isFinderModuleDark(dx, dy)
                    grid.setFunction(x, y, isDark)
                }
            }
        }
    }

    private fun isFinderModuleDark(dx: Int, dy: Int): Boolean {
        if (dx !in 0 until FINDER_SIZE || dy !in 0 until FINDER_SIZE) return false
        val onOuterBorder = dx == 0 || dx == FINDER_SIZE - 1 || dy == 0 || dy == FINDER_SIZE - 1
        val inCenterSquare = dx in 2..4 && dy in 2..4
        return onOuterBorder || inCenterSquare
    }

    private fun drawAlignmentPatterns(grid: QrGrid, centers: IntArray) {
        val limit = grid.size - ALIGNMENT_FINDER_MARGIN - 1
        for (cy in centers) {
            for (cx in centers) {
                val overlapsTopLeft = cx <= ALIGNMENT_FINDER_MARGIN && cy <= ALIGNMENT_FINDER_MARGIN
                val overlapsTopRight = cx >= limit && cy <= ALIGNMENT_FINDER_MARGIN
                val overlapsBottomLeft = cx <= ALIGNMENT_FINDER_MARGIN && cy >= limit
                if (!overlapsTopLeft && !overlapsTopRight && !overlapsBottomLeft) {
                    drawAlignmentPattern(grid, cx, cy)
                }
            }
        }
    }

    private fun drawAlignmentPattern(grid: QrGrid, centerX: Int, centerY: Int) {
        for (dy in -ALIGNMENT_RADIUS..ALIGNMENT_RADIUS) {
            for (dx in -ALIGNMENT_RADIUS..ALIGNMENT_RADIUS) {
                val distance = maxOf(abs(dx), abs(dy))
                grid.setFunction(centerX + dx, centerY + dy, distance != ALIGNMENT_INNER_RING)
            }
        }
    }

    private fun drawTimingPatterns(grid: QrGrid) {
        val start = FINDER_SIZE + 1
        val endExclusive = grid.size - FINDER_SIZE - 1
        for (i in start until endExclusive) {
            val isDark = i % 2 == 0
            grid.setFunction(i, TIMING_INDEX, isDark)
            grid.setFunction(TIMING_INDEX, i, isDark)
        }
    }

    private fun reserveFormatAreas(grid: QrGrid) {
        val size = grid.size
        for (i in 0..FORMAT_COORD_INDEX) {
            grid.reserveIfUnset(i, FORMAT_COORD_INDEX)
            grid.reserveIfUnset(FORMAT_COORD_INDEX, i)
        }
        for (x in size - FORMAT_SPLIT_START_OFFSET until size) {
            grid.reserveIfUnset(x, FORMAT_COORD_INDEX)
        }
        for (y in size - FINDER_SIZE until size) {
            grid.reserveIfUnset(FORMAT_COORD_INDEX, y)
        }
    }

    private fun reserveVersionAreas(grid: QrGrid) {
        val size = grid.size
        for (i in 0 until VERSION_INFO_BIT_COUNT) {
            val a = size - VERSION_BLOCK_OFFSET + i % VERSION_BLOCK_THICKNESS
            val b = i / VERSION_BLOCK_THICKNESS
            grid.reserveIfUnset(b, a)
            grid.reserveIfUnset(a, b)
        }
    }

    private fun placeDataBits(grid: QrGrid, codewords: ByteArray) {
        val totalBits = codewords.size * BITS_PER_BYTE
        var bitIndex = 0
        var upward = true
        var rightCol = grid.size - 1

        while (rightCol > 0) {
            if (rightCol == TIMING_INDEX) {
                rightCol--
            }
            for (step in 0 until grid.size) {
                val y = if (upward) grid.size - 1 - step else step
                for (offset in 0..1) {
                    val x = rightCol - offset
                    if (!grid.isReserved(x, y)) {
                        val isDark = if (bitIndex < totalBits) {
                            readBit(codewords, bitIndex)
                        } else {
                            false
                        }
                        bitIndex++
                        grid.setModule(x, y, isDark)
                    }
                }
            }
            upward = !upward
            rightCol -= 2
        }
    }

    private fun readBit(codewords: ByteArray, bitIndex: Int): Boolean {
        val byteValue = codewords[bitIndex / BITS_PER_BYTE].toInt() and BYTE_MASK
        val shift = BITS_PER_BYTE - 1 - (bitIndex % BITS_PER_BYTE)
        return ((byteValue ushr shift) and 1) != 0
    }

    private fun applyMaskZero(grid: QrGrid) {
        for (y in 0 until grid.size) {
            for (x in 0 until grid.size) {
                if (!grid.isReserved(x, y) && (x + y) % 2 == 0) {
                    grid.toggleModule(x, y)
                }
            }
        }
    }

    private fun drawFormatBits(grid: QrGrid, formatBits: Int) {
        val size = grid.size
        // First copy around top-left finder
        for (i in 0..FORMAT_TOP_LEFT_VERTICAL_END) {
            grid.setFunction(FORMAT_COORD_INDEX, i, formatBit(formatBits, i))
        }
        grid.setFunction(FORMAT_COORD_INDEX, FINDER_SIZE, formatBit(formatBits, 6))
        grid.setFunction(FORMAT_COORD_INDEX, FORMAT_COORD_INDEX, formatBit(formatBits, FORMAT_HALF_SPLIT))
        grid.setFunction(FINDER_SIZE, FORMAT_COORD_INDEX, formatBit(formatBits, 8))
        for (i in 9 until FORMAT_BIT_COUNT) {
            grid.setFunction(FORMAT_TOP_LEFT_MSB_INDEX - i, FORMAT_COORD_INDEX, formatBit(formatBits, i))
        }

        // Second copy split along top-right and bottom-left finders
        for (i in 0..FORMAT_HALF_SPLIT) {
            grid.setFunction(size - 1 - i, FORMAT_COORD_INDEX, formatBit(formatBits, i))
        }
        for (i in FORMAT_BOTTOM_LEFT_START until FORMAT_BIT_COUNT) {
            grid.setFunction(FORMAT_COORD_INDEX, size - FORMAT_BOTTOM_LEFT_OFFSET + i, formatBit(formatBits, i))
        }
    }

    private fun drawVersionBits(grid: QrGrid, versionBits: Int) {
        val size = grid.size
        for (i in 0 until VERSION_INFO_BIT_COUNT) {
            val isDark = ((versionBits ushr i) and 1) != 0
            val a = size - VERSION_BLOCK_OFFSET + i % VERSION_BLOCK_THICKNESS
            val b = i / VERSION_BLOCK_THICKNESS
            grid.setFunction(b, a, isDark)
            grid.setFunction(a, b, isDark)
        }
    }

    private fun formatBit(bits: Int, index: Int): Boolean = ((bits ushr index) and 1) != 0

    private fun computeFormatBits(ecLevelBits: Int, maskPattern: Int): Int {
        val data = (ecLevelBits shl 3) or maskPattern
        var rem = data
        repeat(FORMAT_BCH_BITS) {
            rem = (rem shl 1) xor ((rem ushr (FORMAT_BCH_BITS - 1)) * FORMAT_GENERATOR_POLY)
        }
        return ((data shl FORMAT_BCH_BITS) or rem) xor FORMAT_MASK
    }

    private fun computeVersionBits(version: Int): Int {
        var rem = version
        repeat(VERSION_BCH_BITS) {
            rem = (rem shl 1) xor ((rem ushr (VERSION_BCH_BITS - 1)) * VERSION_GENERATOR_POLY)
        }
        return (version shl VERSION_BCH_BITS) or rem
    }

    private class VersionSpec(
        val version: Int,
        val maxBytes: Int,
        val totalDataCodewords: Int,
        val ecCodewordsPerBlock: Int,
        val group1Blocks: Int,
        val group1DataCodewords: Int,
        val group2Blocks: Int,
        val group2DataCodewords: Int,
        val alignmentCenters: IntArray,
    ) {
        val totalBlocks: Int get() = group1Blocks + group2Blocks
        val charCountBits: Int
            get() = if (version < CHAR_COUNT_THRESHOLD_VERSION) {
                CHAR_COUNT_BITS_SHORT
            } else {
                CHAR_COUNT_BITS_LONG
            }
    }

    private class QrGrid(val size: Int) {
        val modules: BooleanArray = BooleanArray(size * size)
        private val reserved: BooleanArray = BooleanArray(size * size)

        fun isReserved(x: Int, y: Int): Boolean = reserved[y * size + x]

        fun setModule(x: Int, y: Int, isDark: Boolean) {
            modules[y * size + x] = isDark
        }

        fun toggleModule(x: Int, y: Int) {
            val idx = y * size + x
            modules[idx] = !modules[idx]
        }

        fun setFunction(x: Int, y: Int, isDark: Boolean) {
            val idx = y * size + x
            modules[idx] = isDark
            reserved[idx] = true
        }

        fun reserveIfUnset(x: Int, y: Int) {
            reserved[y * size + x] = true
        }
    }

    private class BitBuffer {
        private var data = BooleanArray(INITIAL_CAPACITY)
        var size: Int = 0
            private set

        fun append(value: Int, bitCount: Int) {
            ensureCapacity(size + bitCount)
            for (shift in bitCount - 1 downTo 0) {
                data[size++] = ((value ushr shift) and 1) != 0
            }
        }

        fun toByteArray(targetLength: Int): ByteArray {
            val result = ByteArray(targetLength)
            for (i in 0 until size) {
                if (data[i]) {
                    val byteIndex = i / BITS_PER_BYTE
                    val bitOffset = BITS_PER_BYTE - 1 - (i % BITS_PER_BYTE)
                    result[byteIndex] = (result[byteIndex].toInt() or (1 shl bitOffset)).toByte()
                }
            }
            return result
        }

        private fun ensureCapacity(required: Int) {
            if (required <= data.size) return
            var nextSize = data.size
            while (nextSize < required) {
                nextSize *= 2
            }
            data = data.copyOf(nextSize)
        }

        private companion object {
            const val INITIAL_CAPACITY = 256
        }
    }

    private object ReedSolomon {
        private val exp = IntArray(GF_SIZE * 2)
        private val log = IntArray(GF_SIZE)

        init {
            var value = 1
            for (i in 0 until GF_MODULUS) {
                exp[i] = value
                exp[i + GF_MODULUS] = value
                log[value] = i
                value = value shl 1
                if (value >= GF_SIZE) {
                    value = value xor GF_PRIMITIVE_POLY
                }
            }
        }

        fun buildGeneratorPolynomial(degree: Int): IntArray {
            var poly = intArrayOf(1)
            for (i in 0 until degree) {
                val root = exp[i]
                val next = IntArray(poly.size + 1)
                for (j in poly.indices) {
                    next[j] = next[j] xor poly[j]
                    next[j + 1] = next[j + 1] xor multiply(poly[j], root)
                }
                poly = next
            }
            return poly
        }

        fun computeRemainders(data: ByteArray, generator: IntArray, ecCount: Int): IntArray {
            val work = IntArray(data.size + ecCount)
            for (i in data.indices) {
                work[i] = data[i].toInt() and BYTE_MASK
            }
            for (i in data.indices) {
                val factor = work[i]
                if (factor != 0) {
                    for (j in 1 until generator.size) {
                        work[i + j] = work[i + j] xor multiply(generator[j], factor)
                    }
                }
            }
            return work.copyOfRange(data.size, work.size)
        }

        private fun multiply(a: Int, b: Int): Int {
            if (a == 0 || b == 0) return 0
            return exp[log[a] + log[b]]
        }
    }
}

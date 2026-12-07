package io.github.aughtone.viewable.graphics

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sqrt

/*
 * PNG and JPEG writers in plain Kotlin, for the bitmaps of the rasteriser in SoftwareRaster.kt.
 * Each writes a file any reader opens, and neither tries to write the smallest one: the PNG packs
 * only runs of one byte, and the JPEG's Huffman codes are all one length.
 */

/** These pixels in [format], as the other platforms encode theirs. */
internal fun RasterImage.encode(format: ImageFormat): ByteArray = when (format) {
    ImageFormat.PNG -> toPng()
    ImageFormat.JPEG -> toJpeg()
}

private class Bytes(capacity: Int) {
    private var data = ByteArray(capacity.coerceAtLeast(64))
    var size = 0
        private set

    fun byte(value: Int) {
        if (size == data.size) data = data.copyOf(data.size * 2)
        data[size++] = value.toByte()
    }

    fun short(value: Int) {
        byte(value ushr 8)
        byte(value)
    }

    fun int(value: Int) {
        short(value ushr 16)
        short(value)
    }

    fun bytes(values: ByteArray, from: Int = 0, until: Int = values.size) {
        for (index in from until until) byte(values[index].toInt())
    }

    fun ascii(text: String) = text.forEach { byte(it.code) }

    fun toByteArray(): ByteArray = data.copyOf(size)
}

// ── PNG ───────────────────────────────────────────────────────────────────────

private val crcTable = IntArray(256) { index ->
    var value = index
    repeat(8) { value = if (value and 1 != 0) (value ushr 1) xor 0xEDB88320.toInt() else value ushr 1 }
    value
}

private fun crc32(data: ByteArray): Int {
    var crc = -1
    for (byte in data) crc = crcTable[(crc xor byte.toInt()) and 0xFF] xor (crc ushr 8)
    return crc.inv()
}

private fun adler32(data: ByteArray): Int {
    var a = 1
    var b = 0
    for (byte in data) {
        a = (a + (byte.toInt() and 0xFF)) % 65521
        b = (b + a) % 65521
    }
    return (b shl 16) or a
}

/**
 * Writes DEFLATE data with the format's fixed codes, least significant bit first. The only
 * repeats it looks for are runs of one byte, which is most of a drawing once each row has had the
 * row above taken from it: flat colour becomes zeros.
 */
private class Deflater(private val out: Bytes) {
    private var buffer = 0
    private var held = 0

    private fun bits(value: Int, count: Int) {
        buffer = buffer or (value shl held)
        held += count
        while (held >= 8) {
            out.byte(buffer and 0xFF)
            buffer = buffer ushr 8
            held -= 8
        }
    }

    /** A Huffman code, which unlike every other field goes most significant bit first. */
    private fun code(value: Int, length: Int) {
        var reversed = 0
        for (bit in 0 until length) if (value and (1 shl bit) != 0) reversed = reversed or (1 shl (length - 1 - bit))
        bits(reversed, length)
    }

    private fun symbol(value: Int) = when {
        value < 144 -> code(0x30 + value, 8)
        value < 256 -> code(0x190 + value - 144, 9)
        value < 280 -> code(value - 256, 7)
        else -> code(0xC0 + value - 280, 8)
    }

    /** A run of [length] more of the byte before it: 3 to 258 of them. */
    private fun run(length: Int) {
        val index = runBases.indexOfLast { it <= length }
        symbol(257 + index)
        if (runExtraBits[index] > 0) bits(length - runBases[index], runExtraBits[index])
        // Distance 1 is the first of the fixed five-bit distance codes.
        code(0, 5)
    }

    fun write(data: ByteArray) {
        // One block, the last, with the fixed codes.
        bits(1, 1)
        bits(1, 2)
        var at = 0
        while (at < data.size) {
            var length = 0
            if (at > 0) while (at + length < data.size && length < 258 && data[at + length] == data[at - 1]) length++
            if (length >= 3) {
                run(length)
                at += length
            } else {
                symbol(data[at].toInt() and 0xFF)
                at++
            }
        }
        symbol(256)
        if (held > 0) bits(0, 8 - held)
    }

    private companion object {
        /** The shortest run each of the 29 length codes stands for, and how many more bits say how much longer. */
        val runBases = intArrayOf(3, 4, 5, 6, 7, 8, 9, 10, 11, 13, 15, 17, 19, 23, 27, 31, 35, 43, 51, 59, 67, 83, 99, 115, 131, 163, 195, 227, 258)
        val runExtraBits = intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 3, 4, 4, 4, 4, 5, 5, 5, 5, 0)
    }
}

/**
 * An eight-bit RGBA PNG with its alpha kept. Each row is stored as its difference from the row
 * above, and runs of one byte are packed, which is light work and makes a flat drawing small.
 */
private fun RasterImage.toPng(): ByteArray {
    // Each row is a filter byte, 2 for "less the row above", and then its pixels as red, green,
    // blue, alpha.
    val stride = 1 + width * 4
    val rows = ByteArray(height * stride)
    var at = 0
    for (y in 0 until height) {
        rows[at++] = 2
        for (x in 0 until width) {
            val argb = pixels[y * width + x]
            val above = if (y == 0) 0 else pixels[(y - 1) * width + x]
            rows[at++] = ((argb ushr 16) - (above ushr 16)).toByte()
            rows[at++] = ((argb ushr 8) - (above ushr 8)).toByte()
            rows[at++] = (argb - above).toByte()
            rows[at++] = ((argb ushr 24) - (above ushr 24)).toByte()
        }
    }
    val zlib = Bytes(rows.size / 8 + 64)
    zlib.byte(0x78)
    zlib.byte(0x01)
    Deflater(zlib).write(rows)
    zlib.int(adler32(rows))

    val png = Bytes(zlib.size + 64)
    intArrayOf(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A).forEach(png::byte)
    fun chunk(type: String, data: ByteArray) {
        val body = Bytes(data.size + 4).apply { ascii(type); bytes(data) }.toByteArray()
        png.int(data.size)
        png.bytes(body)
        png.int(crc32(body))
    }
    chunk("IHDR", Bytes(13).apply { int(width); int(height); byte(8); byte(6); byte(0); byte(0); byte(0) }.toByteArray())
    chunk("IDAT", zlib.toByteArray())
    chunk("IEND", ByteArray(0))
    return png.toByteArray()
}

// ── JPEG ──────────────────────────────────────────────────────────────────────

/** The order a block's 64 values are written in, from the lowest frequency to the highest. */
private val zigzag = intArrayOf(
    0, 1, 8, 16, 9, 2, 3, 10, 17, 24, 32, 25, 18, 11, 4, 5, 12, 19, 26, 33, 40, 48, 41, 34, 27, 20, 13, 6, 7, 14, 21, 28,
    35, 42, 49, 56, 57, 50, 43, 36, 29, 22, 15, 23, 30, 37, 44, 51, 58, 59, 52, 45, 38, 31, 39, 46, 53, 60, 61, 54, 47, 55, 62, 63,
)

// The quantisation tables of the JPEG standard's Annex K, for brightness and for colour.
private val brightnessSteps = intArrayOf(
    16, 11, 10, 16, 24, 40, 51, 61, 12, 12, 14, 19, 26, 58, 60, 55, 14, 13, 16, 24, 40, 57, 69, 56, 14, 17, 22, 29, 51, 87, 80, 62,
    18, 22, 37, 56, 68, 109, 103, 77, 24, 35, 55, 64, 81, 104, 113, 92, 49, 64, 78, 87, 103, 121, 120, 101, 72, 92, 95, 98, 112, 100, 103, 99,
)
private val colourSteps = intArrayOf(
    17, 18, 24, 47, 99, 99, 99, 99, 18, 21, 26, 66, 99, 99, 99, 99, 24, 26, 56, 99, 99, 99, 99, 99, 47, 66, 99, 99, 99, 99, 99, 99,
    99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99,
)

/** The standard's steps at quality 90 of 100: each is a fifth of its Annex K value, and at least 1. */
private fun IntArray.atQuality(): IntArray = IntArray(64) { ((this[it] * 20 + 50) / 100).coerceIn(1, 255) }

/**
 * A Huffman table: how many codes there are of each length from 1 to 16 bits, and the symbols
 * they stand for, shortest code first.
 */
private class HuffmanTable(val lengths: IntArray, val symbols: IntArray) {
    val code = IntArray(256)
    val size = IntArray(256)

    init {
        var next = 0
        var symbol = 0
        for (length in 1..16) {
            repeat(lengths[length - 1]) {
                code[symbols[symbol]] = next
                size[symbols[symbol]] = length
                next++
                symbol++
            }
            next = next shl 1
        }
    }
}

/**
 * The symbols of an AC table: a run of zeros before a value, 0 to 15, and the value's size in
 * bits, 1 to 10, with the two specials "the block ends here" (0x00) and "sixteen zeros" (0xF0).
 * They are given eight-bit codes, the specials first. Any table that gives every symbol a code is
 * a valid one, since the file carries its tables; this one is not the standard's, which is
 * shorter for the common symbols and longer to get right by hand.
 */
private val acSymbols = IntArray(162).also { symbols ->
    symbols[0] = 0x00
    symbols[1] = 0xF0
    var at = 2
    for (size in 1..10) for (run in 0..15) symbols[at++] = (run shl 4) or size
}
private val dcTable = HuffmanTable(
    intArrayOf(0, 1, 5, 1, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0, 0, 0),
    intArrayOf(0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11),
)
private val acTable = HuffmanTable(IntArray(16).also { it[7] = 162 }, acSymbols)

private val cosine = Array(8) { x -> DoubleArray(8) { u -> cos((2 * x + 1) * u * PI / 16) } }

/** The discrete cosine transform of an 8 by 8 block, in place. */
private fun transform(block: DoubleArray) {
    val rows = DoubleArray(64)
    for (y in 0 until 8) for (u in 0 until 8) {
        var sum = 0.0
        for (x in 0 until 8) sum += block[y * 8 + x] * cosine[x][u]
        rows[y * 8 + u] = sum * (if (u == 0) 1 / sqrt(2.0) else 1.0) / 2
    }
    for (u in 0 until 8) for (v in 0 until 8) {
        var sum = 0.0
        for (y in 0 until 8) sum += rows[y * 8 + u] * cosine[y][v]
        block[v * 8 + u] = sum * (if (v == 0) 1 / sqrt(2.0) else 1.0) / 2
    }
}

/**
 * A baseline JPEG at full colour resolution. JPEG has no transparency, so the pixels are laid
 * over white first, as the other platforms do.
 */
private fun RasterImage.toJpeg(): ByteArray {
    val out = Bytes(width * height / 2 + 1024)
    val steps = arrayOf(brightnessSteps.atQuality(), colourSteps.atQuality())
    fun segment(marker: Int, write: Bytes.() -> Unit) {
        val body = Bytes(256).apply(write).toByteArray()
        out.short(marker)
        out.short(body.size + 2)
        out.bytes(body)
    }
    out.short(0xFFD8)
    segment(0xFFE0) { ascii("JFIF"); byte(0); short(0x0101); byte(0); short(1); short(1); byte(0); byte(0) }
    for (table in 0..1) segment(0xFFDB) { byte(table); zigzag.forEach { byte(steps[table][it]) } }
    segment(0xFFC0) {
        byte(8); short(height); short(width); byte(3)
        // Brightness and the two colour channels, each at every pixel.
        byte(1); byte(0x11); byte(0)
        byte(2); byte(0x11); byte(1)
        byte(3); byte(0x11); byte(1)
    }
    // One DC and one AC table, shared by all three channels.
    segment(0xFFC4) { byte(0x00); dcTable.lengths.forEach(::byte); dcTable.symbols.forEach(::byte) }
    segment(0xFFC4) { byte(0x10); acTable.lengths.forEach(::byte); acTable.symbols.forEach(::byte) }
    segment(0xFFDA) { byte(3); byte(1); byte(0x00); byte(2); byte(0x00); byte(3); byte(0x00); byte(0); byte(63); byte(0) }

    var buffer = 0
    var held = 0
    fun bits(value: Int, count: Int) {
        buffer = (buffer shl count) or (value and ((1 shl count) - 1))
        held += count
        while (held >= 8) {
            val byte = (buffer ushr (held - 8)) and 0xFF
            out.byte(byte)
            // A data byte of all ones is followed by a zero, so it is not read as a marker.
            if (byte == 0xFF) out.byte(0)
            held -= 8
        }
    }

    /** How many bits [value] needs, and those bits as JPEG writes a signed number. */
    fun magnitude(value: Int): Pair<Int, Int> {
        var size = 0
        var rest = if (value < 0) -value else value
        while (rest != 0) { size++; rest = rest ushr 1 }
        return size to (if (value < 0) value + (1 shl size) - 1 else value)
    }

    val previous = IntArray(3)
    val block = DoubleArray(64)
    val quantised = IntArray(64)
    for (blockY in 0 until height step 8) for (blockX in 0 until width step 8) {
        for (channel in 0..2) {
            for (y in 0 until 8) for (x in 0 until 8) {
                // A block that runs past the edge repeats the last row or column.
                val argb = pixels[(blockY + y).coerceAtMost(height - 1) * width + (blockX + x).coerceAtMost(width - 1)]
                val alpha = (argb ushr 24) / 255.0
                val red = (argb ushr 16 and 0xFF) * alpha + 255 * (1 - alpha)
                val green = (argb ushr 8 and 0xFF) * alpha + 255 * (1 - alpha)
                val blue = (argb and 0xFF) * alpha + 255 * (1 - alpha)
                block[y * 8 + x] = when (channel) {
                    0 -> 0.299 * red + 0.587 * green + 0.114 * blue - 128
                    1 -> -0.168736 * red - 0.331264 * green + 0.5 * blue
                    else -> 0.5 * red - 0.418688 * green - 0.081312 * blue
                }
            }
            transform(block)
            val table = steps[if (channel == 0) 0 else 1]
            for (index in 0 until 64) quantised[index] = (block[zigzag[index]] / table[zigzag[index]]).roundToInt()

            val (dcSize, dcBits) = magnitude(quantised[0] - previous[channel])
            previous[channel] = quantised[0]
            bits(dcTable.code[dcSize], dcTable.size[dcSize])
            if (dcSize > 0) bits(dcBits, dcSize)

            var run = 0
            for (index in 1 until 64) {
                val value = quantised[index]
                if (value == 0) { run++; continue }
                while (run > 15) { bits(acTable.code[0xF0], acTable.size[0xF0]); run -= 16 }
                val (size, valueBits) = magnitude(value.coerceIn(-1023, 1023))
                val symbol = (run shl 4) or size
                bits(acTable.code[symbol], acTable.size[symbol])
                bits(valueBits, size)
                run = 0
            }
            if (run > 0) bits(acTable.code[0x00], acTable.size[0x00])
        }
    }
    // The last byte is filled out with ones.
    if (held > 0) bits((1 shl (8 - held)) - 1, 8 - held)
    out.short(0xFFD9)
    return out.toByteArray()
}

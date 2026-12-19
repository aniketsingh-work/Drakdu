package io.github.aniketsinghwork.drakdu.core

/**
 * Compact pure Kotlin ISO/IEC 18004 QR Code encoder (Byte mode, EC Level L, Versions 1–6).
 * Supports up to 134 UTF-8 bytes (URLs, Wi-Fi payloads, contact snippets, short notes)
 * with zero external dependencies across Android, Desktop, and iOS.
 */
object QrEncoder {
    private data class VersionSpec(
        val version: Int,
        val size: Int,
        val dataBytes: Int,
        val ecBytesPerBlock: Int,
        val numBlocks: Int,
        val alignCenters: IntArray,
    )

    // ISO/IEC 18004 EC Level L (single-block V1–V5, two-block V6)
    private val VERSIONS = listOf(
        VersionSpec(1, 21, 19, 7, 1, intArrayOf()),
        VersionSpec(2, 25, 34, 10, 1, intArrayOf(6, 18)),
        VersionSpec(3, 29, 55, 15, 1, intArrayOf(6, 22)),
        VersionSpec(4, 33, 80, 20, 1, intArrayOf(6, 26)),
        VersionSpec(5, 37, 108, 26, 1, intArrayOf(6, 30)),
        VersionSpec(6, 41, 136, 18, 2, intArrayOf(6, 34)),
    )

    data class QrMatrix(
        val size: Int,
        val modules: BooleanArray,
    ) {
        fun get(row: Int, col: Int): Boolean = modules[row * size + col]
    }

    // GF(256) with primitive polynomial 0x11D
    private val EXP = IntArray(512)
    private val LOG = IntArray(256)

    init {
        var x = 1
        for (i in 0 until 255) {
            EXP[i] = x
            LOG[x] = i
            x = x shl 1
            if (x and 0x100 != 0) x = x xor 0x11d
        }
        for (i in 255 until 512) EXP[i] = EXP[i - 255]
    }

    fun encode(text: String): QrMatrix? {
        val data = text.encodeToByteArray()
        if (data.isEmpty()) return null
        // Byte mode overhead: 4 bits mode + 8 bits len + 4 bits terminator -> 2 bytes
        val spec = VERSIONS.firstOrNull { data.size + 2 <= it.dataBytes } ?: return null

        val codewords = buildDataCodewords(data, spec)
        val interleaved = addErrorCorrectionAndInterleave(codewords, spec)
        val bits = BooleanArray(interleaved.size * 8)
        for (i in interleaved.indices) {
            val b = interleaved[i].toInt() and 0xff
            for (bit in 0 until 8) {
                bits[i * 8 + bit] = ((b ushr (7 - bit)) and 1) != 0
            }
        }

        val size = spec.size
        val base = BooleanArray(size * size)
        val reserved = BooleanArray(size * size)

        placeFinder(base, reserved, size, 0, 0)
        placeFinder(base, reserved, size, 0, size - 7)
        placeFinder(base, reserved, size, size - 7, 0)
        placeAlignment(base, reserved, size, spec.alignCenters)
        placeTiming(base, reserved, size)
        // Dark module
        setReserved(base, reserved, size, 4 * spec.version + 9, 8, true)
        reserveFormatAreas(reserved, size)
        placeDataBits(base, reserved, size, bits)

        var bestMatrix = base
        var bestScore = Int.MAX_VALUE
        for (mask in 0 until 8) {
            val candidate = base.copyOf()
            applyMask(candidate, reserved, size, mask)
            placeFormatInfo(candidate, size, mask)
            val score = penaltyScore(candidate, size)
            if (score < bestScore) {
                bestScore = score
                bestMatrix = candidate
            }
        }
        return QrMatrix(size, bestMatrix)
    }

    private fun buildDataCodewords(data: ByteArray, spec: VersionSpec): ByteArray {
        val bits = ArrayList<Boolean>(spec.dataBytes * 8)
        fun push(value: Int, count: Int) {
            for (i in count - 1 downTo 0) bits.add(((value ushr i) and 1) != 0)
        }
        // Byte mode = 0100
        push(0b0100, 4)
        push(data.size, 8)
        for (b in data) push(b.toInt() and 0xff, 8)
        val capacityBits = spec.dataBytes * 8
        val term = (capacityBits - bits.size).coerceAtMost(4)
        repeat(term) { bits.add(false) }
        while (bits.size % 8 != 0) bits.add(false)

        val out = ByteArray(spec.dataBytes)
        var byteIdx = 0
        var i = 0
        while (i < bits.size && byteIdx < out.size) {
            var v = 0
            for (k in 0 until 8) {
                v = (v shl 1) or if (bits[i + k]) 1 else 0
            }
            out[byteIdx++] = v.toByte()
            i += 8
        }
        val pad = byteArrayOf(0xEC.toByte(), 0x11.toByte())
        var p = 0
        while (byteIdx < out.size) {
            out[byteIdx++] = pad[p % 2]
            p++
        }
        return out
    }

    private fun addErrorCorrectionAndInterleave(data: ByteArray, spec: VersionSpec): ByteArray {
        val blockSize = spec.dataBytes / spec.numBlocks
        val dataBlocks = Array(spec.numBlocks) { i ->
            data.copyOfRange(i * blockSize, (i + 1) * blockSize)
        }
        val ecBlocks = Array(spec.numBlocks) { i ->
            rsEncode(dataBlocks[i], spec.ecBytesPerBlock)
        }
        val out = ByteArray(spec.dataBytes + spec.ecBytesPerBlock * spec.numBlocks)
        var idx = 0
        for (c in 0 until blockSize) {
            for (b in 0 until spec.numBlocks) out[idx++] = dataBlocks[b][c]
        }
        for (c in 0 until spec.ecBytesPerBlock) {
            for (b in 0 until spec.numBlocks) out[idx++] = ecBlocks[b][c]
        }
        return out
    }

    private fun rsEncode(data: ByteArray, ecLen: Int): ByteArray {
        var gen = intArrayOf(1)
        for (i in 0 until ecLen) {
            val next = IntArray(gen.size + 1)
            val root = EXP[i]
            for (j in gen.indices) {
                next[j] = next[j] xor gen[j]
                next[j + 1] = next[j + 1] xor gfMul(gen[j], root)
            }
            gen = next
        }
        val rem = IntArray(ecLen)
        for (b in data) {
            val factor = (b.toInt() and 0xff) xor rem[0]
            for (j in 0 until ecLen - 1) rem[j] = rem[j + 1]
            rem[ecLen - 1] = 0
            if (factor != 0) {
                for (j in 0 until ecLen) {
                    rem[j] = rem[j] xor gfMul(gen[j + 1], factor)
                }
            }
        }
        return ByteArray(ecLen) { rem[it].toByte() }
    }

    private fun gfMul(a: Int, b: Int): Int = if (a == 0 || b == 0) 0 else EXP[LOG[a] + LOG[b]]

    private fun setReserved(m: BooleanArray, r: BooleanArray, size: Int, row: Int, col: Int, dark: Boolean) {
        if (row in 0 until size && col in 0 until size) {
            m[row * size + col] = dark
            r[row * size + col] = true
        }
    }

    private fun placeFinder(m: BooleanArray, r: BooleanArray, size: Int, top: Int, left: Int) {
        for (dr in -1..7) {
            for (dc in -1..7) {
                val rr = top + dr
                val cc = left + dc
                if (rr !in 0 until size || cc !in 0 until size) continue
                val inOuter = dr in 0..6 && dc in 0..6
                val dark = inOuter && (
                    dr == 0 || dr == 6 || dc == 0 || dc == 6 || (dr in 2..4 && dc in 2..4)
                    )
                setReserved(m, r, size, rr, cc, dark)
            }
        }
    }

    private fun placeAlignment(m: BooleanArray, r: BooleanArray, size: Int, centers: IntArray) {
        for (cr in centers) {
            for (cc in centers) {
                if (r[cr * size + cc]) continue
                for (dr in -2..2) {
                    for (dc in -2..2) {
                        val dark = kotlin.math.max(kotlin.math.abs(dr), kotlin.math.abs(dc)) != 1
                        setReserved(m, r, size, cr + dr, cc + dc, dark)
                    }
                }
            }
        }
    }

    private fun placeTiming(m: BooleanArray, r: BooleanArray, size: Int) {
        for (i in 8 until size - 8) {
            val dark = i % 2 == 0
            if (!r[6 * size + i]) setReserved(m, r, size, 6, i, dark)
            if (!r[i * size + 6]) setReserved(m, r, size, i, 6, dark)
        }
    }

    private fun reserveFormatAreas(r: BooleanArray, size: Int) {
        for (i in 0..8) {
            r[8 * size + i] = true
            r[i * size + 8] = true
        }
        for (i in 0..7) {
            r[8 * size + (size - 1 - i)] = true
            r[(size - 1 - i) * size + 8] = true
        }
    }

    private fun placeDataBits(m: BooleanArray, r: BooleanArray, size: Int, bits: BooleanArray) {
        var idx = 0
        var upward = true
        var col = size - 1
        while (col > 0) {
            if (col == 6) col--
            for (step in 0 until size) {
                val row = if (upward) size - 1 - step else step
                for (dx in 0..1) {
                    val c = col - dx
                    if (!r[row * size + c]) {
                        m[row * size + c] = if (idx < bits.size) bits[idx++] else false
                    }
                }
            }
            upward = !upward
            col -= 2
        }
    }

    private fun applyMask(m: BooleanArray, r: BooleanArray, size: Int, mask: Int) {
        for (row in 0 until size) {
            for (col in 0 until size) {
                if (r[row * size + col]) continue
                val flip = when (mask) {
                    0 -> (row + col) % 2 == 0
                    1 -> row % 2 == 0
                    2 -> col % 3 == 0
                    3 -> (row + col) % 3 == 0
                    4 -> ((row / 2) + (col / 3)) % 2 == 0
                    5 -> ((row * col) % 2 + (row * col) % 3) == 0
                    6 -> (((row * col) % 2 + (row * col) % 3) % 2) == 0
                    else -> (((row + col) % 2 + (row * col) % 3) % 2) == 0
                }
                if (flip) m[row * size + col] = !m[row * size + col]
            }
        }
    }

    private fun placeFormatInfo(m: BooleanArray, size: Int, mask: Int) {
        // EC Level L = 01
        val data = (0b01 shl 3) or mask
        var rem = data shl 10
        for (i in 14 downTo 10) {
            if ((rem and (1 shl i)) != 0) rem = rem xor (0x537 shl (i - 10))
        }
        val bits = ((data shl 10) or rem) xor 0x5412

        // Bit index 0 is LSB, 14 is MSB (ISO/IEC 18004 Fig. 25)
        val topLeft = arrayOf(
            0 to 8, 1 to 8, 2 to 8, 3 to 8, 4 to 8, 5 to 8, 7 to 8, 8 to 8,
            8 to 7, 8 to 5, 8 to 4, 8 to 3, 8 to 2, 8 to 1, 8 to 0,
        )
        for (i in 0 until 15) {
            val dark = ((bits ushr i) and 1) != 0
            val (r1, c1) = topLeft[i]
            m[r1 * size + c1] = dark
            if (i < 8) {
                m[8 * size + (size - 1 - i)] = dark
            } else {
                m[(size - 15 + i) * size + 8] = dark
            }
        }
    }

    private fun penaltyScore(m: BooleanArray, size: Int): Int {
        var penalty = 0
        for (r in 0 until size) {
            var run = 1
            for (c in 1 until size) {
                if (m[r * size + c] == m[r * size + c - 1]) run++ else {
                    if (run >= 5) penalty += 3 + (run - 5)
                    run = 1
                }
            }
            if (run >= 5) penalty += 3 + (run - 5)
        }
        for (c in 0 until size) {
            var run = 1
            for (r in 1 until size) {
                if (m[r * size + c] == m[(r - 1) * size + c]) run++ else {
                    if (run >= 5) penalty += 3 + (run - 5)
                    run = 1
                }
            }
            if (run >= 5) penalty += 3 + (run - 5)
        }
        for (r in 0 until size - 1) {
            for (c in 0 until size - 1) {
                val v = m[r * size + c]
                if (v == m[r * size + c + 1] && v == m[(r + 1) * size + c] && v == m[(r + 1) * size + c + 1]) {
                    penalty += 3
                }
            }
        }
        return penalty
    }

    fun wifiPayload(ssid: String, password: String, security: String = "WPA"): String {
        fun esc(s: String) = s.replace("\\", "\\\\").replace(";", "\\;").replace(":", "\\:")
        return "WIFI:T:$security;S:${esc(ssid)};P:${esc(password)};;"
    }

    /**
     * Compact vCard 3.0 payload that fits comfortably inside QR versions 1–6.
     */
    fun vCardPayload(
        fullName: String,
        phone: String = "",
        email: String = "",
        org: String = "",
    ): String {
        fun cleanLine(raw: String): String = raw
            .replace(Regex("[\\r\\n]+"), " ")
            .trim()
        fun escText(raw: String): String = cleanLine(raw)
            .replace("\\", "\\\\")
            .replace(";", "\\;")
            .replace(",", "\\,")
        fun cleanToken(raw: String): String = raw
            .replace("\r", "")
            .replace("\n", "")
            .trim()
        return buildString {
            append("BEGIN:VCARD\nVERSION:3.0\n")
            append("FN:").append(escText(fullName)).append('\n')
            if (org.isNotBlank()) append("ORG:").append(escText(org)).append('\n')
            if (phone.isNotBlank()) append("TEL:").append(cleanToken(phone)).append('\n')
            if (email.isNotBlank()) append("EMAIL:").append(cleanToken(email)).append('\n')
            append("END:VCARD")
        }
    }

    /**
     * Zero-dependency pure-Kotlin PNG encoder (8-bit RGB, zlib stored DEFLATE blocks)
     * so QR export produces identical crisp PNG bytes on Android, Desktop, and iOS.
     */
    fun toPngBytes(matrix: QrMatrix, scale: Int = 12, quietZone: Int = 4): ByteArray {
        val safeScale = scale.coerceIn(4, 24)
        val safeQuiet = quietZone.coerceIn(1, 8)
        val dim = (matrix.size + safeQuiet * 2) * safeScale

        // Grayscale (color type 0, 8-bit) keeps QR PNG tiny without extra dependencies.
        val rowLen = 1 + dim
        val raw = ByteArray(rowLen * dim)
        for (y in 0 until dim) {
            val rowOff = y * rowLen
            raw[rowOff] = 0 // filter type 0 (None)
            val modY = y / safeScale - safeQuiet
            for (x in 0 until dim) {
                val modX = x / safeScale - safeQuiet
                val isDark = modY in 0 until matrix.size &&
                    modX in 0 until matrix.size &&
                    matrix.get(modY, modX)
                raw[rowOff + 1 + x] = if (isDark) 0x11.toByte() else 0xFF.toByte()
            }
        }

        val zlib = wrapZlibStored(raw)
        val ihdr = ByteArray(13).apply {
            writeIntBE(this, 0, dim)
            writeIntBE(this, 4, dim)
            this[8] = 8 // bit depth
            this[9] = 0 // color type: grayscale
            this[10] = 0 // compression
            this[11] = 0 // filter
            this[12] = 0 // interlace
        }

        val signature = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
        )
        val out = ArrayList<Byte>(signature.size + zlib.size + 64)
        fun append(bytes: ByteArray) { for (b in bytes) out.add(b) }
        append(signature)
        append(pngChunk("IHDR", ihdr))
        append(pngChunk("IDAT", zlib))
        append(pngChunk("IEND", ByteArray(0)))
        return out.toByteArray()
    }

    private fun wrapZlibStored(data: ByteArray): ByteArray {
        val maxBlock = 65535
        val blockCount = ((data.size + maxBlock - 1) / maxBlock).coerceAtLeast(1)
        val out = ByteArray(2 + data.size + blockCount * 5 + 4)
        var pos = 0
        out[pos++] = 0x78 // CMF
        out[pos++] = 0x01 // FLG (check bits valid for 0x7801 % 31 == 0)

        var offset = 0
        var remaining = data.size
        while (true) {
            val len = minOf(remaining, maxBlock)
            val isLast = remaining <= maxBlock
            out[pos++] = if (isLast) 0x01 else 0x00
            out[pos++] = (len and 0xFF).toByte()
            out[pos++] = ((len ushr 8) and 0xFF).toByte()
            val nlen = len.inv() and 0xFFFF
            out[pos++] = (nlen and 0xFF).toByte()
            out[pos++] = ((nlen ushr 8) and 0xFF).toByte()
            if (len > 0) {
                data.copyInto(out, pos, offset, offset + len)
                pos += len
                offset += len
                remaining -= len
            }
            if (isLast) break
        }

        writeIntBE(out, pos, adler32(data))
        return out
    }

    private fun pngChunk(type: String, data: ByteArray): ByteArray {
        val typeBytes = type.encodeToByteArray()
        val buf = ByteArray(4 + 4 + data.size + 4)
        writeIntBE(buf, 0, data.size)
        typeBytes.copyInto(buf, 4)
        data.copyInto(buf, 8)
        val crc = crc32(buf, 4, 4 + data.size)
        writeIntBE(buf, 8 + data.size, crc)
        return buf
    }

    private fun writeIntBE(buf: ByteArray, offset: Int, value: Int) {
        buf[offset] = ((value ushr 24) and 0xFF).toByte()
        buf[offset + 1] = ((value ushr 16) and 0xFF).toByte()
        buf[offset + 2] = ((value ushr 8) and 0xFF).toByte()
        buf[offset + 3] = (value and 0xFF).toByte()
    }

    private fun adler32(data: ByteArray): Int {
        var s1 = 1
        var s2 = 0
        for (b in data) {
            s1 = (s1 + (b.toInt() and 0xFF)) % 65521
            s2 = (s2 + s1) % 65521
        }
        return (s2 shl 16) or s1
    }

    private val CRC_TABLE: IntArray by lazy {
        IntArray(256) { n ->
            var c = n
            repeat(8) {
                c = if ((c and 1) != 0) -0x12477ce0 xor (c ushr 1) else c ushr 1
            }
            c
        }
    }

    private fun crc32(buf: ByteArray, offset: Int, length: Int): Int {
        var c = -1
        for (i in offset until offset + length) {
            c = CRC_TABLE[(c xor buf[i].toInt()) and 0xFF] xor (c ushr 8)
        }
        return c.inv()
    }
}

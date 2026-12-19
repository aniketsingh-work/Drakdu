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
}

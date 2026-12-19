package io.github.aniketsinghwork.drakdu.core

import io.github.aniketsinghwork.drakdu.platform.secureRandomBytes
import kotlin.math.ceil
import kotlin.random.Random

data class TextStats(
    val words: Int,
    val characters: Int,
    val charsNoSpaces: Int,
    val lines: Int,
    val readMinutes: Int,
)

/**
 * Pure Kotlin everyday utilities people normally visit online websites for.
 * Zero network calls, zero external dependencies, runs identically on Android, Desktop, and iOS.
 */
object TextUtilities {
    fun analyze(text: String): TextStats {
        if (text.isEmpty()) return TextStats(0, 0, 0, 0, 0)
        val words = text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
        val charsNoSpaces = text.count { !it.isWhitespace() }
        val lines = text.count { it == '\n' } + 1
        val readMin = if (words == 0) 0 else ceil(words / 200.0).toInt().coerceAtLeast(1)
        return TextStats(
            words = words,
            characters = text.length,
            charsNoSpaces = charsNoSpaces,
            lines = lines,
            readMinutes = readMin,
        )
    }

    fun toTitleCase(text: String): String {
        val sb = StringBuilder(text.length)
        var startOfWord = true
        for (ch in text.lowercase()) {
            if (ch.isWhitespace()) {
                sb.append(ch)
                startOfWord = true
            } else if (startOfWord) {
                sb.append(ch.uppercaseChar())
                startOfWord = false
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toSentenceCase(text: String): String {
        val sb = StringBuilder(text.length)
        var capitalizeNext = true
        for (ch in text.lowercase()) {
            if (capitalizeNext && ch.isLetter()) {
                sb.append(ch.uppercaseChar())
                capitalizeNext = false
            } else {
                sb.append(ch)
                if (ch == '.' || ch == '!' || ch == '?' || ch == '\n') capitalizeNext = true
            }
        }
        return sb.toString()
    }

    private const val B64_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    fun base64Encode(text: String): String {
        val bytes = text.encodeToByteArray()
        val sb = StringBuilder(((bytes.size + 2) / 3) * 4)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xff
            val b1 = if (i + 1 < bytes.size) bytes[i + 1].toInt() and 0xff else 0
            val b2 = if (i + 2 < bytes.size) bytes[i + 2].toInt() and 0xff else 0
            val triple = (b0 shl 16) or (b1 shl 8) or b2
            sb.append(B64_CHARS[(triple ushr 18) and 0x3f])
            sb.append(B64_CHARS[(triple ushr 12) and 0x3f])
            sb.append(if (i + 1 < bytes.size) B64_CHARS[(triple ushr 6) and 0x3f] else '=')
            sb.append(if (i + 2 < bytes.size) B64_CHARS[triple and 0x3f] else '=')
            i += 3
        }
        return sb.toString()
    }

    fun base64Decode(encoded: String): String? {
        val clean = encoded.filter { !it.isWhitespace() }
        if (clean.isEmpty()) return ""
        if (clean.length % 4 != 0) return null
        val out = ArrayList<Byte>((clean.length / 4) * 3)
        var i = 0
        while (i < clean.length) {
            val c0 = B64_CHARS.indexOf(clean[i])
            val c1 = B64_CHARS.indexOf(clean[i + 1])
            val c2 = if (clean[i + 2] == '=') 0 else B64_CHARS.indexOf(clean[i + 2])
            val c3 = if (clean[i + 3] == '=') 0 else B64_CHARS.indexOf(clean[i + 3])
            if (c0 < 0 || c1 < 0 || c2 < 0 || c3 < 0) return null
            val triple = (c0 shl 18) or (c1 shl 12) or (c2 shl 6) or c3
            out.add(((triple ushr 16) and 0xff).toByte())
            if (clean[i + 2] != '=') out.add(((triple ushr 8) and 0xff).toByte())
            if (clean[i + 3] != '=') out.add((triple and 0xff).toByte())
            i += 4
        }
        return runCatching { out.toByteArray().decodeToString(throwOnInvalidSequence = true) }.getOrNull()
    }

    fun urlEncode(text: String): String {
        val hex = "0123456789ABCDEF"
        val sb = StringBuilder()
        for (b in text.encodeToByteArray()) {
            val v = b.toInt() and 0xff
            val ch = v.toChar()
            if (ch in 'a'..'z' || ch in 'A'..'Z' || ch in '0'..'9' || ch == '-' || ch == '_' || ch == '.' || ch == '~') {
                sb.append(ch)
            } else {
                sb.append('%').append(hex[v ushr 4]).append(hex[v and 0x0f])
            }
        }
        return sb.toString()
    }

    fun urlDecode(encoded: String): String? {
        val out = ArrayList<Byte>(encoded.length)
        var i = 0
        while (i < encoded.length) {
            val ch = encoded[i]
            when {
                ch == '+' -> { out.add(' '.code.toByte()); i++ }
                ch == '%' && i + 2 < encoded.length -> {
                    val hi = encoded[i + 1].digitToIntOrNull(16) ?: return null
                    val lo = encoded[i + 2].digitToIntOrNull(16) ?: return null
                    out.add(((hi shl 4) or lo).toByte())
                    i += 3
                }
                else -> {
                    ch.toString().encodeToByteArray().forEach { out.add(it) }
                    i++
                }
            }
        }
        return runCatching { out.toByteArray().decodeToString(throwOnInvalidSequence = true) }.getOrNull()
    }

    fun prettyJson(raw: String, indentSize: Int = 2): String {
        val sb = StringBuilder()
        var indent = 0
        var inString = false
        var escape = false
        for (ch in raw) {
            if (escape) {
                sb.append(ch)
                escape = false
                continue
            }
            if (ch == '\\' && inString) {
                sb.append(ch)
                escape = true
                continue
            }
            if (ch == '"') {
                inString = !inString
                sb.append(ch)
                continue
            }
            if (inString) {
                sb.append(ch)
                continue
            }
            when (ch) {
                '{', '[' -> {
                    sb.append(ch).append('\n')
                    indent++
                    repeat(indent * indentSize) { sb.append(' ') }
                }
                '}', ']' -> {
                    sb.append('\n')
                    indent = (indent - 1).coerceAtLeast(0)
                    repeat(indent * indentSize) { sb.append(' ') }
                    sb.append(ch)
                }
                ',' -> {
                    sb.append(ch).append('\n')
                    repeat(indent * indentSize) { sb.append(' ') }
                }
                ':' -> sb.append(": ")
                else -> if (!ch.isWhitespace()) sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun minifyJson(raw: String): String {
        val sb = StringBuilder(raw.length)
        var inString = false
        var escape = false
        for (ch in raw) {
            if (escape) { sb.append(ch); escape = false; continue }
            if (ch == '\\' && inString) { sb.append(ch); escape = true; continue }
            if (ch == '"') { inString = !inString; sb.append(ch); continue }
            if (inString || !ch.isWhitespace()) sb.append(ch)
        }
        return sb.toString()
    }

    fun generatePassword(
        length: Int = 18,
        includeNumbers: Boolean = true,
        includeSymbols: Boolean = true,
        random: Random? = null,
    ): String {
        val safeLen = length.coerceIn(6, 48)
        val letters = "abcdefghijkmnopqrstuvwxyzABCDEFGHJKLMNPQRSTUVWXYZ"
        val digits = "23456789"
        val symbols = "!@#$%&*-_=+?"
        val pool = buildString {
            append(letters)
            if (includeNumbers) append(digits)
            if (includeSymbols) append(symbols)
        }
        val chars = if (random != null) {
            CharArray(safeLen) { pool[random.nextInt(pool.length)] }
        } else {
            val bound = pool.length
            val limit = 256 - (256 % bound)
            CharArray(safeLen) {
                var value: Int
                do {
                    val sample = secureRandomBytes(1)
                    value = sample[0].toInt() and 0xFF
                    sample[0] = 0
                } while (value >= limit)
                pool[value % bound]
            }
        }
        val result = chars.concatToString()
        chars.fill('\u0000')
        return result
    }
}

/**
 * Compact recursive-descent arithmetic evaluator for the offline iOS Calculator.
 * Supports +, -, ×, ÷, %, parentheses, and decimals with zero eval/scripting engines.
 */
object SimpleCalculator {
    fun evaluate(expression: String): Double? {
        val normalized = expression
            .replace('×', '*')
            .replace('÷', '/')
            .replace('−', '-')
            .replace(" ", "")
        if (normalized.isEmpty()) return null
        return runCatching {
            val parser = Parser(normalized)
            val value = parser.parseExpression()
            if (parser.pos != parser.src.length || value.isNaN() || value.isInfinite()) null else value
        }.getOrNull()
    }

    private class Parser(val src: String) {
        var pos = 0

        fun parseExpression(): Double {
            var x = parseTerm()
            while (pos < src.length) {
                x = when (src[pos]) {
                    '+' -> { pos++; x + parseTerm() }
                    '-' -> { pos++; x - parseTerm() }
                    else -> break
                }
            }
            return x
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (pos < src.length) {
                x = when (src[pos]) {
                    '*' -> { pos++; x * parseFactor() }
                    '/' -> {
                        pos++
                        val d = parseFactor()
                        if (d == 0.0) error("div0")
                        x / d
                    }
                    '%' -> { pos++; x / 100.0 }
                    else -> break
                }
            }
            return x
        }

        private fun parseFactor(): Double {
            if (pos < src.length && src[pos] == '+') { pos++; return parseFactor() }
            if (pos < src.length && src[pos] == '-') { pos++; return -parseFactor() }
            if (pos < src.length && src[pos] == '(') {
                pos++
                val v = parseExpression()
                if (pos < src.length && src[pos] == ')') pos++
                return v
            }
            val start = pos
            while (pos < src.length && (src[pos].isDigit() || src[pos] == '.')) pos++
            if (start == pos) error("num")
            return src.substring(start, pos).toDouble()
        }
    }
}

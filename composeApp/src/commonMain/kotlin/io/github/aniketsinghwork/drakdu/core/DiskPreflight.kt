package io.github.aniketsinghwork.drakdu.core

import kotlin.math.ceil
import kotlin.math.roundToLong

sealed interface PreflightResult {
    data class Allowed(
        val requiredBytes: Long,
        val freeBytes: Long,
    ) : PreflightResult

    data class InsufficientSpace(
        val requiredBytes: Long,
        val freeBytes: Long,
        val shortfallBytes: Long,
    ) : PreflightResult
}

/**
 * Enforces the storage rule: require 2.5x total input bytes + 200 MB safety buffer.
 */
object DiskPreflight {
    const val MULTIPLIER: Double = 2.5
    const val SAFETY_BUFFER_BYTES: Long = 200L * 1024L * 1024L

    fun requiredBytes(inputSizesBytes: List<Long>): Long {
        var total = 0L
        for (size in inputSizesBytes) {
            val safeSize = size.coerceAtLeast(0L)
            if (Long.MAX_VALUE - total < safeSize) {
                return Long.MAX_VALUE
            }
            total += safeSize
        }
        val multiplied = ceil(total.toDouble() * MULTIPLIER).let { value ->
            if (value >= (Long.MAX_VALUE - SAFETY_BUFFER_BYTES).toDouble()) {
                return Long.MAX_VALUE
            }
            value.toLong()
        }
        return multiplied + SAFETY_BUFFER_BYTES
    }

    fun check(inputSizesBytes: List<Long>, freeBytes: Long): PreflightResult {
        val required = requiredBytes(inputSizesBytes)
        val safeFree = freeBytes.coerceAtLeast(0L)
        return if (safeFree >= required) {
            PreflightResult.Allowed(requiredBytes = required, freeBytes = safeFree)
        } else {
            PreflightResult.InsufficientSpace(
                requiredBytes = required,
                freeBytes = safeFree,
                shortfallBytes = (required - safeFree).coerceAtLeast(0L),
            )
        }
    }

    fun formatBytes(bytes: Long): String {
        val safe = bytes.coerceAtLeast(0L)
        return when {
            safe < 1024L -> "$safe B"
            safe < 1024L * 1024L -> formatOneDecimal(safe / 1024.0) + " KB"
            safe < 1024L * 1024L * 1024L -> formatOneDecimal(safe / (1024.0 * 1024.0)) + " MB"
            else -> formatOneDecimal(safe / (1024.0 * 1024.0 * 1024.0)) + " GB"
        }
    }

    private fun formatOneDecimal(value: Double): String {
        val tenths = (value * 10.0).roundToLong()
        val whole = tenths / 10L
        val frac = (tenths % 10L).let { if (it < 0) -it else it }
        return if (frac == 0L) "$whole" else "$whole.$frac"
    }
}

package io.github.aniketsinghwork.drakdu.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.posix.arc4random_buf

@OptIn(ExperimentalForeignApi::class)
actual fun secureRandomBytes(count: Int): ByteArray {
    require(count >= 0) { "count must be non-negative" }
    val out = ByteArray(count)
    if (count > 0) {
        out.usePinned { pinned ->
            arc4random_buf(pinned.addressOf(0), count.toULong())
        }
    }
    return out
}

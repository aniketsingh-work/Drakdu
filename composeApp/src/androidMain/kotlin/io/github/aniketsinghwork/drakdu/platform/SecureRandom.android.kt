package io.github.aniketsinghwork.drakdu.platform

import java.security.SecureRandom

private val csprng = SecureRandom()

actual fun secureRandomBytes(count: Int): ByteArray {
    require(count >= 0) { "count must be non-negative" }
    val out = ByteArray(count)
    if (count > 0) csprng.nextBytes(out)
    return out
}

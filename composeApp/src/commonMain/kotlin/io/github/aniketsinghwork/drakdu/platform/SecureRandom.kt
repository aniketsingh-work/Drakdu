package io.github.aniketsinghwork.drakdu.platform

/**
 * Cryptographically strong random bytes backed by the OS CSPRNG
 * (`java.security.SecureRandom` on Android/Desktop, `arc4random_buf` on iOS).
 */
expect fun secureRandomBytes(count: Int): ByteArray

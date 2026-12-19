package io.github.aniketsinghwork.drakdu.core

import kotlin.test.Test
import kotlin.test.assertEquals

class Sha256Test {
    @Test
    fun matchesStandardFipsVectors() {
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            Sha256.digestHex(ByteArray(0)),
        )
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            Sha256.digestHex("abc".encodeToByteArray()),
        )
        assertEquals(
            "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824",
            Sha256.digestHex("hello".encodeToByteArray()),
        )
    }

    @Test
    fun streamingChunksMatchSingleShot() {
        val sample = "Drakdu offline-first calm sanctuary pack verification payload 1234567890!".repeat(10)
            .encodeToByteArray()
        val sha = Sha256()
        var i = 0
        while (i < sample.size) {
            val end = (i + 17).coerceAtMost(sample.size)
            sha.update(sample, i, end - i)
            i = end
        }
        assertEquals(Sha256.digestHex(sample), sha.digestHex())
    }
}

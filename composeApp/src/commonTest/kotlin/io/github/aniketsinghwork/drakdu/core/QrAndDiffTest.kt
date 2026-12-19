package io.github.aniketsinghwork.drakdu.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class QrAndDiffTest {
    @Test
    fun encodesValidQrMatrixWithFinderPatterns() {
        val m = QrEncoder.encode("https://example.com")
        assertNotNull(m)
        assertEquals(25, m.size) // Version 2 (25x25) for 19-byte URL
        // Top-left finder corners are dark
        assertTrue(m.get(0, 0))
        assertTrue(m.get(0, 6))
        assertTrue(m.get(6, 0))
        assertTrue(m.get(6, 6))
        assertTrue(m.get(3, 3))
        // Empty and overly long return null
        assertNull(QrEncoder.encode(""))
        assertNull(QrEncoder.encode("a".repeat(200)))
    }

    @Test
    fun wifiPayloadEscapesDelimiters() {
        assertEquals("WIFI:T:WPA;S:Camp\\:Net;P:pass\\;123;;", QrEncoder.wifiPayload("Camp:Net", "pass;123"))
    }

    @Test
    fun textDiffDetectsAddedAndRemovedLines() {
        val diff = TextDiff.compare("alpha\nbeta\ngamma", "alpha\nbeta2\ngamma\ndelta")
        assertTrue(diff.any { it.kind == DiffKind.REMOVED && it.text == "beta" })
        assertTrue(diff.any { it.kind == DiffKind.ADDED && it.text == "beta2" })
        assertTrue(diff.any { it.kind == DiffKind.ADDED && it.text == "delta" })
        assertTrue(TextDiff.compare("same", "same").all { it.kind == DiffKind.SAME })
    }
}

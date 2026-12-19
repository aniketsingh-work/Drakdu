package io.github.aniketsinghwork.drakdu.core

import kotlin.math.abs
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TextUtilitiesTest {
    @Test
    fun analyzesStatsAndCases() {
        val stats = TextUtilities.analyze("Hello calm world.\nSecond line here")
        assertEquals(6, stats.words)
        assertEquals(2, stats.lines)
        assertTrue(stats.readMinutes >= 1)

        assertEquals("Hello World", TextUtilities.toTitleCase("hELLo woRLD"))
        assertEquals("First sentence. Second one!", TextUtilities.toSentenceCase("FIRST SENTENCE. second one!"))
    }

    @Test
    fun roundTripsBase64AndUrl() {
        val sample = "Drakdu offline? 100% calm & private!"
        val b64 = TextUtilities.base64Encode(sample)
        assertEquals(sample, TextUtilities.base64Decode(b64))
        assertNull(TextUtilities.base64Decode("!!!"))

        val url = TextUtilities.urlEncode(sample)
        assertEquals(sample, TextUtilities.urlDecode(url))
    }

    @Test
    fun formatsAndMinifiesJson() {
        val raw = """{"a":1,"b":[2,3]}"""
        val pretty = TextUtilities.prettyJson(raw)
        assertTrue(pretty.contains("\n"))
        assertEquals(raw, TextUtilities.minifyJson(pretty))
    }

    @Test
    fun generatesPasswordAndEvaluatesCalculator() {
        val pw = TextUtilities.generatePassword(20, includeNumbers = true, includeSymbols = true, random = Random(42))
        assertEquals(20, pw.length)
        val csprngA = TextUtilities.generatePassword(24, includeNumbers = true, includeSymbols = true)
        val csprngB = TextUtilities.generatePassword(24, includeNumbers = true, includeSymbols = true)
        assertEquals(24, csprngA.length)
        assertEquals(24, csprngB.length)
        assertTrue(csprngA != csprngB)

        assertTrue(abs((SimpleCalculator.evaluate("(2+3)×4−6÷2") ?: 0.0) - 17.0) < 1e-6)
        assertNotNull(SimpleCalculator.evaluate("12.5*2"))
        assertNull(SimpleCalculator.evaluate("5/0"))
    }
}

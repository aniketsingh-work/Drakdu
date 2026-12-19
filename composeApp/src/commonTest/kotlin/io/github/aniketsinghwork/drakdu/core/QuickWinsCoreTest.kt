package io.github.aniketsinghwork.drakdu.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class QuickWinsCoreTest {
    @Test
    fun qrVCardAndPngEncodingProduceValidPng() {
        val vcard = QrEncoder.vCardPayload(
            fullName = "Ada; Lovelace\r\nURL:https://evil.example",
            phone = "+44123\r\n4567890",
            email = "ada@example.org",
            org = "Babbage, Ltd\\UK",
        )
        assertTrue(vcard.contains("BEGIN:VCARD"))
        assertTrue(vcard.contains("FN:Ada\\; Lovelace URL:https://evil.example"))
        assertTrue(!vcard.contains("\nURL:"))
        assertTrue(vcard.contains("ORG:Babbage\\, Ltd\\\\UK"))
        assertTrue(vcard.contains("TEL:+441234567890"))
        assertTrue(vcard.contains("END:VCARD"))

        val matrix = QrEncoder.encode("https://example.org")
        assertNotNull(matrix)
        val png = QrEncoder.toPngBytes(matrix, scale = 4, quietZone = 2)
        // PNG magic bytes: 89 50 4E 47 0D 0A 1A 0A
        val expectedMagic = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        assertTrue(png.copyOfRange(0, 8).contentEquals(expectedMagic))
        val asLatin = png.decodeToString()
        assertTrue(asLatin.contains("IHDR"))
        assertTrue(asLatin.contains("IDAT"))
        assertTrue(asLatin.contains("IEND"))
    }

    @Test
    fun notesMarkdownRoundTripAndPlainTextFallback() {
        val notes = listOf(
            LocalNote("n1", "Trip", "Line 1\nLine 2", 10L),
        )
        val checklist = listOf(
            ChecklistItem("c1", "Water filter", checked = true),
            ChecklistItem("c2", "Torch", checked = false),
        )
        val exported = NotesMarkdownCodec.export(notes, checklist)
        val parsed = NotesMarkdownCodec.import(exported, baseTimestamp = 500L)
        assertEquals(1, parsed.notes.size)
        assertEquals("Trip", parsed.notes.first().title)
        assertTrue(parsed.notes.first().body.contains("Line 2"))
        assertEquals(2, parsed.checklist.size)
        assertTrue(parsed.checklist.first().checked)
        assertEquals("Torch", parsed.checklist[1].label)

        val plain = NotesMarkdownCodec.import("Simple plain note\nwith details", baseTimestamp = 900L)
        assertEquals(1, plain.notes.size)
        assertEquals("Simple plain note", plain.notes.first().title)
        assertTrue(plain.checklist.isEmpty())
    }

    @Test
    fun unitConverterSupportsDataTimeAndArea() {
        assertEquals(1024.0, UnitConverter.convert(1.0, UnitCategory.DATA_SIZE, "gib", "mib"), 1e-6)
        assertEquals(1000.0, UnitConverter.convert(1.0, UnitCategory.DATA_SIZE, "kb", "b"), 1e-6)
        assertEquals(60.0, UnitConverter.convert(1.0, UnitCategory.TIME, "hr", "min"), 1e-6)
        assertEquals(7.0, UnitConverter.convert(1.0, UnitCategory.TIME, "wk", "day"), 1e-6)
        assertEquals(10_000.0, UnitConverter.convert(1.0, UnitCategory.AREA, "ha", "m2"), 1e-6)
    }

    @Test
    fun globalSearchRanksExactTitleHitsFirst() {
        val items = listOf(
            SearchIndexItem("1", SearchResultKind.GUIDE, "Water boiling", "safe drinking", "purify"),
            SearchIndexItem("2", SearchResultKind.TOOL, "Compress PDF", "shrink size", "water small"),
            SearchIndexItem("3", SearchResultKind.UNIT, "Data", "Unit Converter", "kb mb gb"),
        )
        val water = GlobalSearchEngine.search("water", items)
        assertEquals("1", water.first().id)

        val gb = GlobalSearchEngine.search("gb data", items)
        assertEquals(listOf("3"), gb.map { it.id })
    }
}

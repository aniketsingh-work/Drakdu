package io.github.aniketsinghwork.drakdu.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class KnowledgeLibraryTest {
    @Test
    fun searchMatchesTitlesAndBodyTokens() {
        val water = KnowledgeLibrary.search("solar plastic")
        assertTrue(water.any { it.id == "solar-still" })

        val bleed = KnowledgeLibrary.search("tourniquet")
        assertEquals(listOf("severe-bleeding"), bleed.map { it.id })

        val sos = KnowledgeLibrary.search("morse whistle")
        assertEquals(listOf("sos-signals"), sos.map { it.id })
    }

    @Test
    fun allArticlesIncludesImportedContent() {
        val extra = KnowledgeArticle(
            id = "custom-guide",
            kicker = "PACK",
            title = "Radio frequencies",
            category = "signals",
            summary = "Emergency simplex channels.",
            isBuiltIn = false,
        )
        val merged = KnowledgeLibrary.allArticles(listOf(extra))
        assertEquals(KnowledgeLibrary.builtInArticles.size + 1, merged.size)
        assertEquals("Radio frequencies", KnowledgeLibrary.findById("custom-guide", listOf(extra)).title)
    }
}

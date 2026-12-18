package io.github.aniketsinghwork.drakdu.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PageRangeParserTest {
    @Test
    fun parsesMixedRangesAndSingles() {
        val groups = PageRangeParser.parseGroups("1-3, 5, 8-9", pageCount = 10).getOrThrow()
        assertEquals(listOf(listOf(1, 2, 3), listOf(5), listOf(8, 9)), groups)
    }

    @Test
    fun mergesAndDeduplicatesPagesInOrder() {
        val merged = PageRangeParser.parseMergedSelection("2-4, 3, 1", pageCount = 5).getOrThrow()
        assertEquals(listOf(2, 3, 4, 1), merged)
    }

    @Test
    fun buildsEveryPageGroups() {
        assertEquals(listOf(listOf(1), listOf(2), listOf(3)), PageRangeParser.everyPageGroups(3))
    }

    @Test
    fun rejectsInvalidSpecs() {
        assertTrue(PageRangeParser.parseGroups("", 5).isFailure)
        assertTrue(PageRangeParser.parseGroups("0-2", 5).isFailure)
        assertTrue(PageRangeParser.parseGroups("4-2", 5).isFailure)
        assertTrue(PageRangeParser.parseGroups("1, 9", 5).isFailure)
        assertTrue(PageRangeParser.parseGroups("1,,3", 5).isFailure)
        assertTrue(PageRangeParser.parseGroups("abc", 5).isFailure)
    }
}

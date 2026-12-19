package io.github.aniketsinghwork.drakdu.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ModuleCatalogTest {
    @Test
    fun allFilterReturnsFullCatalog() {
        assertEquals(ModuleCatalog.entries.size, ModuleCatalog.filterBy(ModuleFilter.ALL).size)
    }

    @Test
    fun specificFiltersReturnOnlyMatchingModules() {
        val knowledge = ModuleCatalog.filterBy(ModuleFilter.KNOWLEDGE)
        assertTrue(knowledge.isNotEmpty())
        assertTrue(knowledge.all { it.filter == ModuleFilter.KNOWLEDGE })

        val ai = ModuleCatalog.filterBy(ModuleFilter.AI)
        assertTrue(ai.isNotEmpty())
        assertTrue(ai.all { it.filter == ModuleFilter.AI })

        val network = ModuleCatalog.filterBy(ModuleFilter.NETWORK)
        assertTrue(network.isNotEmpty())
        assertTrue(network.all { it.filter == ModuleFilter.NETWORK })
    }

    @Test
    fun formatCompactSizeFormatsGbAndMb() {
        assertEquals("14.2 GB", ModuleCatalog.formatCompactSize((14.2 * 1024 * 1024 * 1024).toLong()))
        assertEquals("420 MB", ModuleCatalog.formatCompactSize(420L * 1024L * 1024L))
        assertEquals("1 MB", ModuleCatalog.formatCompactSize(10L))
    }
}

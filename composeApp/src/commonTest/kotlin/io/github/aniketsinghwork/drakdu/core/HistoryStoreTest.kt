package io.github.aniketsinghwork.drakdu.core

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private class FakeKeyValueStore : KeyValueStore {
    private val map = mutableMapOf<String, Any>()
    override fun getBoolean(key: String, default: Boolean): Boolean = map[key] as? Boolean ?: default
    override fun putBoolean(key: String, value: Boolean) { map[key] = value }
    override fun getString(key: String, default: String): String = map[key] as? String ?: default
    override fun putString(key: String, value: String) { map[key] = value }
    override fun remove(key: String) { map.remove(key) }
}

class HistoryStoreTest {
    @Test
    fun defaultsOffAndRecordsNothingWhenDisabled() {
        val store = HistoryStore(FakeKeyValueStore())
        assertFalse(store.isEnabled)
        store.record("/secret/path/invoice.pdf", "compress", 1000L)
        assertTrue(store.list().isEmpty())
    }

    @Test
    fun sanitizesPathsCapsAt20AndWipesOnDisable() {
        val store = HistoryStore(FakeKeyValueStore())
        store.isEnabled = true

        store.record("C:\\Users\\Alice\\Docs\\tax_2026.pdf", "lock", 100L)
        assertEquals("tax_2026.pdf", store.list().single().fileName)

        repeat(25) { idx ->
            store.record("/tmp/file_$idx.pdf", "merge", 1000L + idx)
        }
        assertEquals(HistoryStore.MAX_ENTRIES, store.list().size)
        assertEquals("file_24.pdf", store.list().first().fileName)

        store.isEnabled = false
        assertTrue(store.list().isEmpty())

        store.isEnabled = true
        assertTrue(store.list().isEmpty())
    }
}

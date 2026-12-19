package io.github.aniketsinghwork.drakdu.core

import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class UtilitiesTest {
    @Test
    fun convertsLengthWeightTempAndVolume() {
        assertTrue(abs(UnitConverter.convert(1.0, UnitCategory.LENGTH, "km", "m") - 1000.0) < 1e-6)
        assertTrue(abs(UnitConverter.convert(1.0, UnitCategory.LENGTH, "mi", "km") - 1.609344) < 1e-6)
        assertTrue(abs(UnitConverter.convert(1.0, UnitCategory.WEIGHT, "kg", "lb") - 2.20462262) < 1e-4)
        assertTrue(abs(UnitConverter.convert(100.0, UnitCategory.TEMPERATURE, "c", "f") - 212.0) < 1e-6)
        assertTrue(abs(UnitConverter.convert(0.0, UnitCategory.TEMPERATURE, "c", "k") - 273.15) < 1e-6)
        assertTrue(abs(UnitConverter.convert(1.0, UnitCategory.VOLUME, "gal", "l") - 3.785411784) < 1e-6)
        assertEquals("1000", UnitConverter.formatValue(1000.0))
        assertEquals("2.5", UnitConverter.formatValue(2.5000))
    }

    @Test
    fun persistsNotesAndChecklist() {
        val store = object : KeyValueStore {
            private val b = mutableMapOf<String, Boolean>()
            private val s = mutableMapOf<String, String>()
            override fun getBoolean(key: String, default: Boolean): Boolean = b[key] ?: default
            override fun putBoolean(key: String, value: Boolean) { b[key] = value }
            override fun getString(key: String, default: String): String = s[key] ?: default
            override fun putString(key: String, value: String) { s[key] = value }
            override fun remove(key: String) { b.remove(key); s.remove(key) }
        }
        val notesStore = NotesAndChecklistStore(store)
        assertTrue(notesStore.loadNotes().isEmpty())
        assertTrue(notesStore.loadChecklist().isNotEmpty())

        val note = LocalNote("n1", "Water", "Boil 1 min", 100L)
        notesStore.saveNotes(listOf(note))
        assertEquals(listOf(note), notesStore.loadNotes())

        val updated = notesStore.loadChecklist().mapIndexed { i, it ->
            if (i == 0) it.copy(checked = true) else it
        }
        notesStore.saveChecklist(updated)
        assertTrue(notesStore.loadChecklist().first().checked)
    }
}

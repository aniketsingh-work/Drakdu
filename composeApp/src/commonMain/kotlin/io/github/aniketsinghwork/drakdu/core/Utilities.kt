package io.github.aniketsinghwork.drakdu.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.abs
import kotlin.math.roundToLong

// --- Offline Notes & Checklists ---

@Serializable
data class LocalNote(
    val id: String,
    val title: String,
    val body: String,
    val updatedAtEpochMillis: Long,
)

@Serializable
data class ChecklistItem(
    val id: String,
    val label: String,
    val checked: Boolean = false,
)

class NotesAndChecklistStore(
    private val store: KeyValueStore,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun loadNotes(): List<LocalNote> {
        val raw = store.getString(KEY_NOTES, "")
        if (raw.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<LocalNote>>(raw) }.getOrDefault(emptyList())
    }

    fun saveNotes(notes: List<LocalNote>) {
        store.putString(KEY_NOTES, json.encodeToString(notes))
    }

    fun loadChecklist(): List<ChecklistItem> {
        val raw = store.getString(KEY_CHECKLIST, "")
        if (raw.isBlank()) return defaultChecklist()
        return runCatching { json.decodeFromString<List<ChecklistItem>>(raw) }
            .getOrDefault(defaultChecklist())
    }

    fun saveChecklist(items: List<ChecklistItem>) {
        store.putString(KEY_CHECKLIST, json.encodeToString(items))
    }

    companion object {
        private const val KEY_NOTES = "local_notes_v1"
        private const val KEY_CHECKLIST = "local_checklist_v1"

        fun defaultChecklist(): List<ChecklistItem> = listOf(
            ChecklistItem("chk-water", "Drinking water (3 L / person / day)"),
            ChecklistItem("chk-food", "Non-perishable food (3-day supply)"),
            ChecklistItem("chk-light", "Flashlight + spare batteries"),
            ChecklistItem("chk-aid", "First-aid kit + essential medications"),
            ChecklistItem("chk-power", "Power bank charged"),
            ChecklistItem("chk-docs", "Copies of IDs & contacts offline"),
            ChecklistItem("chk-radio", "Battery or hand-crank radio"),
        )
    }
}

// --- Markdown / TXT Export & Import for Notes & Checklist ---

data class ImportedNotesBundle(
    val notes: List<LocalNote>,
    val checklist: List<ChecklistItem>,
)

object NotesMarkdownCodec {
    fun export(notes: List<LocalNote>, checklist: List<ChecklistItem>): String = buildString {
        append("# Drakdu Notes\n")
        if (notes.isNotEmpty()) {
            append("\n## Notes\n")
            notes.forEach { note ->
                val title = note.title.trim().ifBlank { "Untitled" }
                append("\n### ").append(title).append('\n')
                if (note.body.isNotBlank()) {
                    append(note.body.trimEnd()).append('\n')
                }
            }
        }
        if (checklist.isNotEmpty()) {
            append("\n## Checklist\n\n")
            checklist.forEach { item ->
                val mark = if (item.checked) "x" else " "
                append("- [").append(mark).append("] ").append(item.label.trim()).append('\n')
            }
        }
    }

    fun import(raw: String, baseTimestamp: Long): ImportedNotesBundle {
        val normalized = raw.replace("\r\n", "\n").replace("\r", "\n")
        if (normalized.isBlank()) return ImportedNotesBundle(emptyList(), emptyList())

        val notes = mutableListOf<LocalNote>()
        val checklist = mutableListOf<ChecklistItem>()
        var inChecklist = false
        var currentNoteTitle: String? = null
        val currentNoteBody = mutableListOf<String>()
        var seq = 0

        fun flushNote() {
            val title = currentNoteTitle ?: return
            val body = currentNoteBody.joinToString("\n").trim()
            if (title.isNotBlank() || body.isNotBlank()) {
                notes.add(
                    LocalNote(
                        id = "imp-note-$baseTimestamp-${seq++}",
                        title = title.ifBlank { body.lineSequence().firstOrNull()?.take(48).orEmpty() },
                        body = body,
                        updatedAtEpochMillis = baseTimestamp + seq,
                    ),
                )
            }
            currentNoteTitle = null
            currentNoteBody.clear()
        }

        val lines = normalized.lines()
        val hasStructuredHeaders = lines.any { it.startsWith("### ") || it.startsWith("## ") || it.startsWith("- [") }
        if (!hasStructuredHeaders) {
            val trimmed = normalized.trim()
            val firstLine = trimmed.lineSequence().firstOrNull().orEmpty().take(64)
            return ImportedNotesBundle(
                notes = listOf(
                    LocalNote(
                        id = "imp-note-$baseTimestamp-0",
                        title = firstLine.ifBlank { "Imported note" },
                        body = trimmed,
                        updatedAtEpochMillis = baseTimestamp,
                    ),
                ),
                checklist = emptyList(),
            )
        }

        for (line in lines) {
            val trimmed = line.trim()
            when {
                trimmed.equals("# Drakdu Notes", ignoreCase = true) -> Unit
                trimmed.equals("## Checklist", ignoreCase = true) -> {
                    flushNote()
                    inChecklist = true
                }
                trimmed.equals("## Notes", ignoreCase = true) -> {
                    flushNote()
                    inChecklist = false
                }
                trimmed.startsWith("### ") -> {
                    flushNote()
                    inChecklist = false
                    currentNoteTitle = trimmed.removePrefix("### ").trim()
                }
                inChecklist && (trimmed.startsWith("- [x] ", true) || trimmed.startsWith("- [ ] ")) -> {
                    val checked = trimmed.startsWith("- [x] ", ignoreCase = true)
                    val label = trimmed.substring(6).trim()
                    if (label.isNotBlank()) {
                        checklist.add(ChecklistItem("imp-chk-$baseTimestamp-${seq++}", label, checked))
                    }
                }
                currentNoteTitle == null && (trimmed.startsWith("- [x] ", true) || trimmed.startsWith("- [ ] ")) -> {
                    val checked = trimmed.startsWith("- [x] ", ignoreCase = true)
                    val label = trimmed.substring(6).trim()
                    if (label.isNotBlank()) {
                        checklist.add(ChecklistItem("imp-chk-$baseTimestamp-${seq++}", label, checked))
                    }
                }
                currentNoteTitle != null -> {
                    currentNoteBody.add(line)
                }
            }
        }
        flushNote()
        return ImportedNotesBundle(notes, checklist)
    }
}

// --- Offline Unit Converter ---

enum class UnitCategory {
    LENGTH,
    WEIGHT,
    TEMPERATURE,
    VOLUME,
    SPEED,
    DATA_SIZE,
    TIME,
    AREA,
}

data class UnitDef(
    val id: String,
    val label: String,
    val factorToBase: Double,
)

object UnitConverter {
    val unitsByCategory: Map<UnitCategory, List<UnitDef>> = mapOf(
        UnitCategory.LENGTH to listOf(
            UnitDef("m", "m", 1.0),
            UnitDef("km", "km", 1000.0),
            UnitDef("cm", "cm", 0.01),
            UnitDef("ft", "ft", 0.3048),
            UnitDef("in", "in", 0.0254),
            UnitDef("mi", "mi", 1609.344),
        ),
        UnitCategory.WEIGHT to listOf(
            UnitDef("kg", "kg", 1.0),
            UnitDef("g", "g", 0.001),
            UnitDef("lb", "lb", 0.45359237),
            UnitDef("oz", "oz", 0.028349523125),
        ),
        UnitCategory.TEMPERATURE to listOf(
            UnitDef("c", "°C", 1.0),
            UnitDef("f", "°F", 1.0),
            UnitDef("k", "K", 1.0),
        ),
        UnitCategory.VOLUME to listOf(
            UnitDef("l", "L", 1.0),
            UnitDef("ml", "mL", 0.001),
            UnitDef("gal", "gal (US)", 3.785411784),
            UnitDef("floz", "fl oz", 0.0295735295625),
        ),
        UnitCategory.SPEED to listOf(
            UnitDef("kmh", "km/h", 1.0 / 3.6),
            UnitDef("mph", "mph", 0.44704),
            UnitDef("ms", "m/s", 1.0),
            UnitDef("kn", "knots", 0.5144444444),
        ),
        UnitCategory.DATA_SIZE to listOf(
            UnitDef("b", "B", 1.0),
            UnitDef("kb", "KB", 1000.0),
            UnitDef("mb", "MB", 1_000_000.0),
            UnitDef("gb", "GB", 1_000_000_000.0),
            UnitDef("tb", "TB", 1_000_000_000_000.0),
            UnitDef("kib", "KiB", 1024.0),
            UnitDef("mib", "MiB", 1024.0 * 1024.0),
            UnitDef("gib", "GiB", 1024.0 * 1024.0 * 1024.0),
        ),
        UnitCategory.TIME to listOf(
            UnitDef("ms", "ms", 0.001),
            UnitDef("s", "sec", 1.0),
            UnitDef("min", "min", 60.0),
            UnitDef("hr", "hr", 3600.0),
            UnitDef("day", "day", 86400.0),
            UnitDef("wk", "week", 604800.0),
        ),
        UnitCategory.AREA to listOf(
            UnitDef("mm2", "mm²", 1e-6),
            UnitDef("cm2", "cm²", 1e-4),
            UnitDef("m2", "m²", 1.0),
            UnitDef("km2", "km²", 1_000_000.0),
            UnitDef("in2", "in²", 0.00064516),
            UnitDef("ft2", "ft²", 0.09290304),
            UnitDef("acre", "acre", 4046.8564224),
            UnitDef("ha", "ha", 10_000.0),
        ),
    )

    fun units(category: UnitCategory): List<UnitDef> = unitsByCategory[category].orEmpty()

    fun convert(value: Double, category: UnitCategory, fromId: String, toId: String): Double {
        if (fromId == toId) return value
        if (category == UnitCategory.TEMPERATURE) {
            val celsius = when (fromId) {
                "f" -> (value - 32.0) * 5.0 / 9.0
                "k" -> value - 273.15
                else -> value
            }
            return when (toId) {
                "f" -> celsius * 9.0 / 5.0 + 32.0
                "k" -> celsius + 273.15
                else -> celsius
            }
        }
        val list = units(category)
        val from = list.firstOrNull { it.id == fromId } ?: return value
        val to = list.firstOrNull { it.id == toId } ?: return value
        return (value * from.factorToBase) / to.factorToBase
    }

    fun formatValue(value: Double): String {
        if (value.isNaN() || value.isInfinite()) return "—"
        if (abs(value) < 1e-9) return "0"
        val rounded = (value * 10000.0).roundToLong() / 10000.0
        val str = rounded.toString()
        return if (str.endsWith(".0")) str.dropLast(2) else str.trimEnd('0').trimEnd('.')
    }
}

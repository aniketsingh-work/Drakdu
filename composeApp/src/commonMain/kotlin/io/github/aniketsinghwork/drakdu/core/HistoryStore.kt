package io.github.aniketsinghwork.drakdu.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/**
 * Zero-trace recent item. Deliberately omits paths, hashes, file sizes, and contents.
 */
@Serializable
data class HistoryEntry(
    val fileName: String,
    val toolId: String,
    val completedAtEpochMillis: Long,
)

interface KeyValueStore {
    fun getBoolean(key: String, default: Boolean): Boolean
    fun putBoolean(key: String, value: Boolean)
    fun getString(key: String, default: String): String
    fun putString(key: String, value: String)
    fun remove(key: String)
}

/**
 * History is strictly OFF by default. When enabled by the user, only bare filenames,
 * tool identifiers, and timestamps are stored locally (capped at 20 entries).
 */
class HistoryStore(
    private val store: KeyValueStore,
) {
    private val json = Json { ignoreUnknownKeys = true }

    var isEnabled: Boolean
        get() = store.getBoolean(KEY_ENABLED, false)
        set(value) {
            store.putBoolean(KEY_ENABLED, value)
            if (!value) {
                clear()
            }
        }

    fun list(): List<HistoryEntry> {
        if (!isEnabled) return emptyList()
        val raw = store.getString(KEY_ENTRIES, "")
        if (raw.isBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<HistoryEntry>>(raw).take(MAX_ENTRIES)
        }.getOrElse { emptyList() }
    }

    fun record(fileName: String, toolId: String, completedAtEpochMillis: Long) {
        if (!isEnabled) return
        val bareName = sanitizeFileName(fileName)
        if (bareName.isBlank()) return
        val updated = buildList {
            add(HistoryEntry(bareName, toolId, completedAtEpochMillis))
            addAll(list())
        }.take(MAX_ENTRIES)
        store.putString(KEY_ENTRIES, json.encodeToString(updated))
    }

    fun clear() {
        store.remove(KEY_ENTRIES)
    }

    companion object {
        const val MAX_ENTRIES = 20
        private const val KEY_ENABLED = "history_enabled"
        private const val KEY_ENTRIES = "history_entries_json"

        fun sanitizeFileName(raw: String): String {
            val noSlash = raw.substringAfterLast('/').substringAfterLast('\\')
            return noSlash.trim().take(120)
        }
    }
}

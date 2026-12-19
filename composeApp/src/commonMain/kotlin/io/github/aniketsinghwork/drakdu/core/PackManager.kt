package io.github.aniketsinghwork.drakdu.core

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class PackBundle(
    val schemaVersion: Int = 1,
    val id: String,
    val title: String,
    val category: String = "knowledge",
    val version: String = "1.0.0",
    val license: String = "CC-BY-SA-4.0",
    val sha256: String = "",
    val sizeBytes: Long = 0L,
    val articles: List<KnowledgeArticle> = emptyList(),
)

@Serializable
data class InstalledPackRecord(
    val id: String,
    val title: String,
    val category: String,
    val version: String,
    val license: String,
    val sha256: String,
    val sizeBytes: Long,
    val articleCount: Int,
    val installedAtEpochMillis: Long,
)

sealed interface PackImportResult {
    data class Installed(val record: InstalledPackRecord) : PackImportResult
    data class InvalidFormat(val reason: String) : PackImportResult
    data class UnsupportedSchema(val schemaVersion: Int) : PackImportResult
    data class UnsafeId(val id: String) : PackImportResult
    data class SizeMismatch(val expectedBytes: Long, val actualBytes: Long) : PackImportResult
    data class ChecksumMismatch(val expectedSha256: String, val actualSha256: String) : PackImportResult
}

/**
 * Local Offline Pack Manager v1.
 * Imports and verifies `.pack` / `.json` knowledge packs completely offline
 * (zero internet permission), checking schema, safe ID, optional byte size,
 * and SHA-256 digest of the canonical payload before installing into local storage.
 */
class PackManager(
    private val store: KeyValueStore,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun listInstalled(): List<InstalledPackRecord> {
        val raw = store.getString(KEY_REGISTRY, "")
        if (raw.isBlank()) return emptyList()
        return runCatching {
            json.decodeFromString<List<InstalledPackRecord>>(raw)
        }.getOrDefault(emptyList())
    }

    fun isInstalled(packId: String): Boolean = listInstalled().any { it.id == packId }

    fun loadImportedArticles(): List<KnowledgeArticle> {
        val records = listInstalled()
        if (records.isEmpty()) return emptyList()
        return records.flatMap { rec ->
            val raw = store.getString(packPayloadKey(rec.id), "")
            if (raw.isBlank()) {
                emptyList()
            } else {
                runCatching {
                    json.decodeFromString<List<KnowledgeArticle>>(raw)
                }.getOrDefault(emptyList())
            }
        }
    }

    fun importPackJson(
        rawJson: String,
        installedAtEpochMillis: Long,
    ): PackImportResult {
        if (rawJson.isBlank()) {
            return PackImportResult.InvalidFormat("Empty file")
        }
        val bundle = runCatching {
            json.decodeFromString<PackBundle>(rawJson)
        }.getOrElse { ex ->
            return PackImportResult.InvalidFormat(ex.message ?: "Unreadable JSON")
        }

        if (bundle.schemaVersion != SUPPORTED_SCHEMA) {
            return PackImportResult.UnsupportedSchema(bundle.schemaVersion)
        }
        if (!SAFE_ID_REGEX.matches(bundle.id)) {
            return PackImportResult.UnsafeId(bundle.id)
        }
        if (bundle.title.isBlank()) {
            return PackImportResult.InvalidFormat("Missing pack title")
        }

        val articlesJson = json.encodeToString(bundle.articles)
        val payloadBytes = articlesJson.encodeToByteArray()

        if (bundle.sizeBytes > 0L && bundle.sizeBytes != payloadBytes.size.toLong()) {
            return PackImportResult.SizeMismatch(
                expectedBytes = bundle.sizeBytes,
                actualBytes = payloadBytes.size.toLong(),
            )
        }

        val computedSha = Sha256.digestHex(payloadBytes)
        if (bundle.sha256.isNotBlank() && !bundle.sha256.equals(computedSha, ignoreCase = true)) {
            return PackImportResult.ChecksumMismatch(
                expectedSha256 = bundle.sha256.lowercase(),
                actualSha256 = computedSha,
            )
        }

        val sanitizedArticles = bundle.articles.mapNotNull { article ->
            if (article.id.isBlank() || article.title.isBlank()) null
            else article.copy(isBuiltIn = false)
        }

        store.putString(packPayloadKey(bundle.id), json.encodeToString(sanitizedArticles))

        val record = InstalledPackRecord(
            id = bundle.id,
            title = bundle.title.trim(),
            category = bundle.category.trim().lowercase().ifBlank { "knowledge" },
            version = bundle.version.trim().ifBlank { "1.0.0" },
            license = bundle.license.trim().ifBlank { "Unspecified" },
            sha256 = computedSha,
            sizeBytes = payloadBytes.size.toLong(),
            articleCount = sanitizedArticles.size,
            installedAtEpochMillis = installedAtEpochMillis,
        )

        val updated = listInstalled().filterNot { it.id == record.id } + record
        store.putString(KEY_REGISTRY, json.encodeToString(updated))
        return PackImportResult.Installed(record)
    }

    fun uninstall(packId: String): Boolean {
        val current = listInstalled()
        val updated = current.filterNot { it.id == packId }
        if (updated.size == current.size) return false
        store.remove(packPayloadKey(packId))
        store.putString(KEY_REGISTRY, json.encodeToString(updated))
        return true
    }

    /**
     * Helper to verify an arbitrary byte payload against an expected SHA-256 hex digest.
     */
    fun verifySha256(bytes: ByteArray, expectedHex: String): Boolean {
        if (expectedHex.isBlank()) return false
        return Sha256.digestHex(bytes).equals(expectedHex.trim(), ignoreCase = true)
    }

    companion object {
        const val SUPPORTED_SCHEMA = 1
        private val SAFE_ID_REGEX = Regex("^[a-zA-Z0-9][a-zA-Z0-9._-]{0,63}$")
        private const val KEY_REGISTRY = "pack_registry_v1"
        private fun packPayloadKey(id: String): String = "pack_articles_$id"
    }
}

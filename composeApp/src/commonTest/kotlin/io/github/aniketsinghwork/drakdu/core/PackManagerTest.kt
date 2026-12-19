package io.github.aniketsinghwork.drakdu.core

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

private class InMemoryStore : KeyValueStore {
    private val bools = mutableMapOf<String, Boolean>()
    private val strings = mutableMapOf<String, String>()
    override fun getBoolean(key: String, default: Boolean): Boolean = bools[key] ?: default
    override fun putBoolean(key: String, value: Boolean) { bools[key] = value }
    override fun getString(key: String, default: String): String = strings[key] ?: default
    override fun putString(key: String, value: String) { strings[key] = value }
    override fun remove(key: String) { bools.remove(key); strings.remove(key) }
}

class PackManagerTest {
    private val json = Json { encodeDefaults = true }

    @Test
    fun importsVerifiedPackAndMergesArticles() {
        val store = InMemoryStore()
        val manager = PackManager(store)
        val articles = listOf(
            KnowledgeArticle(
                id = "hypothermia",
                kicker = "FIRST AID",
                title = "Hypothermia care",
                category = "medical",
                summary = "Warm core gently and remove wet clothing.",
                sections = listOf(ArticleSection("Steps", "Shelter from wind and insulate from ground.")),
                isBuiltIn = false,
            ),
        )
        val payloadBytes = json.encodeToString(articles).encodeToByteArray()
        val pack = PackBundle(
            schemaVersion = 1,
            id = "field-med-v1",
            title = "Field Medical Pack",
            version = "1.0.0",
            license = "CC-BY-SA-4.0",
            sha256 = Sha256.digestHex(payloadBytes),
            sizeBytes = payloadBytes.size.toLong(),
            articles = articles,
        )

        val res = manager.importPackJson(json.encodeToString(pack), 123456L)
        assertIs<PackImportResult.Installed>(res)
        assertEquals(1, manager.listInstalled().size)
        assertTrue(manager.isInstalled("field-med-v1"))
        assertEquals("Hypothermia care", manager.loadImportedArticles().single().title)

        // Uninstall removes both registry entry and articles
        assertTrue(manager.uninstall("field-med-v1"))
        assertTrue(manager.listInstalled().isEmpty())
        assertTrue(manager.loadImportedArticles().isEmpty())
    }

    @Test
    fun rejectsChecksumMismatchAndPathTraversal() {
        val store = InMemoryStore()
        val manager = PackManager(store)

        val badShaPack = PackBundle(
            schemaVersion = 1,
            id = "tampered",
            title = "Tampered",
            sha256 = "0".repeat(64),
            articles = listOf(KnowledgeArticle("a", "K", "T", "water", "S")),
        )
        assertIs<PackImportResult.ChecksumMismatch>(
            manager.importPackJson(json.encodeToString(badShaPack), 1L),
        )

        val traversalPack = PackBundle(
            schemaVersion = 1,
            id = "../escape",
            title = "Bad ID",
        )
        assertIs<PackImportResult.UnsafeId>(
            manager.importPackJson(json.encodeToString(traversalPack), 1L),
        )

        val badSchemaPack = PackBundle(
            schemaVersion = 99,
            id = "future-pack",
            title = "Future",
        )
        assertIs<PackImportResult.UnsupportedSchema>(
            manager.importPackJson(json.encodeToString(badSchemaPack), 1L),
        )

        val missingShaPack = PackBundle(
            schemaVersion = 1,
            id = "no-checksum",
            title = "No Checksum",
            sha256 = "",
            articles = listOf(KnowledgeArticle("a", "K", "T", "water", "S")),
        )
        assertIs<PackImportResult.MissingChecksum>(
            manager.importPackJson(json.encodeToString(missingShaPack), 1L),
        )
    }

    @Test
    fun storesPackPayloadInBlobStoreInsteadOfPreferences() {
        val prefs = InMemoryStore()
        val blobs = mutableMapOf<String, String>()
        val blobStore = object : PackBlobStore {
            override fun writePayload(packId: String, payloadJson: String) { blobs[packId] = payloadJson }
            override fun readPayload(packId: String): String? = blobs[packId]
            override fun deletePayload(packId: String) { blobs.remove(packId) }
        }
        val manager = PackManager(prefs, blobStore)
        val articles = listOf(KnowledgeArticle("g1", "K", "Solar Still", "water", "Distill clean water."))
        val payloadBytes = json.encodeToString(articles).encodeToByteArray()
        val pack = PackBundle(
            schemaVersion = 1,
            id = "blob-pack",
            title = "Blob Pack",
            sha256 = Sha256.digestHex(payloadBytes),
            sizeBytes = payloadBytes.size.toLong(),
            articles = articles,
        )
        assertIs<PackImportResult.Installed>(manager.importPackJson(json.encodeToString(pack), 10L))
        assertTrue(blobs.containsKey("blob-pack"))
        assertEquals("", prefs.getString("pack_articles_blob-pack", ""))
        assertEquals("Solar Still", manager.loadImportedArticles().single().title)
        assertTrue(manager.uninstall("blob-pack"))
        assertTrue(blobs.isEmpty())
    }
}

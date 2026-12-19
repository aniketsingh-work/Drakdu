package io.github.aniketsinghwork.drakdu.core

enum class DrawerCategory {
    KNOWLEDGE,
    LOCAL_AI,
    FILES,
    NETWORK,
    UTILITIES,
    SURVIVAL,
}

enum class ModuleFilter {
    ALL,
    KNOWLEDGE,
    AI,
    TOOLS,
    NETWORK,
}

enum class OfflineModuleId {
    WIKIPEDIA_EN,
    OFFLINE_MAPS,
    MEDICAL_GUIDE,
    LOCAL_ASSISTANT_4B,
    WHISPER_VOICE,
    MESH_RELAY,
    OCR_LANGUAGES,
}

data class OfflineModuleEntry(
    val id: OfflineModuleId,
    val category: DrawerCategory,
    val filter: ModuleFilter,
    val sizeBytes: Long,
    val builtInOrInstalled: Boolean = false,
)

/**
 * Static catalog of planned `.pack` v1 modules matching ARCHITECTURE.md.
 * Zero network calls occur in Brick #1 — actual downloads ship in Brick #3
 * behind user-triggered HTTPS GET + SHA-256 + Ed25519 manifest verification.
 */
object ModuleCatalog {
    private const val MB = 1024L * 1024L
    private const val GB = 1024L * MB

    val entries: List<OfflineModuleEntry> = listOf(
        OfflineModuleEntry(
            id = OfflineModuleId.WIKIPEDIA_EN,
            category = DrawerCategory.KNOWLEDGE,
            filter = ModuleFilter.KNOWLEDGE,
            sizeBytes = (14.2 * GB).toLong(),
            builtInOrInstalled = false,
        ),
        OfflineModuleEntry(
            id = OfflineModuleId.OFFLINE_MAPS,
            category = DrawerCategory.KNOWLEDGE,
            filter = ModuleFilter.KNOWLEDGE,
            sizeBytes = (3.8 * GB).toLong(),
            builtInOrInstalled = false,
        ),
        OfflineModuleEntry(
            id = OfflineModuleId.MEDICAL_GUIDE,
            category = DrawerCategory.SURVIVAL,
            filter = ModuleFilter.KNOWLEDGE,
            sizeBytes = 420L * MB,
            builtInOrInstalled = true,
        ),
        OfflineModuleEntry(
            id = OfflineModuleId.LOCAL_ASSISTANT_4B,
            category = DrawerCategory.LOCAL_AI,
            filter = ModuleFilter.AI,
            sizeBytes = (2.6 * GB).toLong(),
            builtInOrInstalled = false,
        ),
        OfflineModuleEntry(
            id = OfflineModuleId.WHISPER_VOICE,
            category = DrawerCategory.LOCAL_AI,
            filter = ModuleFilter.AI,
            sizeBytes = 540L * MB,
            builtInOrInstalled = false,
        ),
        OfflineModuleEntry(
            id = OfflineModuleId.MESH_RELAY,
            category = DrawerCategory.NETWORK,
            filter = ModuleFilter.NETWORK,
            sizeBytes = 18L * MB,
            builtInOrInstalled = false,
        ),
        OfflineModuleEntry(
            id = OfflineModuleId.OCR_LANGUAGES,
            category = DrawerCategory.FILES,
            filter = ModuleFilter.TOOLS,
            sizeBytes = 310L * MB,
            builtInOrInstalled = false,
        ),
    )

    fun filterBy(filter: ModuleFilter): List<OfflineModuleEntry> = when (filter) {
        ModuleFilter.ALL -> entries
        else -> entries.filter { it.filter == filter }
    }

    fun formatCompactSize(bytes: Long): String {
        val gb = bytes.toDouble() / GB.toDouble()
        if (gb >= 1.0) {
            val tenths = ((gb * 10.0) + 0.5).toLong()
            return "${tenths / 10}.${tenths % 10} GB"
        }
        val mb = (bytes.toDouble() / MB.toDouble()).toLong().coerceAtLeast(1L)
        return "$mb MB"
    }
}

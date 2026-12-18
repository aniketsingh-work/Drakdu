package io.github.aniketsinghwork.drakdu.core

/**
 * Hardware tier detected at startup to cap raster DPI, memory pressure,
 * and binary-search budget on low-end phones.
 */
enum class DeviceTier(
    val displayName: String,
    val maxRenderDpi: Int,
    val maxSharpImageDimensionPx: Int,
    val maxTargetSearchSteps: Int,
) {
    LITE(
        displayName = "Lite",
        maxRenderDpi = 130,
        maxSharpImageDimensionPx = 1280,
        maxTargetSearchSteps = 6,
    ),
    BALANCED(
        displayName = "Balanced",
        maxRenderDpi = 180,
        maxSharpImageDimensionPx = 1600,
        maxTargetSearchSteps = 8,
    ),
    PRO(
        displayName = "Pro",
        maxRenderDpi = 240,
        maxSharpImageDimensionPx = 2200,
        maxTargetSearchSteps = 10,
    ),
}

data class DeviceProfile(
    val totalRamMb: Long,
    val isLowRamDevice: Boolean,
    val cpuCores: Int,
    val is64Bit: Boolean,
    val freeStorageBytes: Long,
    val platformLabel: String,
)

object DeviceTierClassifier {
    private const val ONE_GB_BYTES: Long = 1024L * 1024L * 1024L
    private const val FOUR_GB_BYTES: Long = 4L * ONE_GB_BYTES

    fun classify(profile: DeviceProfile): DeviceTier {
        if (
            profile.isLowRamDevice ||
            profile.totalRamMb in 1L until 3072L ||
            !profile.is64Bit ||
            profile.freeStorageBytes < ONE_GB_BYTES
        ) {
            return DeviceTier.LITE
        }
        if (
            profile.totalRamMb >= 6144L &&
            profile.cpuCores >= 6 &&
            profile.freeStorageBytes >= FOUR_GB_BYTES
        ) {
            return DeviceTier.PRO
        }
        return DeviceTier.BALANCED
    }
}

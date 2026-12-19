package io.github.aniketsinghwork.drakdu.core

import kotlinx.coroutines.flow.Flow

enum class PhotoOutputFormat(val extension: String, val mimeType: String) {
    JPEG("jpg", "image/jpeg"),
    PNG("png", "image/png"),
}

enum class PhotoResizePreset(val maxWidthPx: Int?, val maxHeightPx: Int?) {
    ORIGINAL(null, null),
    MAX_1600(1600, 1600),
    PASSPORT_35X45(413, 531),
    ID_SQUARE_300(300, 300),
    CUSTOM(null, null),
}

data class PhotoCompressOptions(
    val format: PhotoOutputFormat = PhotoOutputFormat.JPEG,
    val resizePreset: PhotoResizePreset = PhotoResizePreset.ORIGINAL,
    val customWidthPx: Int? = null,
    val customHeightPx: Int? = null,
    val targetSizeKb: Int? = null,
    val qualityPercent: Int = 82,
    val stripExif: Boolean = true,
)

/**
 * Pure-platform image compression & resize engine.
 * Re-encoding through raw pixel buffers naturally strips all EXIF, GPS, and camera metadata.
 */
interface PhotoEngine {
    suspend fun compressPhoto(
        image: PickedFile,
        options: PhotoCompressOptions,
        jobId: String,
        workDir: String,
        outputDir: String,
        tier: DeviceTier,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult = throw DrakduException.PlatformUnsupported("Photo engine pending on this platform")
}

object UnsupportedPhotoEngine : PhotoEngine

object PhotoFileNames {
    fun outputName(originalName: String, format: PhotoOutputFormat, suffix: String = "_compressed"): String {
        val bare = originalName.substringAfterLast('/').substringAfterLast('\\')
            .substringBeforeLast('.')
            .replace(Regex("[^a-zA-Z0-9._-]"), "_")
            .trim('_')
            .ifBlank { "photo" }
            .take(64)
        return "${bare}${suffix}.${format.extension}"
    }
}

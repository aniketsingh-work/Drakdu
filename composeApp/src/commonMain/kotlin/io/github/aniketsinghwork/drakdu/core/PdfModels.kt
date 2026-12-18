package io.github.aniketsinghwork.drakdu.core

/**
 * Holds a password as a mutable CharArray so it can be zeroed deterministically after use.
 * Never logs or exposes password text in toString().
 */
class PasswordChars(
    private val buffer: CharArray,
) {
    val isEmpty: Boolean
        get() = buffer.isEmpty()

    val length: Int
        get() = buffer.size

    fun copyBuffer(): CharArray = buffer.copyOf()

    fun asTempStringForPlatform(block: (String) -> Unit) {
        val temp = buffer.concatToString()
        try {
            block(temp)
        } finally {
            wipe()
        }
    }

    fun wipe() {
        buffer.fill('\u0000')
    }

    override fun toString(): String = "PasswordChars(redacted, length=${buffer.size})"

    companion object {
        fun from(text: String): PasswordChars = PasswordChars(text.toCharArray())
        fun empty(): PasswordChars = PasswordChars(CharArray(0))
    }
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}

data class PickedFile(
    val id: String,
    val displayName: String,
    val sizeBytes: Long,
    val uriOrPath: String,
)

data class PdfInspectInfo(
    val pageCount: Int,
    val isEncrypted: Boolean,
    val sizeBytes: Long,
)

enum class SplitMode {
    EXTRACT_SINGLE_PDF,
    SPLIT_BY_RANGES,
    EVERY_PAGE,
}

data class SplitOptions(
    val mode: SplitMode,
    val rangeSpec: String,
)

enum class CompressMode {
    KEEP_TEXT_SHARP,
    SMALLER_SCANNED_COPY,
}

enum class SharpCompressPreset(
    val maxDimensionPx: Int,
    val jpegQuality: Float,
) {
    GENTLE(maxDimensionPx = 2200, jpegQuality = 0.80f),
    BALANCED(maxDimensionPx = 1600, jpegQuality = 0.68f),
    STRONGER(maxDimensionPx = 1200, jpegQuality = 0.56f),
}

data class CompressOptions(
    val mode: CompressMode,
    val sharpPreset: SharpCompressPreset = SharpCompressPreset.BALANCED,
    val targetSizeKb: Int? = null,
    val scannedQuality: Float = 0.65f,
)

enum class JobStage {
    PREPARING,
    READING,
    PROCESSING,
    OPTIMIZING,
    WRITING,
    CLEANING_UP,
}

data class JobProgress(
    val fraction: Float,
    val stage: JobStage,
    val currentPage: Int? = null,
    val totalPages: Int? = null,
)

data class PdfOutputFile(
    val stagingPath: String,
    val suggestedName: String,
    val sizeBytes: Long,
    val pageCount: Int,
)

data class PdfOperationResult(
    val jobId: String,
    val toolId: String,
    val outputs: List<PdfOutputFile>,
    val inputTotalBytes: Long,
    val outputTotalBytes: Long,
    val hitTarget: Boolean? = null,
    val noteCode: ResultNoteCode? = null,
)

enum class ResultNoteCode {
    TARGET_REACHED,
    BEST_EFFORT_SMALLEST,
    ALREADY_OPTIMIZED,
}

sealed class DrakduException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class InsufficientSpace(val requiredBytes: Long, val freeBytes: Long, val shortfallBytes: Long) :
        DrakduException("Insufficient storage")

    class WrongPassword : DrakduException("Wrong password")
    class PasswordRequired : DrakduException("Password required")
    class NotEncrypted : DrakduException("Document is not encrypted")
    class InvalidPageRange(val detail: String) : DrakduException(detail)
    class CorruptOrUnsupportedPdf(detail: String, cause: Throwable? = null) : DrakduException(detail, cause)
    class Cancelled : DrakduException("Cancelled")
    class IoFailure(detail: String, cause: Throwable? = null) : DrakduException(detail, cause)
    class PlatformUnsupported(detail: String) : DrakduException(detail)
}

object PdfFileNames {
    fun withSuffix(originalName: String, suffix: String): String {
        val bare = HistoryStore.sanitizeFileName(originalName)
        val dot = bare.lastIndexOf('.')
        val stem = if (dot > 0) bare.substring(0, dot) else bare
        val safeStem = stem.ifBlank { "document" }
        return "${safeStem}${suffix}.pdf"
    }
}

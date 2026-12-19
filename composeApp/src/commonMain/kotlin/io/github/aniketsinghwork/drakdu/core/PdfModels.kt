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

/**
 * Represents one page entry inside the per-page PDF Organizer.
 * [sourceIndex] is 0-based inside the source PDF.
 */
data class PageEdit(
    val sourceIndex: Int,
    val rotationDeltaDegrees: Int = 0,
)

enum class ImagePdfFit {
    FIT_A4,
    ORIGINAL_SIZE,
}

data class EmergencyCardSection(
    val heading: String,
    val lines: List<String>,
)

data class EmergencyCardContent(
    val title: String,
    val subtitle: String,
    val checklistHeading: String,
    val checklistLines: List<String>,
    val referenceSections: List<EmergencyCardSection>,
)

data class WatermarkOptions(
    val text: String,
    val opacity: Float = 0.2f,
    val fontSize: Float = 44f,
    val angleDegrees: Float = 40f,
    val pageRangeText: String = "",
)

enum class PageNumberPosition {
    BOTTOM_CENTER,
    BOTTOM_END,
    TOP_CENTER,
    TOP_END,
}

enum class PageNumberFormat {
    NUMBER_ONLY,
    X_OF_N,
    PAGE_X_OF_N,
}

data class PageNumberOptions(
    val position: PageNumberPosition = PageNumberPosition.BOTTOM_CENTER,
    val format: PageNumberFormat = PageNumberFormat.PAGE_X_OF_N,
    val startNumber: Int = 1,
    val skipFirstPage: Boolean = false,
    val fontSize: Float = 10f,
)

/**
 * Normalized redaction rectangle (0f..1f, origin = top-left of the page as visually displayed).
 * Applied by flattening each redacted page to a bitmap with opaque black pixels burned in,
 * so underlying text and images inside the region are irreversibly removed.
 */
data class RedactionRect(
    val pageIndex: Int,
    val leftFraction: Float,
    val topFraction: Float,
    val rightFraction: Float,
    val bottomFraction: Float,
)

enum class DocxBlockKind {
    HEADING_1,
    HEADING_2,
    PARAGRAPH,
    BULLET,
    TABLE_ROW,
}

data class DocxBlock(
    val kind: DocxBlockKind,
    val text: String,
    val bold: Boolean = false,
)

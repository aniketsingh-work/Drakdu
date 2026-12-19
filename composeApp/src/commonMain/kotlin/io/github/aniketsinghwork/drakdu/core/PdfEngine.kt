package io.github.aniketsinghwork.drakdu.core

/**
 * Platform-backed streaming PDF engine.
 * Implementations MUST configure temp-file-only caches inside [workDir]
 * and MUST NOT overwrite source files.
 */
interface PdfEngine {
    suspend fun inspect(
        file: PickedFile,
        workDir: String,
        password: PasswordChars? = null,
    ): PdfInspectInfo

    suspend fun merge(
        files: List<PickedFile>,
        jobId: String,
        workDir: String,
        outputDir: String,
        tier: DeviceTier,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult

    suspend fun split(
        file: PickedFile,
        options: SplitOptions,
        jobId: String,
        workDir: String,
        outputDir: String,
        password: PasswordChars? = null,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult

    suspend fun compress(
        file: PickedFile,
        options: CompressOptions,
        jobId: String,
        workDir: String,
        outputDir: String,
        tier: DeviceTier,
        password: PasswordChars? = null,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult

    suspend fun unlock(
        file: PickedFile,
        password: PasswordChars,
        jobId: String,
        workDir: String,
        outputDir: String,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult

    suspend fun lock(
        file: PickedFile,
        newPassword: PasswordChars,
        jobId: String,
        workDir: String,
        outputDir: String,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult

    suspend fun renderPagePreview(
        file: PickedFile,
        pageIndex: Int,
        maxWidthPx: Int,
        workDir: String,
        password: PasswordChars? = null,
    ): ByteArray? = null

    suspend fun rotate(
        file: PickedFile,
        degrees: Int,
        jobId: String,
        workDir: String,
        outputDir: String,
        password: PasswordChars? = null,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult = throw DrakduException.PlatformUnsupported("Rotate pending")

    suspend fun extractText(
        file: PickedFile,
        workDir: String,
        password: PasswordChars? = null,
    ): String = throw DrakduException.PlatformUnsupported("Text extraction pending")

    suspend fun exportImages(
        file: PickedFile,
        jobId: String,
        workDir: String,
        outputDir: String,
        tier: DeviceTier,
        password: PasswordChars? = null,
        onProgress: (JobProgress) -> Unit,
    ): PdfOperationResult = throw DrakduException.PlatformUnsupported("Image export pending")
}

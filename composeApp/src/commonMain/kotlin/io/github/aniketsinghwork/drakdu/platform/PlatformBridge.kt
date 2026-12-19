package io.github.aniketsinghwork.drakdu.platform

import io.github.aniketsinghwork.drakdu.core.DeviceProfile
import io.github.aniketsinghwork.drakdu.core.KeyValueStore
import io.github.aniketsinghwork.drakdu.core.PackBlobStore
import io.github.aniketsinghwork.drakdu.core.PdfEngine
import io.github.aniketsinghwork.drakdu.core.PdfOutputFile
import io.github.aniketsinghwork.drakdu.core.PhotoEngine
import io.github.aniketsinghwork.drakdu.core.PickedFile
import io.github.aniketsinghwork.drakdu.core.ScratchStorage
import io.github.aniketsinghwork.drakdu.core.UnsupportedPhotoEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Platform services injected into [io.github.aniketsinghwork.drakdu.App].
 * Keeps Activities/Windows decoupled from shared UI and simplifies testing.
 */
interface PlatformBridge {
    val deviceProfile: DeviceProfile
    val scratchStorage: ScratchStorage
    val preferences: KeyValueStore
    val packBlobStore: PackBlobStore?
        get() = null
    val pdfEngine: PdfEngine
    val photoEngine: PhotoEngine
        get() = UnsupportedPhotoEngine
    val reducedMotion: Boolean
    val incomingFiles: StateFlow<List<PickedFile>>
    val searchShortcutSignal: StateFlow<Int>
        get() = DefaultEmptySignal

    fun currentEpochMillis(): Long
    fun freeStorageBytes(): Long
    fun consumeIncomingFiles()

    suspend fun pickPdfFiles(allowMultiple: Boolean): List<PickedFile>
    suspend fun pickPackFile(): PickedFile? = null
    suspend fun pickTextFile(): PickedFile? = null
    suspend fun pickDocxFile(): PickedFile? = null
    suspend fun pickAnyFile(): PickedFile? = null
    suspend fun pickImageFiles(allowMultiple: Boolean): List<PickedFile> = emptyList()
    suspend fun readSmallTextFile(file: PickedFile, maxBytes: Int = 8 * 1024 * 1024): String? = null
    suspend fun readFileBytes(file: PickedFile, maxBytes: Int = 64 * 1024 * 1024): ByteArray? = null
    suspend fun openExternalFile(file: PickedFile, mimeType: String = "application/pdf"): Boolean = false
    suspend fun saveOutputs(outputs: List<PdfOutputFile>): SaveResult
    suspend fun saveBytesFile(suggestedName: String, mimeType: String, bytes: ByteArray): SaveResult =
        SaveResult.Failed("Save not implemented")
}

private val DefaultEmptySignal: StateFlow<Int> = MutableStateFlow(0)

fun mimeTypeForFileName(fileName: String): String = when (fileName.substringAfterLast('.', "").lowercase()) {
    "pdf" -> "application/pdf"
    "png" -> "image/png"
    "jpg", "jpeg" -> "image/jpeg"
    "webp" -> "image/webp"
    "md", "markdown" -> "text/markdown"
    "txt" -> "text/plain"
    "json" -> "application/json"
    else -> "application/octet-stream"
}

sealed interface SaveResult {
    data class Saved(val count: Int, val displayDestination: String) : SaveResult
    data object Cancelled : SaveResult
    data class Failed(val reason: String) : SaveResult
}

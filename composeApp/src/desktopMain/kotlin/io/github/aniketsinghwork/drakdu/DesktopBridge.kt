package io.github.aniketsinghwork.drakdu

import io.github.aniketsinghwork.drakdu.core.DeviceProfile
import io.github.aniketsinghwork.drakdu.core.KeyValueStore
import io.github.aniketsinghwork.drakdu.core.PackBlobStore
import io.github.aniketsinghwork.drakdu.core.PdfEngine
import io.github.aniketsinghwork.drakdu.core.PdfOutputFile
import io.github.aniketsinghwork.drakdu.core.PhotoEngine
import io.github.aniketsinghwork.drakdu.core.PickedFile
import io.github.aniketsinghwork.drakdu.core.ScratchStorage
import io.github.aniketsinghwork.drakdu.platform.PlatformBridge
import io.github.aniketsinghwork.drakdu.platform.SaveResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.awt.FileDialog
import java.awt.Frame
import java.io.File
import java.util.UUID
import javax.swing.JFileChooser
import javax.swing.UIManager

class DesktopPlatformBridge(
    initialFiles: List<File> = emptyList(),
) : PlatformBridge {
    private val scratchDir = File(System.getProperty("java.io.tmpdir"), "drakdu-scratch").apply { mkdirs() }
    private val packsDir = File(System.getProperty("user.home"), ".drakdu/packs").apply { mkdirs() }
    override val scratchStorage: ScratchStorage = FileScratchStorage(scratchDir)
    override val preferences: KeyValueStore = JavaPrefsKeyValueStore()
    override val packBlobStore: PackBlobStore = FilePackBlobStore(packsDir)
    override val pdfEngine: PdfEngine = DesktopPdfEngine()
    override val photoEngine: PhotoEngine = DesktopPhotoEngine()
    override val deviceProfile: DeviceProfile = DesktopDeviceProbe.profile(scratchDir)
    override val reducedMotion: Boolean = false

    private val _incomingFiles = MutableStateFlow(
        initialFiles.filter { it.isFile && it.extension.equals("pdf", ignoreCase = true) }
            .map { toPickedFile(it) },
    )
    override val incomingFiles: StateFlow<List<PickedFile>> = _incomingFiles.asStateFlow()

    private val _searchShortcutSignal = MutableStateFlow(0)
    override val searchShortcutSignal: StateFlow<Int> = _searchShortcutSignal.asStateFlow()

    fun triggerGlobalSearch() {
        _searchShortcutSignal.value += 1
    }

    var ownerFrame: Frame? = null

    init {
        // Ensure any fallback Swing dialog adopts the native OS Look & Feel instead of 1998 Metal.
        runCatching { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()) }
    }

    override fun currentEpochMillis(): Long = System.currentTimeMillis()
    override fun freeStorageBytes(): Long = scratchDir.usableSpace.coerceAtLeast(0L)
    override fun consumeIncomingFiles() {
        _incomingFiles.value = emptyList()
    }

    fun submitDroppedFiles(files: List<File>) {
        val pdfs = files.filter { it.isFile && it.extension.equals("pdf", ignoreCase = true) }
        if (pdfs.isNotEmpty()) {
            _incomingFiles.value = pdfs.map { toPickedFile(it) }
        }
    }

    override suspend fun pickPdfFiles(allowMultiple: Boolean): List<PickedFile> = withContext(Dispatchers.Main) {
        val dialog = FileDialog(
            ownerFrame,
            if (allowMultiple) "Choose PDFs" else "Choose PDF",
            FileDialog.LOAD,
        ).apply {
            isMultipleMode = allowMultiple
            file = "*.pdf"
            setFilenameFilter { _, name -> name.endsWith(".pdf", ignoreCase = true) }
            isVisible = true
        }
        val selected = if (allowMultiple) {
            dialog.files?.toList().orEmpty()
        } else {
            val f = dialog.file
            val d = dialog.directory
            if (f != null && d != null) listOf(File(d, f)) else emptyList()
        }
        dialog.dispose()
        selected.filter { it.isFile && it.extension.equals("pdf", ignoreCase = true) }.map { toPickedFile(it) }
    }

    override suspend fun pickPackFile(): PickedFile? = withContext(Dispatchers.Main) {
        val dialog = FileDialog(ownerFrame, "Import Drakdu .pack file", FileDialog.LOAD).apply {
            isMultipleMode = false
            file = "*.pack;*.json"
            setFilenameFilter { _, name ->
                name.endsWith(".pack", ignoreCase = true) || name.endsWith(".json", ignoreCase = true)
            }
            isVisible = true
        }
        val f = dialog.file
        val d = dialog.directory
        dialog.dispose()
        if (f != null && d != null) {
            val file = File(d, f)
            if (file.isFile) toPickedFile(file) else null
        } else {
            null
        }
    }

    override suspend fun readSmallTextFile(file: PickedFile, maxBytes: Int): String? = withContext(Dispatchers.IO) {
        val target = File(file.uriOrPath)
        if (!target.isFile || target.length() > maxBytes.toLong()) return@withContext null
        runCatching { target.readText(Charsets.UTF_8) }.getOrNull()
    }

    override suspend fun pickAnyFile(): PickedFile? = withContext(Dispatchers.Main) {
        val dialog = FileDialog(ownerFrame, "Choose file", FileDialog.LOAD).apply {
            isMultipleMode = false
            isVisible = true
        }
        val f = dialog.file
        val d = dialog.directory
        dialog.dispose()
        if (f != null && d != null) File(d, f).takeIf { it.isFile }?.let { toPickedFile(it) } else null
    }

    override suspend fun pickImageFiles(allowMultiple: Boolean): List<PickedFile> = withContext(Dispatchers.Main) {
        val dialog = FileDialog(ownerFrame, if (allowMultiple) "Choose images" else "Choose image", FileDialog.LOAD).apply {
            isMultipleMode = allowMultiple
            setFilenameFilter { _, name ->
                val l = name.lowercase()
                l.endsWith(".png") || l.endsWith(".jpg") || l.endsWith(".jpeg") || l.endsWith(".webp") || l.endsWith(".bmp")
            }
            isVisible = true
        }
        val selected = if (allowMultiple) dialog.files?.toList().orEmpty() else {
            val f = dialog.file; val d = dialog.directory
            if (f != null && d != null) listOf(File(d, f)) else emptyList()
        }
        dialog.dispose()
        selected.filter { it.isFile }.map { toPickedFile(it) }
    }

    override suspend fun readFileBytes(file: PickedFile, maxBytes: Int): ByteArray? = withContext(Dispatchers.IO) {
        val target = File(file.uriOrPath)
        if (!target.isFile || target.length() > maxBytes.toLong()) return@withContext null
        runCatching { target.readBytes() }.getOrNull()
    }

    override suspend fun openExternalFile(file: PickedFile, mimeType: String): Boolean = withContext(Dispatchers.IO) {
        val target = File(file.uriOrPath)
        if (!target.isFile) return@withContext false
        runCatching {
            if (java.awt.Desktop.isDesktopSupported()) {
                java.awt.Desktop.getDesktop().open(target)
                true
            } else false
        }.getOrDefault(false)
    }

    override suspend fun pickDocxFile(): PickedFile? = withContext(Dispatchers.Main) {
        val dialog = FileDialog(ownerFrame, "Select Word document (.docx)", FileDialog.LOAD).apply {
            isMultipleMode = false
            file = "*.docx"
            setFilenameFilter { _, name -> name.endsWith(".docx", ignoreCase = true) }
            isVisible = true
        }
        val f = dialog.file
        val d = dialog.directory
        dialog.dispose()
        if (f != null && d != null) File(d, f).takeIf { it.isFile }?.let { toPickedFile(it) } else null
    }

    override suspend fun pickTextFile(): PickedFile? = withContext(Dispatchers.Main) {
        val dialog = FileDialog(ownerFrame, "Import notes (.md or .txt)", FileDialog.LOAD).apply {
            isMultipleMode = false
            file = "*.md;*.txt"
            setFilenameFilter { _, name ->
                val l = name.lowercase()
                l.endsWith(".md") || l.endsWith(".markdown") || l.endsWith(".txt")
            }
            isVisible = true
        }
        val f = dialog.file
        val d = dialog.directory
        dialog.dispose()
        if (f != null && d != null) File(d, f).takeIf { it.isFile }?.let { toPickedFile(it) } else null
    }

    override suspend fun saveBytesFile(suggestedName: String, mimeType: String, bytes: ByteArray): SaveResult =
        withContext(Dispatchers.Main) {
            val ext = suggestedName.substringAfterLast('.', "").lowercase()
            val dialog = FileDialog(ownerFrame, "Save file", FileDialog.SAVE).apply {
                file = suggestedName
                if (ext.isNotEmpty()) {
                    setFilenameFilter { _, name -> name.endsWith(".$ext", ignoreCase = true) }
                }
                isVisible = true
            }
            val selectedName = dialog.file
            val selectedDir = dialog.directory
            dialog.dispose()
            if (selectedName == null || selectedDir == null) return@withContext SaveResult.Cancelled
            var dest = File(selectedDir, selectedName)
            if (ext.isNotEmpty() && !dest.name.lowercase().endsWith(".$ext")) {
                dest = File(dest.parentFile, "${dest.name}.$ext")
            }
            val uniqueDest = ensureNonOverwritingTarget(dest)
            return@withContext withContext(Dispatchers.IO) {
                runCatching {
                    uniqueDest.writeBytes(bytes)
                    SaveResult.Saved(1, uniqueDest.name)
                }.getOrElse { ex -> SaveResult.Failed(ex.message ?: "Write error") }
            }
        }

    override suspend fun saveOutputs(outputs: List<PdfOutputFile>): SaveResult = withContext(Dispatchers.Main) {
        if (outputs.isEmpty()) return@withContext SaveResult.Cancelled
        if (outputs.size == 1) {
            val out = outputs.first()
            val expectedExt = out.suggestedName.substringAfterLast('.', "pdf").lowercase()
            val dialog = FileDialog(ownerFrame, "Save as new file", FileDialog.SAVE).apply {
                file = out.suggestedName
                setFilenameFilter { _, name -> name.endsWith(".$expectedExt", ignoreCase = true) }
                isVisible = true
            }
            val selectedName = dialog.file
            val selectedDir = dialog.directory
            dialog.dispose()
            if (selectedName == null || selectedDir == null) {
                return@withContext SaveResult.Cancelled
            }
            var dest = File(selectedDir, selectedName)
            if (expectedExt.isNotEmpty() && !dest.name.lowercase().endsWith(".$expectedExt")) {
                dest = File(dest.parentFile, "${dest.name}.$expectedExt")
            }
            val uniqueDest = ensureNonOverwritingTarget(dest)
            return@withContext withContext(Dispatchers.IO) {
                runCatching {
                    File(out.stagingPath).copyTo(uniqueDest, overwrite = false)
                    SaveResult.Saved(1, uniqueDest.name)
                }.getOrElse { ex ->
                    SaveResult.Failed(ex.message ?: "Write error")
                }
            }
        } else {
            val chooser = JFileChooser().apply {
                dialogTitle = "Choose folder for output files"
                fileSelectionMode = JFileChooser.DIRECTORIES_ONLY
            }
            if (chooser.showSaveDialog(ownerFrame) != JFileChooser.APPROVE_OPTION) {
                return@withContext SaveResult.Cancelled
            }
            val dir = chooser.selectedFile ?: return@withContext SaveResult.Cancelled
            return@withContext withContext(Dispatchers.IO) {
                runCatching {
                    outputs.forEach { out ->
                        val target = ensureNonOverwritingTarget(File(dir, out.suggestedName))
                        File(out.stagingPath).copyTo(target, overwrite = false)
                    }
                    SaveResult.Saved(outputs.size, dir.name.ifBlank { dir.absolutePath })
                }.getOrElse { ex ->
                    SaveResult.Failed(ex.message ?: "Write error")
                }
            }
        }
    }

    private fun ensureNonOverwritingTarget(candidate: File): File {
        if (!candidate.exists()) return candidate
        val stem = candidate.nameWithoutExtension
        val ext = candidate.extension.ifBlank { "pdf" }
        var n = 2
        while (true) {
            val next = File(candidate.parentFile, "${stem}_$n.$ext")
            if (!next.exists()) return next
            n++
        }
    }

    private fun toPickedFile(file: File): PickedFile = PickedFile(
        id = UUID.randomUUID().toString(),
        displayName = file.name,
        sizeBytes = file.length(),
        uriOrPath = file.absolutePath,
    )
}

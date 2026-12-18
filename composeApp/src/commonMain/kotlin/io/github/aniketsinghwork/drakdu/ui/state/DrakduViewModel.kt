package io.github.aniketsinghwork.drakdu.ui.state

import io.github.aniketsinghwork.drakdu.core.CompressMode
import io.github.aniketsinghwork.drakdu.core.CompressOptions
import io.github.aniketsinghwork.drakdu.core.DeviceTier
import io.github.aniketsinghwork.drakdu.core.DeviceTierClassifier
import io.github.aniketsinghwork.drakdu.core.DiskPreflight
import io.github.aniketsinghwork.drakdu.core.DrakduException
import io.github.aniketsinghwork.drakdu.core.HistoryEntry
import io.github.aniketsinghwork.drakdu.core.HistoryStore
import io.github.aniketsinghwork.drakdu.core.JobQueue
import io.github.aniketsinghwork.drakdu.core.JobQueueState
import io.github.aniketsinghwork.drakdu.core.PasswordChars
import io.github.aniketsinghwork.drakdu.core.PdfInspectInfo
import io.github.aniketsinghwork.drakdu.core.PdfOperationResult
import io.github.aniketsinghwork.drakdu.core.PickedFile
import io.github.aniketsinghwork.drakdu.core.PreflightResult
import io.github.aniketsinghwork.drakdu.core.SharpCompressPreset
import io.github.aniketsinghwork.drakdu.core.SplitMode
import io.github.aniketsinghwork.drakdu.core.SplitOptions
import io.github.aniketsinghwork.drakdu.core.ThemeMode
import io.github.aniketsinghwork.drakdu.platform.PlatformBridge
import io.github.aniketsinghwork.drakdu.platform.SaveResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class DrakduScreen {
    HOME,
    MERGE,
    SPLIT,
    COMPRESS,
    SECURITY,
    SETTINGS,
}

enum class SecurityMode {
    UNLOCK,
    LOCK,
}

sealed interface UiMessage {
    data class InsufficientSpace(val requiredBytes: Long, val freeBytes: Long, val shortfallBytes: Long) : UiMessage
    data object WrongPassword : UiMessage
    data object PasswordRequired : UiMessage
    data object NotEncrypted : UiMessage
    data class InvalidRange(val detail: String) : UiMessage
    data object CorruptPdf : UiMessage
    data object Cancelled : UiMessage
    data object IoFailure : UiMessage
    data class SaveFailed(val reason: String) : UiMessage
    data object PasswordMismatch : UiMessage
    data object PlatformIosPending : UiMessage
    data object CacheCleared : UiMessage
    data class IncomingShared(val count: Int) : UiMessage
}

data class DrakduUiState(
    val screen: DrakduScreen = DrakduScreen.HOME,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val historyEnabled: Boolean = false,
    val recentFiles: List<HistoryEntry> = emptyList(),
    val deviceTier: DeviceTier = DeviceTier.BALANCED,
    val scratchUsedBytes: Long = 0L,
    val freeStorageBytes: Long = 0L,
    val mergeFiles: List<PickedFile> = emptyList(),
    val singleFile: PickedFile? = null,
    val singleInspect: PdfInspectInfo? = null,
    val splitMode: SplitMode = SplitMode.EXTRACT_SINGLE_PDF,
    val splitRangeText: String = "",
    val compressMode: CompressMode = CompressMode.KEEP_TEXT_SHARP,
    val sharpPreset: SharpCompressPreset = SharpCompressPreset.BALANCED,
    val useTargetKb: Boolean = false,
    val targetKbText: String = "500",
    val securityMode: SecurityMode = SecurityMode.UNLOCK,
    val activeResult: PdfOperationResult? = null,
    val savedDestination: String? = null,
    val error: UiMessage? = null,
    val notice: UiMessage? = null,
) {
    fun preflightFor(files: List<PickedFile>): PreflightResult? {
        if (files.isEmpty()) return null
        return DiskPreflight.check(files.map { it.sizeBytes }, freeStorageBytes)
    }
}

class DrakduViewModel(
    private val bridge: PlatformBridge,
    private val scope: CoroutineScope,
) {
    private val historyStore = HistoryStore(bridge.preferences)
    val jobQueue = JobQueue(
        scratchStorage = bridge.scratchStorage,
        freeSpaceProvider = bridge::freeStorageBytes,
    )

    val jobState: StateFlow<JobQueueState> = jobQueue.state

    private val _state = MutableStateFlow(
        DrakduUiState(
            themeMode = loadThemeMode(),
            historyEnabled = historyStore.isEnabled,
            recentFiles = historyStore.list(),
            deviceTier = DeviceTierClassifier.classify(bridge.deviceProfile),
            scratchUsedBytes = bridge.scratchStorage.usedBytes(),
            freeStorageBytes = bridge.freeStorageBytes(),
        ),
    )
    val state: StateFlow<DrakduUiState> = _state.asStateFlow()

    init {
        // Observe files sent via Android ACTION_VIEW / ACTION_SEND or Desktop args.
        scope.launch {
            bridge.incomingFiles.collect { incoming ->
                if (incoming.isNotEmpty()) {
                    bridge.consumeIncomingFiles()
                    handleIncomingFiles(incoming)
                }
            }
        }
    }

    private fun handleIncomingFiles(incoming: List<PickedFile>) {
        clearPendingResult()
        if (incoming.size >= 2) {
            _state.update {
                it.copy(
                    screen = DrakduScreen.MERGE,
                    mergeFiles = incoming,
                    notice = UiMessage.IncomingShared(incoming.size),
                    error = null,
                )
            }
        } else {
            val file = incoming.first()
            _state.update {
                it.copy(
                    screen = DrakduScreen.COMPRESS,
                    singleFile = file,
                    singleInspect = null,
                    notice = UiMessage.IncomingShared(1),
                    error = null,
                )
            }
            inspectSingleFile(file)
        }
    }

    fun navigate(target: DrakduScreen) {
        if (jobState.value is JobQueueState.Running) return
        clearPendingResult()
        _state.update {
            it.copy(
                screen = target,
                error = null,
                notice = null,
                scratchUsedBytes = bridge.scratchStorage.usedBytes(),
                freeStorageBytes = bridge.freeStorageBytes(),
            )
        }
    }

    fun goHome() = navigate(DrakduScreen.HOME)

    fun setThemeMode(mode: ThemeMode) {
        bridge.preferences.putString(KEY_THEME_MODE, mode.name)
        _state.update { it.copy(themeMode = mode) }
    }

    fun setHistoryEnabled(enabled: Boolean) {
        historyStore.isEnabled = enabled
        _state.update {
            it.copy(
                historyEnabled = enabled,
                recentFiles = historyStore.list(),
            )
        }
    }

    fun clearHistory() {
        historyStore.clear()
        _state.update { it.copy(recentFiles = emptyList()) }
    }

    fun clearScratchCache() {
        bridge.scratchStorage.clearAll()
        _state.update {
            it.copy(
                scratchUsedBytes = bridge.scratchStorage.usedBytes(),
                freeStorageBytes = bridge.freeStorageBytes(),
                notice = UiMessage.CacheCleared,
            )
        }
    }

    fun pickQuickOpenFiles() {
        scope.launch {
            val picked = bridge.pickPdfFiles(allowMultiple = true)
            if (picked.isNotEmpty()) {
                handleIncomingFiles(picked)
            }
        }
    }

    fun addMergeFiles() {
        scope.launch {
            val picked = bridge.pickPdfFiles(allowMultiple = true)
            if (picked.isNotEmpty()) {
                _state.update { current ->
                    val combined = (current.mergeFiles + picked).distinctBy { it.uriOrPath }
                    current.copy(
                        mergeFiles = combined,
                        freeStorageBytes = bridge.freeStorageBytes(),
                        error = null,
                    )
                }
            }
        }
    }

    fun removeMergeFile(id: String) {
        _state.update { current ->
            current.copy(mergeFiles = current.mergeFiles.filterNot { it.id == id })
        }
    }

    fun moveMergeFile(index: Int, delta: Int) {
        _state.update { current ->
            val list = current.mergeFiles.toMutableList()
            val target = index + delta
            if (index !in list.indices || target !in list.indices) return@update current
            val item = list.removeAt(index)
            list.add(target, item)
            current.copy(mergeFiles = list)
        }
    }

    fun pickSingleFile() {
        scope.launch {
            val picked = bridge.pickPdfFiles(allowMultiple = false).firstOrNull() ?: return@launch
            clearPendingResult()
            _state.update {
                it.copy(
                    singleFile = picked,
                    singleInspect = null,
                    freeStorageBytes = bridge.freeStorageBytes(),
                    error = null,
                )
            }
            inspectSingleFile(picked)
        }
    }

    private fun inspectSingleFile(file: PickedFile) {
        scope.launch {
            val inspectDir = bridge.scratchStorage.createWorkDir("inspect")
            try {
                val info = bridge.pdfEngine.inspect(file, inspectDir)
                _state.update { current ->
                    if (current.singleFile?.id == file.id) {
                        current.copy(singleInspect = info)
                    } else {
                        current
                    }
                }
            } catch (_: Throwable) {
                // Leave inspect info null; the job run will surface a clean localized error if corrupt.
            } finally {
                bridge.scratchStorage.deleteWorkDir("inspect")
            }
        }
    }

    fun setSplitMode(mode: SplitMode) = _state.update { it.copy(splitMode = mode, error = null) }
    fun setSplitRangeText(value: String) = _state.update { it.copy(splitRangeText = value, error = null) }
    fun setCompressMode(mode: CompressMode) = _state.update { it.copy(compressMode = mode, error = null) }
    fun setSharpPreset(preset: SharpCompressPreset) = _state.update { it.copy(sharpPreset = preset) }
    fun setUseTargetKb(enabled: Boolean) = _state.update { it.copy(useTargetKb = enabled, error = null) }
    fun setTargetKbText(value: String) = _state.update {
        it.copy(targetKbText = value.filter { ch -> ch.isDigit() }.take(6), error = null)
    }

    fun setSecurityMode(mode: SecurityMode) = _state.update { it.copy(securityMode = mode, error = null) }

    fun cancelCurrentJob() {
        jobQueue.cancelCurrent()
    }

    fun runMerge() {
        val files = _state.value.mergeFiles
        if (files.size < 2) return
        executeJob(
            toolId = TOOL_MERGE,
            inputSizes = files.map { it.sizeBytes },
        ) { jobId, workDir, outputDir, onProgress ->
            bridge.pdfEngine.merge(files, jobId, workDir, outputDir, _state.value.deviceTier, onProgress)
        }
    }

    fun runSplit(passwordInput: String, onClearPassword: () -> Unit) {
        val file = _state.value.singleFile ?: return
        val options = SplitOptions(_state.value.splitMode, _state.value.splitRangeText)
        val pw = if (passwordInput.isNotEmpty()) PasswordChars.from(passwordInput) else null
        onClearPassword()
        executeJob(
            toolId = TOOL_SPLIT,
            inputSizes = listOf(file.sizeBytes),
            wipeAfter = listOfNotNull(pw),
        ) { jobId, workDir, outputDir, onProgress ->
            bridge.pdfEngine.split(file, options, jobId, workDir, outputDir, pw, onProgress)
        }
    }

    fun runCompress(passwordInput: String, onClearPassword: () -> Unit) {
        val file = _state.value.singleFile ?: return
        val current = _state.value
        val targetKb = if (current.compressMode == CompressMode.SMALLER_SCANNED_COPY && current.useTargetKb) {
            current.targetKbText.toIntOrNull()?.takeIf { it >= 20 }
        } else {
            null
        }
        val options = CompressOptions(
            mode = current.compressMode,
            sharpPreset = current.sharpPreset,
            targetSizeKb = targetKb,
        )
        val pw = if (passwordInput.isNotEmpty()) PasswordChars.from(passwordInput) else null
        onClearPassword()
        executeJob(
            toolId = TOOL_COMPRESS,
            inputSizes = listOf(file.sizeBytes),
            wipeAfter = listOfNotNull(pw),
        ) { jobId, workDir, outputDir, onProgress ->
            bridge.pdfEngine.compress(file, options, jobId, workDir, outputDir, current.deviceTier, pw, onProgress)
        }
    }

    fun runUnlock(passwordInput: String, onClearPassword: () -> Unit) {
        val file = _state.value.singleFile ?: return
        val pw = PasswordChars.from(passwordInput)
        onClearPassword()
        if (pw.isEmpty) {
            pw.wipe()
            _state.update { it.copy(error = UiMessage.PasswordRequired) }
            return
        }
        executeJob(
            toolId = TOOL_UNLOCK,
            inputSizes = listOf(file.sizeBytes),
            wipeAfter = listOf(pw),
        ) { jobId, workDir, outputDir, onProgress ->
            bridge.pdfEngine.unlock(file, pw, jobId, workDir, outputDir, onProgress)
        }
    }

    fun runLock(passwordInput: String, confirmInput: String, onClearPasswords: () -> Unit) {
        val file = _state.value.singleFile ?: return
        val pw = PasswordChars.from(passwordInput)
        val confirm = PasswordChars.from(confirmInput)
        onClearPasswords()
        try {
            if (pw.isEmpty) {
                _state.update { it.copy(error = UiMessage.PasswordRequired) }
                return
            }
            val a = pw.copyBuffer()
            val b = confirm.copyBuffer()
            val matches = a.contentEquals(b)
            a.fill('\u0000')
            b.fill('\u0000')
            if (!matches) {
                _state.update { it.copy(error = UiMessage.PasswordMismatch) }
                return
            }
        } finally {
            confirm.wipe()
        }

        executeJob(
            toolId = TOOL_LOCK,
            inputSizes = listOf(file.sizeBytes),
            wipeAfter = listOf(pw),
        ) { jobId, workDir, outputDir, onProgress ->
            bridge.pdfEngine.lock(file, pw, jobId, workDir, outputDir, onProgress)
        }
    }

    private fun executeJob(
        toolId: String,
        inputSizes: List<Long>,
        wipeAfter: List<PasswordChars> = emptyList(),
        block: suspend (
            jobId: String,
            workDir: String,
            outputDir: String,
            onProgress: (io.github.aniketsinghwork.drakdu.core.JobProgress) -> Unit,
        ) -> PdfOperationResult,
    ) {
        clearPendingResult()
        _state.update { it.copy(error = null, notice = null) }
        scope.launch {
            try {
                val result = jobQueue.runHeavyJob(toolId, inputSizes, block)
                _state.update {
                    it.copy(
                        activeResult = result,
                        savedDestination = null,
                        scratchUsedBytes = bridge.scratchStorage.usedBytes(),
                        freeStorageBytes = bridge.freeStorageBytes(),
                    )
                }
            } catch (ex: DrakduException) {
                _state.update {
                    it.copy(
                        error = mapException(ex),
                        scratchUsedBytes = bridge.scratchStorage.usedBytes(),
                        freeStorageBytes = bridge.freeStorageBytes(),
                    )
                }
            } catch (_: Throwable) {
                _state.update {
                    it.copy(
                        error = UiMessage.IoFailure,
                        scratchUsedBytes = bridge.scratchStorage.usedBytes(),
                        freeStorageBytes = bridge.freeStorageBytes(),
                    )
                }
            } finally {
                wipeAfter.forEach { it.wipe() }
            }
        }
    }

    fun saveActiveResult() {
        val result = _state.value.activeResult ?: return
        scope.launch {
            when (val saved = bridge.saveOutputs(result.outputs)) {
                is SaveResult.Saved -> {
                    historyStore.record(
                        fileName = result.outputs.firstOrNull()?.suggestedName.orEmpty(),
                        toolId = result.toolId,
                        completedAtEpochMillis = bridge.currentEpochMillis(),
                    )
                    jobQueue.releaseJobOutputs(result.jobId)
                    _state.update {
                        it.copy(
                            savedDestination = saved.displayDestination,
                            recentFiles = historyStore.list(),
                            scratchUsedBytes = bridge.scratchStorage.usedBytes(),
                            freeStorageBytes = bridge.freeStorageBytes(),
                            error = null,
                        )
                    }
                }
                SaveResult.Cancelled -> Unit
                is SaveResult.Failed -> {
                    _state.update { it.copy(error = UiMessage.SaveFailed(saved.reason)) }
                }
            }
        }
    }

    fun discardActiveResult() {
        clearPendingResult()
        _state.update {
            it.copy(
                scratchUsedBytes = bridge.scratchStorage.usedBytes(),
                freeStorageBytes = bridge.freeStorageBytes(),
            )
        }
    }

    private fun clearPendingResult() {
        val previous = _state.value.activeResult
        if (previous != null) {
            jobQueue.releaseJobOutputs(previous.jobId)
        }
        _state.update { it.copy(activeResult = null, savedDestination = null) }
    }

    private fun loadThemeMode(): ThemeMode {
        val raw = bridge.preferences.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        return ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
    }

    private fun mapException(ex: DrakduException): UiMessage = when (ex) {
        is DrakduException.InsufficientSpace -> UiMessage.InsufficientSpace(
            requiredBytes = ex.requiredBytes,
            freeBytes = ex.freeBytes,
            shortfallBytes = ex.shortfallBytes,
        )
        is DrakduException.WrongPassword -> UiMessage.WrongPassword
        is DrakduException.PasswordRequired -> UiMessage.PasswordRequired
        is DrakduException.NotEncrypted -> UiMessage.NotEncrypted
        is DrakduException.InvalidPageRange -> UiMessage.InvalidRange(ex.detail)
        is DrakduException.CorruptOrUnsupportedPdf -> UiMessage.CorruptPdf
        is DrakduException.Cancelled -> UiMessage.Cancelled
        is DrakduException.IoFailure -> UiMessage.IoFailure
        is DrakduException.PlatformUnsupported -> UiMessage.PlatformIosPending
    }

    companion object {
        const val TOOL_MERGE = "merge"
        const val TOOL_SPLIT = "split"
        const val TOOL_COMPRESS = "compress"
        const val TOOL_UNLOCK = "unlock"
        const val TOOL_LOCK = "lock"
        private const val KEY_THEME_MODE = "theme_mode"
    }
}

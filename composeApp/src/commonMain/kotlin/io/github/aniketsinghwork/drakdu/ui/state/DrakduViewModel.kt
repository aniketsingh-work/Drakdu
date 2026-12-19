package io.github.aniketsinghwork.drakdu.ui.state

import io.github.aniketsinghwork.drakdu.core.ChecklistItem
import io.github.aniketsinghwork.drakdu.core.CompressMode
import io.github.aniketsinghwork.drakdu.core.CompressOptions
import io.github.aniketsinghwork.drakdu.core.DeviceTier
import io.github.aniketsinghwork.drakdu.core.DeviceTierClassifier
import io.github.aniketsinghwork.drakdu.core.DiskPreflight
import io.github.aniketsinghwork.drakdu.core.DrakduException
import io.github.aniketsinghwork.drakdu.core.DrawerCategory
import io.github.aniketsinghwork.drakdu.core.HistoryEntry
import io.github.aniketsinghwork.drakdu.core.HistoryStore
import io.github.aniketsinghwork.drakdu.core.InstalledPackRecord
import io.github.aniketsinghwork.drakdu.core.JobQueue
import io.github.aniketsinghwork.drakdu.core.JobQueueState
import io.github.aniketsinghwork.drakdu.core.KnowledgeArticle
import io.github.aniketsinghwork.drakdu.core.KnowledgeLibrary
import io.github.aniketsinghwork.drakdu.core.LocalNote
import io.github.aniketsinghwork.drakdu.core.ModuleFilter
import io.github.aniketsinghwork.drakdu.core.NotesAndChecklistStore
import io.github.aniketsinghwork.drakdu.core.PackImportResult
import io.github.aniketsinghwork.drakdu.core.PackManager
import io.github.aniketsinghwork.drakdu.core.PasswordChars
import io.github.aniketsinghwork.drakdu.core.PdfInspectInfo
import io.github.aniketsinghwork.drakdu.core.PdfOperationResult
import io.github.aniketsinghwork.drakdu.core.PickedFile
import io.github.aniketsinghwork.drakdu.core.PreflightResult
import io.github.aniketsinghwork.drakdu.core.Sha256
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
    LOCAL_AI,
    NETWORK,
    PDF_STUDIO,
    KNOWLEDGE_LIST,
    WIKIPEDIA_READER,
    NOTES,
    CONVERTER,
    TEXT_TOOLS,
    CALCULATOR,
    QR_TOOL,
    FILE_TOOLS,
    MERGE,
    SPLIT,
    COMPRESS,
    SECURITY,
    SETTINGS,
}

enum class PdfStudioTab {
    COMPRESS,
    SPLIT,
    MERGE,
    ROTATE,
    SECURITY,
    TEXT,
    IMAGES,
}

sealed interface PackFeedback {
    data class Installed(val title: String, val articleCount: Int) : PackFeedback
    data object ChecksumMismatch : PackFeedback
    data object SizeMismatch : PackFeedback
    data class UnsupportedSchema(val version: Int) : PackFeedback
    data object InvalidFormat : PackFeedback
    data object TooLarge : PackFeedback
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
    val backStack: List<DrakduScreen> = emptyList(),
    val lastNavWasPop: Boolean = false,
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
    val activePdfTab: PdfStudioTab = PdfStudioTab.COMPRESS,
    val pdfThumbnails: Map<Int, ByteArray> = emptyMap(),
    val pdfViewerOpen: Boolean = false,
    val pdfViewerPageIndex: Int = 0,
    val pdfViewerPageBytes: ByteArray? = null,
    val pdfRotateDegrees: Int = 90,
    val extractedPdfText: String? = null,
    val extractedPdfBusy: Boolean = false,
    val openCategory: DrawerCategory? = null,
    val categoryOriginFractionX: Float = 0.5f,
    val categoryOriginFractionY: Float = 0.4f,
    val showAddModules: Boolean = false,
    val moduleFilter: ModuleFilter = ModuleFilter.ALL,
    val drawerSearchQuery: String = "",
    val moduleSearchQuery: String = "",
    val wikiBookmarked: Boolean = false,
    val wikiTextScaleStep: Int = 1,
    val activeArticleId: String = "solar-still",
    val knowledgeSearchQuery: String = "",
    val bookmarkedArticleIds: Set<String> = emptySet(),
    val installedPacks: List<InstalledPackRecord> = emptyList(),
    val importedArticles: List<KnowledgeArticle> = emptyList(),
    val packFeedback: PackFeedback? = null,
    val notes: List<LocalNote> = emptyList(),
    val checklist: List<ChecklistItem> = emptyList(),
    val openNotesOnChecklist: Boolean = false,
    val meshRelayEnabled: Boolean = false,
    val wifiDropEnabled: Boolean = false,
    val localHotspotEnabled: Boolean = false,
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
    private val packManager = PackManager(bridge.preferences)
    private val notesStore = NotesAndChecklistStore(bridge.preferences)
    val jobQueue = JobQueue(
        scratchStorage = bridge.scratchStorage,
        freeSpaceProvider = bridge::freeStorageBytes,
    )

    val jobState: StateFlow<JobQueueState> = jobQueue.state

    private val initialBookmarks: Set<String> = loadBookmarks()

    private val _state = MutableStateFlow(
        DrakduUiState(
            themeMode = loadThemeMode(),
            historyEnabled = historyStore.isEnabled,
            recentFiles = historyStore.list(),
            deviceTier = DeviceTierClassifier.classify(bridge.deviceProfile),
            scratchUsedBytes = bridge.scratchStorage.usedBytes(),
            freeStorageBytes = bridge.freeStorageBytes(),
            wikiBookmarked = "solar-still" in initialBookmarks,
            bookmarkedArticleIds = initialBookmarks,
            installedPacks = packManager.listInstalled(),
            importedArticles = packManager.loadImportedArticles(),
            notes = notesStore.loadNotes(),
            checklist = notesStore.loadChecklist(),
            meshRelayEnabled = bridge.preferences.getBoolean(KEY_MESH_RELAY, false),
            wifiDropEnabled = bridge.preferences.getBoolean(KEY_WIFI_DROP, false),
            localHotspotEnabled = bridge.preferences.getBoolean(KEY_LOCAL_HOTSPOT, false),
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
                    screen = DrakduScreen.PDF_STUDIO,
                    activePdfTab = PdfStudioTab.MERGE,
                    mergeFiles = incoming,
                    singleFile = incoming.first(),
                    singleInspect = null,
                    notice = UiMessage.IncomingShared(incoming.size),
                    error = null,
                )
            }
            inspectSingleFile(incoming.first())
        } else {
            val file = incoming.first()
            _state.update {
                it.copy(
                    screen = DrakduScreen.PDF_STUDIO,
                    activePdfTab = PdfStudioTab.COMPRESS,
                    singleFile = file,
                    mergeFiles = listOf(file),
                    singleInspect = null,
                    notice = UiMessage.IncomingShared(1),
                    error = null,
                )
            }
            inspectSingleFile(file)
        }
    }

    fun openPdfStudio(tab: PdfStudioTab = PdfStudioTab.COMPRESS) {
        if (jobState.value is JobQueueState.Running) return
        clearPendingResult()
        val prev = _state.value.screen
        _state.update {
            it.copy(
                screen = DrakduScreen.PDF_STUDIO,
                backStack = if (prev == DrakduScreen.PDF_STUDIO) it.backStack else it.backStack + prev,
                lastNavWasPop = false,
                activePdfTab = tab,
                openCategory = null,
                showAddModules = false,
                error = null,
                notice = null,
                freeStorageBytes = bridge.freeStorageBytes(),
            )
        }
    }

    fun setPdfStudioTab(tab: PdfStudioTab) {
        _state.update { it.copy(activePdfTab = tab, error = null) }
    }

    fun setPdfRotateDegrees(degrees: Int) {
        _state.update { it.copy(pdfRotateDegrees = degrees) }
    }

    fun openPdfViewer(pageIndex: Int = 0) {
        val file = _state.value.singleFile ?: return
        _state.update {
            it.copy(
                pdfViewerOpen = true,
                pdfViewerPageIndex = pageIndex,
                pdfViewerPageBytes = it.pdfThumbnails[pageIndex],
            )
        }
        loadViewerPage(file, pageIndex)
    }

    fun closePdfViewer() {
        _state.update { it.copy(pdfViewerOpen = false) }
    }

    fun stepPdfViewerPage(delta: Int) {
        val file = _state.value.singleFile ?: return
        val maxPages = (_state.value.singleInspect?.pageCount ?: 1).coerceAtLeast(1)
        val next = (_state.value.pdfViewerPageIndex + delta).coerceIn(0, maxPages - 1)
        if (next == _state.value.pdfViewerPageIndex && _state.value.pdfViewerPageBytes != null) return
        _state.update {
            it.copy(
                pdfViewerPageIndex = next,
                pdfViewerPageBytes = it.pdfThumbnails[next],
            )
        }
        loadViewerPage(file, next)
    }

    private fun loadViewerPage(file: PickedFile, pageIndex: Int) {
        scope.launch {
            val dir = bridge.scratchStorage.createWorkDir("viewer_$pageIndex")
            try {
                val bytes = bridge.pdfEngine.renderPagePreview(file, pageIndex, 1080, dir)
                _state.update { cur ->
                    if (cur.singleFile?.id == file.id && cur.pdfViewerPageIndex == pageIndex) {
                        cur.copy(pdfViewerPageBytes = bytes)
                    } else cur
                }
            } finally {
                bridge.scratchStorage.deleteWorkDir("viewer_$pageIndex")
            }
        }
    }

    private fun loadPdfThumbnails(file: PickedFile, pageCount: Int) {
        val count = pageCount.coerceIn(0, 8)
        if (count == 0) return
        scope.launch {
            val dir = bridge.scratchStorage.createWorkDir("thumbs")
            try {
                for (i in 0 until count) {
                    val bytes = bridge.pdfEngine.renderPagePreview(file, i, 240, dir) ?: continue
                    _state.update { cur ->
                        if (cur.singleFile?.id == file.id) {
                            cur.copy(pdfThumbnails = cur.pdfThumbnails + (i to bytes))
                        } else cur
                    }
                }
            } finally {
                bridge.scratchStorage.deleteWorkDir("thumbs")
            }
        }
    }

    fun openExternalPdf() {
        val file = _state.value.singleFile ?: return
        scope.launch {
            val opened = bridge.openExternalFile(file, "application/pdf")
            if (!opened) {
                _state.update { it.copy(error = UiMessage.IoFailure) }
            }
        }
    }

    fun runRotate(passwordInput: String, onClearPassword: () -> Unit) {
        val file = _state.value.singleFile ?: return
        val deg = _state.value.pdfRotateDegrees
        val pw = if (passwordInput.isNotEmpty()) PasswordChars.from(passwordInput) else null
        onClearPassword()
        executeJob(
            toolId = TOOL_ROTATE,
            inputSizes = listOf(file.sizeBytes),
            wipeAfter = listOfNotNull(pw),
        ) { jobId, workDir, outputDir, onProgress ->
            bridge.pdfEngine.rotate(file, deg, jobId, workDir, outputDir, pw, onProgress)
        }
    }

    fun runExtractText(passwordInput: String, onClearPassword: () -> Unit) {
        val file = _state.value.singleFile ?: return
        val pw = if (passwordInput.isNotEmpty()) PasswordChars.from(passwordInput) else null
        onClearPassword()
        _state.update { it.copy(extractedPdfBusy = true, error = null) }
        scope.launch {
            val dir = bridge.scratchStorage.createWorkDir("extract_txt")
            try {
                val text = bridge.pdfEngine.extractText(file, dir, pw)
                _state.update { it.copy(extractedPdfText = text, extractedPdfBusy = false) }
            } catch (ex: DrakduException) {
                _state.update { it.copy(extractedPdfBusy = false, error = mapException(ex)) }
            } catch (_: Throwable) {
                _state.update { it.copy(extractedPdfBusy = false, error = UiMessage.IoFailure) }
            } finally {
                pw?.wipe()
                bridge.scratchStorage.deleteWorkDir("extract_txt")
            }
        }
    }

    fun runExportImages(passwordInput: String, onClearPassword: () -> Unit) {
        val file = _state.value.singleFile ?: return
        val pw = if (passwordInput.isNotEmpty()) PasswordChars.from(passwordInput) else null
        onClearPassword()
        executeJob(
            toolId = TOOL_IMAGES,
            inputSizes = listOf(file.sizeBytes),
            wipeAfter = listOfNotNull(pw),
        ) { jobId, workDir, outputDir, onProgress ->
            bridge.pdfEngine.exportImages(file, jobId, workDir, outputDir, _state.value.deviceTier, pw, onProgress)
        }
    }

    suspend fun pickAndHashFile(): Pair<PickedFile, String?>? {
        val file = bridge.pickAnyFile() ?: return null
        val bytes = bridge.readFileBytes(file, 64 * 1024 * 1024) ?: return file to null
        return file to Sha256.digestHex(bytes)
    }

    /**
     * Chain operations without re-picking: load the first staging output as the new active PDF.
     */
    fun continueEditingOutput() {
        val result = _state.value.activeResult ?: return
        val first = result.outputs.firstOrNull() ?: return
        val nextFile = PickedFile(
            id = "out_${result.jobId}",
            displayName = first.suggestedName,
            sizeBytes = first.sizeBytes,
            uriOrPath = first.stagingPath,
        )
        _state.update {
            it.copy(
                singleFile = nextFile,
                singleInspect = null,
                mergeFiles = listOf(nextFile),
                activeResult = null,
                savedDestination = null,
                error = null,
                notice = null,
            )
        }
        inspectSingleFile(nextFile)
    }

    fun navigate(target: DrakduScreen) {
        if (jobState.value is JobQueueState.Running) return
        val current = _state.value.screen
        clearPendingResult()
        // Switching between primary dock tabs resets the stack cleanly without bloat.
        if (target in DOCK_SCREENS) {
            _state.update {
                it.copy(
                    screen = target,
                    backStack = if (target == DrakduScreen.HOME) emptyList() else listOf(DrakduScreen.HOME),
                    lastNavWasPop = false,
                    error = null,
                    notice = null,
                    openCategory = null,
                    showAddModules = false,
                    pdfViewerOpen = false,
                    scratchUsedBytes = bridge.scratchStorage.usedBytes(),
                    freeStorageBytes = bridge.freeStorageBytes(),
                )
            }
            return
        }
        if (target == current) {
            _state.update { it.copy(openCategory = null, showAddModules = false) }
            return
        }
        _state.update {
            it.copy(
                screen = target,
                backStack = it.backStack + current,
                lastNavWasPop = false,
                error = null,
                notice = null,
                openCategory = null,
                showAddModules = false,
                pdfViewerOpen = false,
                scratchUsedBytes = bridge.scratchStorage.usedBytes(),
                freeStorageBytes = bridge.freeStorageBytes(),
            )
        }
    }

    /**
     * Unified back handler: closes overlays first, then pops the real navigation back stack.
     * Returns true if consumed, false if already at root HOME.
     */
    fun navigateBack(): Boolean {
        val current = _state.value
        when {
            current.pdfViewerOpen -> {
                _state.update { it.copy(pdfViewerOpen = false) }
                return true
            }
            current.showAddModules -> {
                closeAddModules()
                return true
            }
            current.openCategory != null -> {
                closeCategoryDrawer()
                return true
            }
            jobState.value is JobQueueState.Running -> {
                cancelCurrentJob()
                return true
            }
            current.backStack.isNotEmpty() -> {
                val target = current.backStack.last()
                val rest = current.backStack.dropLast(1)
                clearPendingResult()
                _state.update {
                    it.copy(
                        screen = target,
                        backStack = rest,
                        lastNavWasPop = true,
                        error = null,
                        notice = null,
                    )
                }
                return true
            }
            current.screen != DrakduScreen.HOME -> {
                clearPendingResult()
                _state.update {
                    it.copy(
                        screen = DrakduScreen.HOME,
                        backStack = emptyList(),
                        lastNavWasPop = true,
                        error = null,
                        notice = null,
                    )
                }
                return true
            }
            else -> return false
        }
    }

    fun goHome() = navigate(DrakduScreen.HOME)

    fun openCategoryDrawer(
        category: DrawerCategory,
        originFractionX: Float = 0.5f,
        originFractionY: Float = 0.4f,
    ) {
        _state.update {
            it.copy(
                openCategory = category,
                categoryOriginFractionX = originFractionX.coerceIn(0.08f, 0.92f),
                categoryOriginFractionY = originFractionY.coerceIn(0.12f, 0.88f),
            )
        }
    }

    fun closeCategoryDrawer() {
        _state.update { it.copy(openCategory = null) }
    }

    fun openAddModules(filter: ModuleFilter = ModuleFilter.ALL) {
        _state.update {
            it.copy(
                openCategory = null,
                showAddModules = true,
                moduleFilter = filter,
                moduleSearchQuery = "",
                freeStorageBytes = bridge.freeStorageBytes(),
            )
        }
    }

    fun closeAddModules() {
        _state.update { it.copy(showAddModules = false, packFeedback = null) }
    }

    fun importLocalPack() {
        scope.launch {
            val picked = bridge.pickPackFile() ?: return@launch
            val raw = bridge.readSmallTextFile(picked)
            if (raw == null) {
                _state.update { it.copy(packFeedback = PackFeedback.TooLarge) }
                return@launch
            }
            when (val res = packManager.importPackJson(raw, bridge.currentEpochMillis())) {
                is PackImportResult.Installed -> {
                    _state.update {
                        it.copy(
                            installedPacks = packManager.listInstalled(),
                            importedArticles = packManager.loadImportedArticles(),
                            packFeedback = PackFeedback.Installed(res.record.title, res.record.articleCount),
                        )
                    }
                }
                is PackImportResult.ChecksumMismatch -> {
                    _state.update { it.copy(packFeedback = PackFeedback.ChecksumMismatch) }
                }
                is PackImportResult.SizeMismatch -> {
                    _state.update { it.copy(packFeedback = PackFeedback.SizeMismatch) }
                }
                is PackImportResult.UnsupportedSchema -> {
                    _state.update { it.copy(packFeedback = PackFeedback.UnsupportedSchema(res.schemaVersion)) }
                }
                is PackImportResult.InvalidFormat,
                is PackImportResult.UnsafeId,
                -> {
                    _state.update { it.copy(packFeedback = PackFeedback.InvalidFormat) }
                }
            }
        }
    }

    fun uninstallPack(packId: String) {
        if (packManager.uninstall(packId)) {
            _state.update {
                it.copy(
                    installedPacks = packManager.listInstalled(),
                    importedArticles = packManager.loadImportedArticles(),
                )
            }
        }
    }

    fun openArticle(articleId: String) {
        _state.update {
            it.copy(
                screen = DrakduScreen.WIKIPEDIA_READER,
                openCategory = null,
                showAddModules = false,
                activeArticleId = articleId,
                wikiBookmarked = articleId in it.bookmarkedArticleIds,
            )
        }
    }

    fun openKnowledgeList(initialQuery: String = "") {
        _state.update {
            it.copy(
                screen = DrakduScreen.KNOWLEDGE_LIST,
                openCategory = null,
                showAddModules = false,
                knowledgeSearchQuery = initialQuery,
            )
        }
    }

    fun setKnowledgeSearchQuery(query: String) {
        _state.update { it.copy(knowledgeSearchQuery = query) }
    }

    fun openNotes(startOnChecklist: Boolean = false) {
        _state.update {
            it.copy(
                screen = DrakduScreen.NOTES,
                openCategory = null,
                showAddModules = false,
                openNotesOnChecklist = startOnChecklist,
            )
        }
    }

    fun saveNote(title: String, body: String) {
        val cleanTitle = title.trim()
        val cleanBody = body.trim()
        if (cleanTitle.isEmpty() && cleanBody.isEmpty()) return
        val newNote = LocalNote(
            id = "note_${bridge.currentEpochMillis()}",
            title = cleanTitle.ifEmpty { cleanBody.lineSequence().first().take(40) },
            body = cleanBody,
            updatedAtEpochMillis = bridge.currentEpochMillis(),
        )
        val updated = listOf(newNote) + _state.value.notes
        notesStore.saveNotes(updated)
        _state.update { it.copy(notes = updated) }
    }

    fun deleteNote(noteId: String) {
        val updated = _state.value.notes.filterNot { it.id == noteId }
        notesStore.saveNotes(updated)
        _state.update { it.copy(notes = updated) }
    }

    fun toggleChecklistItem(itemId: String) {
        val updated = _state.value.checklist.map {
            if (it.id == itemId) it.copy(checked = !it.checked) else it
        }
        notesStore.saveChecklist(updated)
        _state.update { it.copy(checklist = updated) }
    }

    fun addChecklistItem(label: String) {
        val clean = label.trim()
        if (clean.isEmpty()) return
        val updated = _state.value.checklist + ChecklistItem(
            id = "chk_${bridge.currentEpochMillis()}",
            label = clean,
            checked = false,
        )
        notesStore.saveChecklist(updated)
        _state.update { it.copy(checklist = updated) }
    }

    fun deleteChecklistItem(itemId: String) {
        val updated = _state.value.checklist.filterNot { it.id == itemId }
        notesStore.saveChecklist(updated)
        _state.update { it.copy(checklist = updated) }
    }

    fun resetChecklist() {
        val defaults = NotesAndChecklistStore.defaultChecklist()
        notesStore.saveChecklist(defaults)
        _state.update { it.copy(checklist = defaults) }
    }

    fun clearCompletedChecklist() {
        val remaining = _state.value.checklist.filterNot { it.checked }
        notesStore.saveChecklist(remaining)
        _state.update { it.copy(checklist = remaining) }
    }

    fun setModuleFilter(filter: ModuleFilter) {
        _state.update { it.copy(moduleFilter = filter) }
    }

    fun setDrawerSearchQuery(query: String) {
        _state.update { it.copy(drawerSearchQuery = query) }
    }

    fun setModuleSearchQuery(query: String) {
        _state.update { it.copy(moduleSearchQuery = query) }
    }

    fun toggleWikiBookmark() {
        val id = _state.value.activeArticleId
        val next = _state.value.bookmarkedArticleIds.toMutableSet()
        val added = if (id in next) {
            next.remove(id)
            false
        } else {
            next.add(id)
            true
        }
        bridge.preferences.putString(KEY_WIKI_BOOKMARKS, next.joinToString("\n"))
        bridge.preferences.putBoolean(KEY_WIKI_BOOKMARKED, "solar-still" in next)
        _state.update { it.copy(bookmarkedArticleIds = next, wikiBookmarked = added) }
    }

    private fun loadBookmarks(): Set<String> {
        val raw = bridge.preferences.getString(KEY_WIKI_BOOKMARKS, "")
        if (raw.isNotBlank()) return raw.lines().filter { it.isNotBlank() }.toSet()
        return if (bridge.preferences.getBoolean(KEY_WIKI_BOOKMARKED, false)) {
            setOf("solar-still")
        } else {
            emptySet()
        }
    }

    fun cycleWikiTextScale() {
        _state.update { it.copy(wikiTextScaleStep = (it.wikiTextScaleStep + 1) % 3) }
    }

    fun setMeshRelayEnabled(enabled: Boolean) {
        bridge.preferences.putBoolean(KEY_MESH_RELAY, enabled)
        _state.update { it.copy(meshRelayEnabled = enabled) }
    }

    fun setWifiDropEnabled(enabled: Boolean) {
        bridge.preferences.putBoolean(KEY_WIFI_DROP, enabled)
        _state.update { it.copy(wifiDropEnabled = enabled) }
    }

    fun setLocalHotspotEnabled(enabled: Boolean) {
        bridge.preferences.putBoolean(KEY_LOCAL_HOTSPOT, enabled)
        _state.update { it.copy(localHotspotEnabled = enabled) }
    }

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
                val nextMerge = if (it.mergeFiles.isEmpty()) listOf(picked) else it.mergeFiles
                it.copy(
                    singleFile = picked,
                    mergeFiles = nextMerge,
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
                        current.copy(
                            singleInspect = info,
                            pdfThumbnails = emptyMap(),
                            extractedPdfText = null,
                        )
                    } else {
                        current
                    }
                }
                if (!info.isEncrypted && info.pageCount > 0) {
                    loadPdfThumbnails(file, info.pageCount)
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
        const val TOOL_ROTATE = "rotate"
        const val TOOL_IMAGES = "pdf_to_images"
        private val DOCK_SCREENS = setOf(DrakduScreen.HOME, DrakduScreen.LOCAL_AI, DrakduScreen.NETWORK)
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_WIKI_BOOKMARKED = "wiki_solar_bookmarked"
        private const val KEY_WIKI_BOOKMARKS = "wiki_bookmarks_v1"
        private const val KEY_MESH_RELAY = "net_mesh_relay"
        private const val KEY_WIFI_DROP = "net_wifi_drop"
        private const val KEY_LOCAL_HOTSPOT = "net_local_hotspot"
    }
}

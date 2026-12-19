package io.github.aniketsinghwork.drakdu

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import io.github.aniketsinghwork.drakdu.platform.DrakduBackHandler
import io.github.aniketsinghwork.drakdu.platform.PlatformBridge
import io.github.aniketsinghwork.drakdu.ui.screens.AddModulesSheet
import io.github.aniketsinghwork.drakdu.ui.screens.CalculatorScreen
import io.github.aniketsinghwork.drakdu.ui.screens.CategoryDrawerOverlay
import io.github.aniketsinghwork.drakdu.ui.screens.CompressScreen
import io.github.aniketsinghwork.drakdu.ui.screens.ConverterScreen
import io.github.aniketsinghwork.drakdu.ui.screens.FileToolsScreen
import io.github.aniketsinghwork.drakdu.ui.screens.HomeScreen
import io.github.aniketsinghwork.drakdu.ui.screens.KnowledgeListScreen
import io.github.aniketsinghwork.drakdu.ui.screens.LocalAiScreen
import io.github.aniketsinghwork.drakdu.ui.screens.MergeScreen
import io.github.aniketsinghwork.drakdu.ui.screens.NetworkScreen
import io.github.aniketsinghwork.drakdu.ui.screens.NotesScreen
import io.github.aniketsinghwork.drakdu.ui.screens.PdfStudioScreen
import io.github.aniketsinghwork.drakdu.ui.screens.PhotoCompressScreen
import io.github.aniketsinghwork.drakdu.ui.screens.QrToolScreen
import io.github.aniketsinghwork.drakdu.ui.screens.SecurityScreen
import io.github.aniketsinghwork.drakdu.ui.screens.SettingsScreen
import io.github.aniketsinghwork.drakdu.ui.screens.SplitScreen
import io.github.aniketsinghwork.drakdu.ui.screens.TextToolsScreen
import io.github.aniketsinghwork.drakdu.ui.screens.WikipediaReaderScreen
import io.github.aniketsinghwork.drakdu.ui.state.DrakduScreen
import io.github.aniketsinghwork.drakdu.ui.state.DrakduViewModel
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme

private val dockOrder = mapOf(
    DrakduScreen.HOME to 0,
    DrakduScreen.LOCAL_AI to 1,
    DrakduScreen.NETWORK to 2,
)

@Composable
fun DrakduApp(bridge: PlatformBridge) {
    val scope = rememberCoroutineScope()
    val viewModel = remember(bridge) { DrakduViewModel(bridge, scope) }
    val state by viewModel.state.collectAsState()
    val jobState by viewModel.jobState.collectAsState()

    val canGoBack = state.pdfViewerOpen ||
        state.showAddModules ||
        state.openCategory != null ||
        state.backStack.isNotEmpty() ||
        state.screen != DrakduScreen.HOME

    // Real Android hardware/gesture back interception obeying overlay + back-stack order.
    DrakduBackHandler(enabled = canGoBack) {
        viewModel.navigateBack()
    }

    DrakduTheme(
        themeMode = state.themeMode,
        reducedMotion = bridge.reducedMotion,
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = state.screen,
                transitionSpec = {
                    if (bridge.reducedMotion) {
                        fadeIn(snap()) togetherWith fadeOut(snap())
                    } else {
                        val fromIdx = dockOrder[initialState]
                        val toIdx = dockOrder[targetState]
                        if (fromIdx != null && toIdx != null && fromIdx != toIdx) {
                            // Crisp iOS cross-slide across primary dock tabs
                            val dir = if (toIdx > fromIdx) 1 else -1
                            (fadeIn(tween(240)) + slideInHorizontally(
                                spring(dampingRatio = 0.88f, stiffness = 360f),
                            ) { (it / 4) * dir }) togetherWith
                                (fadeOut(tween(170)) + slideOutHorizontally(tween(220)) { -(it / 5) * dir })
                        } else if (state.lastNavWasPop) {
                            // Authentic iOS pop transition (slides back toward end)
                            (fadeIn(tween(200)) + slideInHorizontally(tween(240)) { -it / 5 }) togetherWith
                                (fadeOut(tween(160)) + slideOutHorizontally(tween(240)) { it / 2 })
                        } else {
                            // Authentic iOS push transition (slides in from end)
                            (fadeIn(tween(200)) + slideInHorizontally(
                                spring(dampingRatio = 0.88f, stiffness = 360f),
                            ) { it / 3 }) togetherWith
                                (fadeOut(tween(140)) + slideOutHorizontally(tween(220)) { -it / 6 })
                        }
                    }
                },
                label = "nav-stack-transition",
            ) { screen ->
                when (screen) {
                    DrakduScreen.HOME -> HomeScreen(
                        state = state,
                        onOpenScreen = viewModel::navigate,
                        onOpenCategory = viewModel::openCategoryDrawer,
                        onOpenAddModules = viewModel::openAddModules,
                        onSearchChange = viewModel::setDrawerSearchQuery,
                        onQuickOpen = viewModel::pickQuickOpenFiles,
                        onOpenPdfStudio = viewModel::openPdfStudio,
                        onOpenArticle = viewModel::openArticle,
                        onOpenNotes = viewModel::openNotes,
                        onOpenConverter = viewModel::openConverter,
                        onExportEmergencyCard = viewModel::exportEmergencyCardPdf,
                    )
                    DrakduScreen.LOCAL_AI -> LocalAiScreen(
                        onOpenScreen = viewModel::navigate,
                        onOpenAddModules = viewModel::openAddModules,
                    )
                    DrakduScreen.NETWORK -> NetworkScreen(
                        state = state,
                        onOpenScreen = viewModel::navigate,
                        onOpenAddModules = viewModel::openAddModules,
                        onSetMeshRelay = viewModel::setMeshRelayEnabled,
                        onSetWifiDrop = viewModel::setWifiDropEnabled,
                        onSetLocalHotspot = viewModel::setLocalHotspotEnabled,
                    )
                    DrakduScreen.PDF_STUDIO -> PdfStudioScreen(
                        state = state,
                        jobState = jobState,
                        onBack = viewModel::navigateBack,
                        onSelectTab = viewModel::setPdfStudioTab,
                        onPickSingle = viewModel::pickSingleFile,
                        onAddMergeFiles = viewModel::addMergeFiles,
                        onMoveMergeFile = viewModel::moveMergeFile,
                        onRemoveMergeFile = viewModel::removeMergeFile,
                        onSetCompressMode = viewModel::setCompressMode,
                        onSetSharpPreset = viewModel::setSharpPreset,
                        onSetUseTargetKb = viewModel::setUseTargetKb,
                        onSetTargetKbText = viewModel::setTargetKbText,
                        onSetSplitMode = viewModel::setSplitMode,
                        onSetSplitRangeText = viewModel::setSplitRangeText,
                        onSetRotateDegrees = viewModel::setPdfRotateDegrees,
                        onSetSecurityMode = viewModel::setSecurityMode,
                        onOpenViewer = viewModel::openPdfViewer,
                        onCloseViewer = viewModel::closePdfViewer,
                        onStepViewerPage = viewModel::stepPdfViewerPage,
                        onOpenExternal = viewModel::openExternalPdf,
                        onRunCompress = viewModel::runCompress,
                        onRunSplit = viewModel::runSplit,
                        onRunMerge = viewModel::runMerge,
                        onRunRotate = viewModel::runRotate,
                        onRunExtractText = viewModel::runExtractText,
                        onRunExportImages = viewModel::runExportImages,
                        onRunUnlock = viewModel::runUnlock,
                        onRunLock = viewModel::runLock,
                        onAddImagesForPdf = viewModel::pickImagesForPdf,
                        onMoveImageForPdf = viewModel::moveImageForPdf,
                        onRemoveImageForPdf = viewModel::removeImageForPdf,
                        onSetImagesFit = viewModel::setImagesToPdfFit,
                        onRunImagesToPdf = viewModel::runImagesToPdf,
                        onMoveOrganizerPage = viewModel::moveOrganizerPage,
                        onRotateOrganizerPage = viewModel::rotateOrganizerPage,
                        onDeleteOrganizerPage = viewModel::deleteOrganizerPage,
                        onRestoreOrganizerPages = viewModel::restoreOrganizerPages,
                        onRunOrganizePages = viewModel::runOrganizePages,
                        onPickDocx = viewModel::pickDocxFile,
                        onSetWatermarkText = viewModel::setWatermarkText,
                        onSetWatermarkRange = viewModel::setWatermarkRangeText,
                        onSetPageNumPosition = viewModel::setPageNumPosition,
                        onSetPageNumFormat = viewModel::setPageNumFormat,
                        onSetPageNumSkipFirst = viewModel::setPageNumSkipFirst,
                        onAddRedactionRect = viewModel::addRedactionRect,
                        onRemoveRedactionRect = viewModel::removeRedactionRect,
                        onClearRedactions = viewModel::clearRedactions,
                        onRunWatermark = viewModel::runWatermark,
                        onRunPageNumbers = viewModel::runPageNumbers,
                        onRunRedact = viewModel::runRedact,
                        onRunDocxToPdf = viewModel::runDocxToPdf,
                        onCancel = viewModel::cancelCurrentJob,
                        onSave = viewModel::saveActiveResult,
                        onContinueEditing = viewModel::continueEditingOutput,
                        onDiscard = viewModel::discardActiveResult,
                    )
                    DrakduScreen.KNOWLEDGE_LIST -> KnowledgeListScreen(
                        state = state,
                        onBack = viewModel::navigateBack,
                        onSearchChange = viewModel::setKnowledgeSearchQuery,
                        onOpenArticle = viewModel::openArticle,
                        onOpenAddModules = viewModel::openAddModules,
                    )
                    DrakduScreen.WIKIPEDIA_READER -> WikipediaReaderScreen(
                        state = state,
                        onBack = viewModel::navigateBack,
                        onOpenSearch = { viewModel.openKnowledgeList() },
                        onToggleBookmark = viewModel::toggleWikiBookmark,
                        onCycleTextScale = viewModel::cycleWikiTextScale,
                        onOpenAddModules = viewModel::openAddModules,
                    )
                    DrakduScreen.NOTES -> NotesScreen(
                        state = state,
                        onBack = viewModel::navigateBack,
                        onSaveNote = viewModel::saveNote,
                        onDeleteNote = viewModel::deleteNote,
                        onToggleChecklist = viewModel::toggleChecklistItem,
                        onAddChecklist = viewModel::addChecklistItem,
                        onDeleteChecklist = viewModel::deleteChecklistItem,
                        onResetChecklist = viewModel::resetChecklist,
                        onClearCompletedChecklist = viewModel::clearCompletedChecklist,
                        onExportMarkdown = viewModel::exportNotesMarkdown,
                        onImportMarkdown = viewModel::importNotesMarkdown,
                        onExportEmergencyCard = viewModel::exportEmergencyCardPdf,
                    )
                    DrakduScreen.CONVERTER -> ConverterScreen(
                        initialCategory = state.selectedUnitCategory,
                        onSelectCategory = viewModel::setSelectedUnitCategory,
                        onBack = viewModel::navigateBack,
                    )
                    DrakduScreen.TEXT_TOOLS -> TextToolsScreen(
                        onBack = viewModel::navigateBack,
                    )
                    DrakduScreen.CALCULATOR -> CalculatorScreen(
                        onBack = viewModel::navigateBack,
                    )
                    DrakduScreen.QR_TOOL -> QrToolScreen(
                        state = state,
                        onBack = viewModel::navigateBack,
                        onSavePng = viewModel::saveQrPng,
                    )
                    DrakduScreen.FILE_TOOLS -> FileToolsScreen(
                        onBack = viewModel::navigateBack,
                        onPickAndHash = viewModel::pickAndHashFile,
                    )
                    DrakduScreen.PHOTO_COMPRESS -> PhotoCompressScreen(
                        state = state,
                        jobState = jobState,
                        onBack = viewModel::navigateBack,
                        onPickPhoto = viewModel::pickPhotoFile,
                        onSetFormat = viewModel::setPhotoFormat,
                        onSetPreset = viewModel::setPhotoPreset,
                        onSetCustomWidth = viewModel::setPhotoCustomWidthText,
                        onSetCustomHeight = viewModel::setPhotoCustomHeightText,
                        onSetTargetKb = viewModel::setPhotoTargetKbText,
                        onRunCompress = viewModel::runPhotoCompress,
                        onCancel = viewModel::cancelCurrentJob,
                        onSave = viewModel::saveActiveResult,
                        onDiscard = viewModel::discardActiveResult,
                    )
                    DrakduScreen.MERGE -> MergeScreen(
                        state = state,
                        jobState = jobState,
                        onBack = viewModel::navigateBack,
                        onAddFiles = viewModel::addMergeFiles,
                        onMoveFile = viewModel::moveMergeFile,
                        onRemoveFile = viewModel::removeMergeFile,
                        onRunMerge = viewModel::runMerge,
                        onCancel = viewModel::cancelCurrentJob,
                        onSave = viewModel::saveActiveResult,
                        onDiscard = viewModel::discardActiveResult,
                    )
                    DrakduScreen.SPLIT -> SplitScreen(
                        state = state,
                        jobState = jobState,
                        onBack = viewModel::navigateBack,
                        onPickFile = viewModel::pickSingleFile,
                        onSetMode = viewModel::setSplitMode,
                        onSetRangeText = viewModel::setSplitRangeText,
                        onRunSplit = viewModel::runSplit,
                        onCancel = viewModel::cancelCurrentJob,
                        onSave = viewModel::saveActiveResult,
                        onDiscard = viewModel::discardActiveResult,
                    )
                    DrakduScreen.COMPRESS -> CompressScreen(
                        state = state,
                        jobState = jobState,
                        onBack = viewModel::navigateBack,
                        onPickFile = viewModel::pickSingleFile,
                        onSetMode = viewModel::setCompressMode,
                        onSetSharpPreset = viewModel::setSharpPreset,
                        onSetUseTargetKb = viewModel::setUseTargetKb,
                        onSetTargetKbText = viewModel::setTargetKbText,
                        onRunCompress = viewModel::runCompress,
                        onCancel = viewModel::cancelCurrentJob,
                        onSave = viewModel::saveActiveResult,
                        onDiscard = viewModel::discardActiveResult,
                    )
                    DrakduScreen.SECURITY -> SecurityScreen(
                        state = state,
                        jobState = jobState,
                        onBack = viewModel::navigateBack,
                        onPickFile = viewModel::pickSingleFile,
                        onSetMode = viewModel::setSecurityMode,
                        onRunUnlock = viewModel::runUnlock,
                        onRunLock = viewModel::runLock,
                        onCancel = viewModel::cancelCurrentJob,
                        onSave = viewModel::saveActiveResult,
                        onDiscard = viewModel::discardActiveResult,
                    )
                    DrakduScreen.SETTINGS -> SettingsScreen(
                        state = state,
                        profile = bridge.deviceProfile,
                        onBack = viewModel::navigateBack,
                        onSetTheme = viewModel::setThemeMode,
                        onSetHistoryEnabled = viewModel::setHistoryEnabled,
                        onClearHistory = viewModel::clearHistory,
                        onClearCache = viewModel::clearScratchCache,
                    )
                }
            }

            // True iOS SpringBoard folder-expand animation originating from the exact tapped card!
            val folderOrigin = TransformOrigin(state.categoryOriginFractionX, state.categoryOriginFractionY)
            AnimatedVisibility(
                visible = state.openCategory != null,
                enter = if (bridge.reducedMotion) fadeIn(snap())
                else fadeIn(tween(200)) + scaleIn(
                    animationSpec = spring(dampingRatio = 0.78f, stiffness = 340f),
                    initialScale = 0.36f,
                    transformOrigin = folderOrigin,
                ),
                exit = if (bridge.reducedMotion) fadeOut(snap())
                else fadeOut(tween(170)) + scaleOut(
                    animationSpec = tween(200),
                    targetScale = 0.38f,
                    transformOrigin = folderOrigin,
                ),
            ) {
                state.openCategory?.let { category ->
                    CategoryDrawerOverlay(
                        category = category,
                        onClose = viewModel::closeCategoryDrawer,
                        onOpenScreen = viewModel::navigate,
                        onOpenPdfStudio = viewModel::openPdfStudio,
                        onOpenArticle = viewModel::openArticle,
                        onOpenKnowledgeList = { viewModel.openKnowledgeList() },
                        onOpenNotes = viewModel::openNotes,
                        onOpenAddModules = viewModel::openAddModules,
                        onQuickOpenPdf = viewModel::pickQuickOpenFiles,
                        onExportEmergencyCard = viewModel::exportEmergencyCardPdf,
                    )
                }
            }

            // Full-bleed iOS modal sheet for installing offline modules ("+")
            AnimatedVisibility(
                visible = state.showAddModules,
                enter = if (bridge.reducedMotion) fadeIn(snap())
                else fadeIn(tween(200)) + slideInVertically(
                    animationSpec = spring(dampingRatio = 0.84f, stiffness = 340f),
                ) { it / 2 },
                exit = if (bridge.reducedMotion) fadeOut(snap())
                else fadeOut(tween(160)) + slideOutVertically(tween(200)) { it / 2 },
            ) {
                AddModulesSheet(
                    state = state,
                    onClose = viewModel::closeAddModules,
                    onSelectFilter = viewModel::setModuleFilter,
                    onSearchChange = viewModel::setModuleSearchQuery,
                    onImportLocalPack = viewModel::importLocalPack,
                    onUninstallPack = viewModel::uninstallPack,
                    onOpenBuiltInReader = { viewModel.openArticle("severe-bleeding") },
                )
            }
        }
    }
}

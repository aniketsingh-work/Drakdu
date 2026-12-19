package io.github.aniketsinghwork.drakdu

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import io.github.aniketsinghwork.drakdu.platform.PlatformBridge
import io.github.aniketsinghwork.drakdu.ui.screens.AddModulesSheet
import io.github.aniketsinghwork.drakdu.ui.screens.CategoryDrawerOverlay
import io.github.aniketsinghwork.drakdu.ui.screens.CompressScreen
import io.github.aniketsinghwork.drakdu.ui.screens.ConverterScreen
import io.github.aniketsinghwork.drakdu.ui.screens.HomeScreen
import io.github.aniketsinghwork.drakdu.ui.screens.KnowledgeListScreen
import io.github.aniketsinghwork.drakdu.ui.screens.LocalAiScreen
import io.github.aniketsinghwork.drakdu.ui.screens.MergeScreen
import io.github.aniketsinghwork.drakdu.ui.screens.NetworkScreen
import io.github.aniketsinghwork.drakdu.ui.screens.NotesScreen
import io.github.aniketsinghwork.drakdu.ui.screens.SecurityScreen
import io.github.aniketsinghwork.drakdu.ui.screens.SettingsScreen
import io.github.aniketsinghwork.drakdu.ui.screens.SplitScreen
import io.github.aniketsinghwork.drakdu.ui.screens.WikipediaReaderScreen
import io.github.aniketsinghwork.drakdu.ui.state.DrakduScreen
import io.github.aniketsinghwork.drakdu.ui.state.DrakduViewModel
import io.github.aniketsinghwork.drakdu.ui.theme.CalmMotion
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme

@Composable
fun DrakduApp(bridge: PlatformBridge) {
    val scope = rememberCoroutineScope()
    val viewModel = remember(bridge) { DrakduViewModel(bridge, scope) }
    val state by viewModel.state.collectAsState()
    val jobState by viewModel.jobState.collectAsState()

    DrakduTheme(
        themeMode = state.themeMode,
        reducedMotion = bridge.reducedMotion,
    ) {
        val transitionMs = if (bridge.reducedMotion) 0 else CalmMotion.STANDARD_MS

        Box(modifier = Modifier.fillMaxSize()) {
            Crossfade(
                targetState = state.screen,
                animationSpec = tween(durationMillis = transitionMs),
                label = "screen-crossfade",
            ) { screen ->
                when (screen) {
                    DrakduScreen.HOME -> HomeScreen(
                        state = state,
                        onOpenScreen = viewModel::navigate,
                        onOpenCategory = viewModel::openCategoryDrawer,
                        onOpenAddModules = viewModel::openAddModules,
                        onSearchChange = viewModel::setDrawerSearchQuery,
                        onQuickOpen = viewModel::pickQuickOpenFiles,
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
                    DrakduScreen.KNOWLEDGE_LIST -> KnowledgeListScreen(
                        state = state,
                        onBack = viewModel::goHome,
                        onSearchChange = viewModel::setKnowledgeSearchQuery,
                        onOpenArticle = viewModel::openArticle,
                        onOpenAddModules = viewModel::openAddModules,
                    )
                    DrakduScreen.WIKIPEDIA_READER -> WikipediaReaderScreen(
                        state = state,
                        onBack = { viewModel.openKnowledgeList(state.knowledgeSearchQuery) },
                        onOpenSearch = { viewModel.openKnowledgeList() },
                        onToggleBookmark = viewModel::toggleWikiBookmark,
                        onCycleTextScale = viewModel::cycleWikiTextScale,
                        onOpenAddModules = viewModel::openAddModules,
                    )
                    DrakduScreen.NOTES -> NotesScreen(
                        state = state,
                        onBack = viewModel::goHome,
                        onSaveNote = viewModel::saveNote,
                        onDeleteNote = viewModel::deleteNote,
                        onToggleChecklist = viewModel::toggleChecklistItem,
                        onAddChecklist = viewModel::addChecklistItem,
                        onDeleteChecklist = viewModel::deleteChecklistItem,
                        onResetChecklist = viewModel::resetChecklist,
                    )
                    DrakduScreen.CONVERTER -> ConverterScreen(
                        onBack = viewModel::goHome,
                    )
                    DrakduScreen.MERGE -> MergeScreen(
                        state = state,
                        jobState = jobState,
                        onBack = viewModel::goHome,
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
                        onBack = viewModel::goHome,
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
                        onBack = viewModel::goHome,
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
                        onBack = viewModel::goHome,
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
                        onBack = viewModel::goHome,
                        onSetTheme = viewModel::setThemeMode,
                        onSetHistoryEnabled = viewModel::setHistoryEnabled,
                        onClearHistory = viewModel::clearHistory,
                        onClearCache = viewModel::clearScratchCache,
                    )
                }
            }

            // Frosted expanded category drawer overlay (App Library folder open)
            AnimatedVisibility(
                visible = state.openCategory != null,
                enter = fadeIn(tween(transitionMs)) + scaleIn(tween(transitionMs), initialScale = 0.94f),
                exit = fadeOut(tween(transitionMs)) + scaleOut(tween(transitionMs), targetScale = 0.94f),
            ) {
                state.openCategory?.let { category ->
                    CategoryDrawerOverlay(
                        category = category,
                        onClose = viewModel::closeCategoryDrawer,
                        onOpenScreen = viewModel::navigate,
                        onOpenArticle = viewModel::openArticle,
                        onOpenKnowledgeList = { viewModel.openKnowledgeList() },
                        onOpenNotes = viewModel::openNotes,
                        onOpenAddModules = viewModel::openAddModules,
                        onQuickOpenPdf = viewModel::pickQuickOpenFiles,
                    )
                }
            }

            // Full-bleed iOS modal sheet for installing offline modules ("+")
            AnimatedVisibility(
                visible = state.showAddModules,
                enter = fadeIn(tween(transitionMs)) + slideInVertically(tween(transitionMs)) { it / 6 },
                exit = fadeOut(tween(transitionMs)) + slideOutVertically(tween(transitionMs)) { it / 6 },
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

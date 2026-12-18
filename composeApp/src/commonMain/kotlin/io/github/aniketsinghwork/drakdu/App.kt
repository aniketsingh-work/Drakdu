package io.github.aniketsinghwork.drakdu

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import io.github.aniketsinghwork.drakdu.platform.PlatformBridge
import io.github.aniketsinghwork.drakdu.ui.screens.CompressScreen
import io.github.aniketsinghwork.drakdu.ui.screens.HomeScreen
import io.github.aniketsinghwork.drakdu.ui.screens.MergeScreen
import io.github.aniketsinghwork.drakdu.ui.screens.SecurityScreen
import io.github.aniketsinghwork.drakdu.ui.screens.SettingsScreen
import io.github.aniketsinghwork.drakdu.ui.screens.SplitScreen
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
        Crossfade(
            targetState = state.screen,
            animationSpec = tween(durationMillis = transitionMs),
            label = "screen-crossfade",
        ) { screen ->
            when (screen) {
                DrakduScreen.HOME -> HomeScreen(
                    state = state,
                    onOpenScreen = viewModel::navigate,
                    onQuickOpen = viewModel::pickQuickOpenFiles,
                    onClearHistory = viewModel::clearHistory,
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
    }
}

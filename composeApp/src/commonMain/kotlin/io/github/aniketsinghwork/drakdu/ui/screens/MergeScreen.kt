package io.github.aniketsinghwork.drakdu.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.aniketsinghwork.drakdu.core.DiskPreflight
import io.github.aniketsinghwork.drakdu.core.JobQueueState
import io.github.aniketsinghwork.drakdu.core.PreflightResult
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.action_add_pdfs
import io.github.aniketsinghwork.drakdu.resources.dropzone_choose_hint
import io.github.aniketsinghwork.drakdu.resources.label_preflight_note
import io.github.aniketsinghwork.drakdu.resources.merge_cta
import io.github.aniketsinghwork.drakdu.resources.merge_empty_hint
import io.github.aniketsinghwork.drakdu.resources.merge_step_files
import io.github.aniketsinghwork.drakdu.resources.merge_subtitle
import io.github.aniketsinghwork.drakdu.resources.merge_title
import io.github.aniketsinghwork.drakdu.ui.components.CalloutTone
import io.github.aniketsinghwork.drakdu.ui.components.CalmCallout
import io.github.aniketsinghwork.drakdu.ui.components.CalmDropzoneCard
import io.github.aniketsinghwork.drakdu.ui.components.CalmFileRow
import io.github.aniketsinghwork.drakdu.ui.components.CalmIcons
import io.github.aniketsinghwork.drakdu.ui.components.CalmPrimaryButton
import io.github.aniketsinghwork.drakdu.ui.components.CalmProgressCard
import io.github.aniketsinghwork.drakdu.ui.components.CalmResultCard
import io.github.aniketsinghwork.drakdu.ui.components.CalmSecondaryButton
import io.github.aniketsinghwork.drakdu.ui.components.CalmSectionCard
import io.github.aniketsinghwork.drakdu.ui.components.SanctuaryScaffold
import io.github.aniketsinghwork.drakdu.ui.state.DrakduUiState
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme
import org.jetbrains.compose.resources.stringResource

@Composable
fun MergeScreen(
    state: DrakduUiState,
    jobState: JobQueueState,
    onBack: () -> Unit,
    onAddFiles: () -> Unit,
    onMoveFile: (Int, Int) -> Unit,
    onRemoveFile: (String) -> Unit,
    onRunMerge: () -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
) {
    val spacing = DrakduTheme.spacing
    val running = jobState as? JobQueueState.Running
    val result = state.activeResult

    SanctuaryScaffold(
        title = stringResource(Res.string.merge_title),
        subtitle = stringResource(Res.string.merge_subtitle),
        onBack = onBack,
    ) {
        if (state.notice != null) {
            CalmCallout(state.notice.localizedText(), CalloutTone.INFO)
            Spacer(modifier = Modifier.height(spacing.md))
        }
        if (state.error != null) {
            CalmCallout(state.error.localizedText(), CalloutTone.ERROR)
            Spacer(modifier = Modifier.height(spacing.md))
        }

        if (running != null) {
            CalmProgressCard(progress = running.progress, onCancel = onCancel)
            return@SanctuaryScaffold
        }

        if (result != null) {
            CalmResultCard(
                result = result,
                savedDestination = state.savedDestination,
                onSave = onSave,
                onDiscard = onDiscard,
                onDone = onBack,
            )
            return@SanctuaryScaffold
        }

        if (state.mergeFiles.isEmpty()) {
            CalmDropzoneCard(
                title = stringResource(Res.string.merge_empty_hint),
                subtitle = stringResource(Res.string.dropzone_choose_hint),
                buttonText = stringResource(Res.string.action_add_pdfs),
                onClick = onAddFiles,
            )
        } else {
            CalmSectionCard(title = stringResource(Res.string.merge_step_files)) {
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    state.mergeFiles.forEachIndexed { index, file ->
                        CalmFileRow(
                            fileName = file.displayName,
                            metadata = DiskPreflight.formatBytes(file.sizeBytes),
                            onMoveUp = if (index > 0) ({ onMoveFile(index, -1) }) else null,
                            onMoveDown = if (index < state.mergeFiles.lastIndex) ({ onMoveFile(index, 1) }) else null,
                            onRemove = { onRemoveFile(file.id) },
                        )
                    }
                }
                Spacer(modifier = Modifier.height(spacing.md))
                CalmSecondaryButton(
                    text = stringResource(Res.string.action_add_pdfs),
                    icon = CalmIcons.Plus,
                    onClick = onAddFiles,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        val preflight = state.preflightFor(state.mergeFiles)
        if (preflight is PreflightResult.InsufficientSpace) {
            Spacer(modifier = Modifier.height(spacing.md))
            CalmCallout(
                message = stringResource(
                    Res.string.label_preflight_note,
                    DiskPreflight.formatBytes(preflight.requiredBytes),
                    DiskPreflight.formatBytes(preflight.freeBytes),
                ),
                tone = CalloutTone.WARNING,
            )
        }

        Spacer(modifier = Modifier.height(spacing.xl))

        CalmPrimaryButton(
            text = stringResource(Res.string.merge_cta),
            enabled = state.mergeFiles.size >= 2,
            onClick = onRunMerge,
        )
    }
}

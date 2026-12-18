package io.github.aniketsinghwork.drakdu.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.aniketsinghwork.drakdu.core.JobQueueState
import io.github.aniketsinghwork.drakdu.core.SplitMode
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.action_choose_another
import io.github.aniketsinghwork.drakdu.resources.action_choose_pdf
import io.github.aniketsinghwork.drakdu.resources.dropzone_choose_hint
import io.github.aniketsinghwork.drakdu.resources.dropzone_choose_one
import io.github.aniketsinghwork.drakdu.resources.split_cta
import io.github.aniketsinghwork.drakdu.resources.split_mode_every
import io.github.aniketsinghwork.drakdu.resources.split_mode_every_desc
import io.github.aniketsinghwork.drakdu.resources.split_mode_extract
import io.github.aniketsinghwork.drakdu.resources.split_mode_extract_desc
import io.github.aniketsinghwork.drakdu.resources.split_mode_ranges
import io.github.aniketsinghwork.drakdu.resources.split_mode_ranges_desc
import io.github.aniketsinghwork.drakdu.resources.split_password_label
import io.github.aniketsinghwork.drakdu.resources.split_range_label
import io.github.aniketsinghwork.drakdu.resources.split_step_file
import io.github.aniketsinghwork.drakdu.resources.split_step_mode
import io.github.aniketsinghwork.drakdu.resources.split_subtitle
import io.github.aniketsinghwork.drakdu.resources.split_title
import io.github.aniketsinghwork.drakdu.ui.components.CalloutTone
import io.github.aniketsinghwork.drakdu.ui.components.CalmCallout
import io.github.aniketsinghwork.drakdu.ui.components.CalmDropzoneCard
import io.github.aniketsinghwork.drakdu.ui.components.CalmFileRow
import io.github.aniketsinghwork.drakdu.ui.components.CalmIcons
import io.github.aniketsinghwork.drakdu.ui.components.CalmOptionCard
import io.github.aniketsinghwork.drakdu.ui.components.CalmPasswordField
import io.github.aniketsinghwork.drakdu.ui.components.CalmPrimaryButton
import io.github.aniketsinghwork.drakdu.ui.components.CalmProgressCard
import io.github.aniketsinghwork.drakdu.ui.components.CalmResultCard
import io.github.aniketsinghwork.drakdu.ui.components.CalmSecondaryButton
import io.github.aniketsinghwork.drakdu.ui.components.CalmSectionCard
import io.github.aniketsinghwork.drakdu.ui.components.CalmTextField
import io.github.aniketsinghwork.drakdu.ui.components.SanctuaryScaffold
import io.github.aniketsinghwork.drakdu.ui.state.DrakduUiState
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme
import org.jetbrains.compose.resources.stringResource

@Composable
fun SplitScreen(
    state: DrakduUiState,
    jobState: JobQueueState,
    onBack: () -> Unit,
    onPickFile: () -> Unit,
    onSetMode: (SplitMode) -> Unit,
    onSetRangeText: (String) -> Unit,
    onRunSplit: (String, () -> Unit) -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
) {
    val spacing = DrakduTheme.spacing
    val running = jobState as? JobQueueState.Running
    val result = state.activeResult
    var password by remember { mutableStateOf("") }

    DisposableEffect(Unit) {
        onDispose { password = "" }
    }

    SanctuaryScaffold(
        title = stringResource(Res.string.split_title),
        subtitle = stringResource(Res.string.split_subtitle),
        onBack = {
            password = ""
            onBack()
        },
    ) {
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

        val file = state.singleFile
        if (file == null) {
            CalmDropzoneCard(
                title = stringResource(Res.string.dropzone_choose_one),
                subtitle = stringResource(Res.string.dropzone_choose_hint),
                buttonText = stringResource(Res.string.action_choose_pdf),
                onClick = onPickFile,
            )
        } else {
            CalmSectionCard(title = stringResource(Res.string.split_step_file)) {
                CalmFileRow(
                    fileName = file.displayName,
                    metadata = formatFileMetadata(file, state.singleInspect),
                )
                Spacer(modifier = Modifier.height(spacing.md))
                CalmSecondaryButton(
                    text = stringResource(Res.string.action_choose_another),
                    icon = CalmIcons.Document,
                    onClick = onPickFile,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(modifier = Modifier.height(spacing.lg))

        // Always visible so the screen never looks hollow before picking a file.
        CalmSectionCard(title = stringResource(Res.string.split_step_mode)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CalmOptionCard(
                    title = stringResource(Res.string.split_mode_extract),
                    description = stringResource(Res.string.split_mode_extract_desc),
                    selected = state.splitMode == SplitMode.EXTRACT_SINGLE_PDF,
                    onClick = { onSetMode(SplitMode.EXTRACT_SINGLE_PDF) },
                )
                CalmOptionCard(
                    title = stringResource(Res.string.split_mode_ranges),
                    description = stringResource(Res.string.split_mode_ranges_desc),
                    selected = state.splitMode == SplitMode.SPLIT_BY_RANGES,
                    onClick = { onSetMode(SplitMode.SPLIT_BY_RANGES) },
                )
                CalmOptionCard(
                    title = stringResource(Res.string.split_mode_every),
                    description = stringResource(Res.string.split_mode_every_desc),
                    selected = state.splitMode == SplitMode.EVERY_PAGE,
                    onClick = { onSetMode(SplitMode.EVERY_PAGE) },
                )
            }

            if (file != null && state.splitMode != SplitMode.EVERY_PAGE) {
                Spacer(modifier = Modifier.height(spacing.md))
                CalmTextField(
                    value = state.splitRangeText,
                    onValueChange = onSetRangeText,
                    label = stringResource(Res.string.split_range_label),
                )
            }

            if (state.singleInspect?.isEncrypted == true) {
                Spacer(modifier = Modifier.height(spacing.md))
                CalmPasswordField(
                    value = password,
                    onValueChange = { password = it },
                    label = stringResource(Res.string.split_password_label),
                )
            }
        }

        Spacer(modifier = Modifier.height(spacing.xl))

        val canRun = file != null && (state.splitMode == SplitMode.EVERY_PAGE || state.splitRangeText.isNotBlank())
        CalmPrimaryButton(
            text = stringResource(Res.string.split_cta),
            enabled = canRun,
            onClick = { onRunSplit(password) { password = "" } },
        )
    }
}

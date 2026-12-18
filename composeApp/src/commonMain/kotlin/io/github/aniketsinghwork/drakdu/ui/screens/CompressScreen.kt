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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.aniketsinghwork.drakdu.core.CompressMode
import io.github.aniketsinghwork.drakdu.core.JobQueueState
import io.github.aniketsinghwork.drakdu.core.SharpCompressPreset
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.action_choose_another
import io.github.aniketsinghwork.drakdu.resources.action_choose_pdf
import io.github.aniketsinghwork.drakdu.resources.compress_cta
import io.github.aniketsinghwork.drakdu.resources.compress_mode_scanned
import io.github.aniketsinghwork.drakdu.resources.compress_mode_scanned_desc
import io.github.aniketsinghwork.drakdu.resources.compress_mode_sharp
import io.github.aniketsinghwork.drakdu.resources.compress_mode_sharp_desc
import io.github.aniketsinghwork.drakdu.resources.compress_preset_balanced
import io.github.aniketsinghwork.drakdu.resources.compress_preset_gentle
import io.github.aniketsinghwork.drakdu.resources.compress_preset_stronger
import io.github.aniketsinghwork.drakdu.resources.compress_step_file
import io.github.aniketsinghwork.drakdu.resources.compress_step_mode
import io.github.aniketsinghwork.drakdu.resources.compress_subtitle
import io.github.aniketsinghwork.drakdu.resources.compress_target_label
import io.github.aniketsinghwork.drakdu.resources.compress_target_toggle
import io.github.aniketsinghwork.drakdu.resources.compress_title
import io.github.aniketsinghwork.drakdu.resources.dropzone_choose_hint
import io.github.aniketsinghwork.drakdu.resources.dropzone_choose_one
import io.github.aniketsinghwork.drakdu.resources.split_password_label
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
import io.github.aniketsinghwork.drakdu.ui.components.CalmSegmentedToggle
import io.github.aniketsinghwork.drakdu.ui.components.CalmSwitchRow
import io.github.aniketsinghwork.drakdu.ui.components.CalmTextField
import io.github.aniketsinghwork.drakdu.ui.components.SanctuaryScaffold
import io.github.aniketsinghwork.drakdu.ui.state.DrakduUiState
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme
import org.jetbrains.compose.resources.stringResource

@Composable
fun CompressScreen(
    state: DrakduUiState,
    jobState: JobQueueState,
    onBack: () -> Unit,
    onPickFile: () -> Unit,
    onSetMode: (CompressMode) -> Unit,
    onSetSharpPreset: (SharpCompressPreset) -> Unit,
    onSetUseTargetKb: (Boolean) -> Unit,
    onSetTargetKbText: (String) -> Unit,
    onRunCompress: (String, () -> Unit) -> Unit,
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
        title = stringResource(Res.string.compress_title),
        subtitle = stringResource(Res.string.compress_subtitle),
        onBack = {
            password = ""
            onBack()
        },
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

        val file = state.singleFile
        if (file == null) {
            CalmDropzoneCard(
                title = stringResource(Res.string.dropzone_choose_one),
                subtitle = stringResource(Res.string.dropzone_choose_hint),
                buttonText = stringResource(Res.string.action_choose_pdf),
                onClick = onPickFile,
            )
        } else {
            CalmSectionCard(title = stringResource(Res.string.compress_step_file)) {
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

        // Always visible so users see both modes immediately.
        CalmSectionCard(title = stringResource(Res.string.compress_step_mode)) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CalmOptionCard(
                    title = stringResource(Res.string.compress_mode_sharp),
                    description = stringResource(Res.string.compress_mode_sharp_desc),
                    selected = state.compressMode == CompressMode.KEEP_TEXT_SHARP,
                    onClick = { onSetMode(CompressMode.KEEP_TEXT_SHARP) },
                )
                CalmOptionCard(
                    title = stringResource(Res.string.compress_mode_scanned),
                    description = stringResource(Res.string.compress_mode_scanned_desc),
                    selected = state.compressMode == CompressMode.SMALLER_SCANNED_COPY,
                    onClick = { onSetMode(CompressMode.SMALLER_SCANNED_COPY) },
                )
            }

            Spacer(modifier = Modifier.height(spacing.md))

            if (state.compressMode == CompressMode.KEEP_TEXT_SHARP) {
                CalmSegmentedToggle(
                    options = listOf(
                        SharpCompressPreset.GENTLE to stringResource(Res.string.compress_preset_gentle),
                        SharpCompressPreset.BALANCED to stringResource(Res.string.compress_preset_balanced),
                        SharpCompressPreset.STRONGER to stringResource(Res.string.compress_preset_stronger),
                    ),
                    selected = state.sharpPreset,
                    onSelect = onSetSharpPreset,
                )
            } else {
                CalmSwitchRow(
                    title = stringResource(Res.string.compress_target_toggle),
                    checked = state.useTargetKb,
                    onCheckedChange = onSetUseTargetKb,
                )
                if (state.useTargetKb) {
                    Spacer(modifier = Modifier.height(spacing.sm))
                    CalmTextField(
                        value = state.targetKbText,
                        onValueChange = onSetTargetKbText,
                        label = stringResource(Res.string.compress_target_label),
                        keyboardType = KeyboardType.Number,
                    )
                }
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

        CalmPrimaryButton(
            text = stringResource(Res.string.compress_cta),
            enabled = file != null && (
                !state.useTargetKb ||
                    state.compressMode == CompressMode.KEEP_TEXT_SHARP ||
                    (state.targetKbText.toIntOrNull() ?: 0) >= 20
                ),
            onClick = { onRunCompress(password) { password = "" } },
        )
    }
}

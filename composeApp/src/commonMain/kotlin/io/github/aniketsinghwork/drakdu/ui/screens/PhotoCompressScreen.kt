package io.github.aniketsinghwork.drakdu.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aniketsinghwork.drakdu.core.DiskPreflight
import io.github.aniketsinghwork.drakdu.core.JobQueueState
import io.github.aniketsinghwork.drakdu.core.PhotoOutputFormat
import io.github.aniketsinghwork.drakdu.core.PhotoResizePreset
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.cd_back
import io.github.aniketsinghwork.drakdu.resources.photo_change_cta
import io.github.aniketsinghwork.drakdu.resources.photo_exif_note
import io.github.aniketsinghwork.drakdu.resources.photo_format_jpg
import io.github.aniketsinghwork.drakdu.resources.photo_format_png
import io.github.aniketsinghwork.drakdu.resources.photo_height_label
import io.github.aniketsinghwork.drakdu.resources.photo_pick_cta
import io.github.aniketsinghwork.drakdu.resources.photo_preset_1600
import io.github.aniketsinghwork.drakdu.resources.photo_preset_custom
import io.github.aniketsinghwork.drakdu.resources.photo_preset_id
import io.github.aniketsinghwork.drakdu.resources.photo_preset_original
import io.github.aniketsinghwork.drakdu.resources.photo_preset_passport
import io.github.aniketsinghwork.drakdu.resources.photo_run_cta
import io.github.aniketsinghwork.drakdu.resources.photo_subtitle
import io.github.aniketsinghwork.drakdu.resources.photo_target_kb_label
import io.github.aniketsinghwork.drakdu.resources.photo_title
import io.github.aniketsinghwork.drakdu.resources.photo_width_label
import io.github.aniketsinghwork.drakdu.ui.components.CalloutTone
import io.github.aniketsinghwork.drakdu.ui.components.CalmCallout
import io.github.aniketsinghwork.drakdu.ui.components.CalmIcons
import io.github.aniketsinghwork.drakdu.ui.components.CalmPrimaryButton
import io.github.aniketsinghwork.drakdu.ui.components.CalmProgressCard
import io.github.aniketsinghwork.drakdu.ui.components.CalmResultCard
import io.github.aniketsinghwork.drakdu.ui.components.CalmSecondaryButton
import io.github.aniketsinghwork.drakdu.ui.components.CalmSectionCard
import io.github.aniketsinghwork.drakdu.ui.components.CalmTextField
import io.github.aniketsinghwork.drakdu.ui.components.IosCircleIconButton
import io.github.aniketsinghwork.drakdu.ui.components.IosSegmentedPill
import io.github.aniketsinghwork.drakdu.ui.state.DrakduUiState
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme
import org.jetbrains.compose.resources.stringResource

/**
 * Photo Compress & Resize screen (forms/IDs, exact KB targeting, automatic EXIF/GPS strip).
 */
@Composable
fun PhotoCompressScreen(
    state: DrakduUiState,
    jobState: JobQueueState,
    onBack: () -> Unit,
    onPickPhoto: () -> Unit,
    onSetFormat: (PhotoOutputFormat) -> Unit,
    onSetPreset: (PhotoResizePreset) -> Unit,
    onSetCustomWidth: (String) -> Unit,
    onSetCustomHeight: (String) -> Unit,
    onSetTargetKb: (String) -> Unit,
    onRunCompress: () -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
) {
    val colors = DrakduTheme.colors
    val isRunning = jobState is JobQueueState.Running

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 700.dp)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start,
                ) {
                    IosCircleIconButton(
                        icon = CalmIcons.Back,
                        contentDescription = stringResource(Res.string.cd_back),
                        onClick = onBack,
                    )
                }

                Text(
                    text = stringResource(Res.string.photo_title),
                    style = DrakduTheme.typography.displayTitle.copy(
                        fontSize = 30.sp,
                        letterSpacing = (-0.7).sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = colors.textPrimary,
                )
                Text(
                    text = stringResource(Res.string.photo_subtitle),
                    style = DrakduTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )

                CalmCallout(stringResource(Res.string.photo_exif_note), CalloutTone.POSITIVE)

                state.error?.let { CalmCallout(it.localizedText(), CalloutTone.ERROR) }

                CalmSectionCard {
                    val photo = state.photoFile
                    if (photo != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = photo.displayName,
                                style = DrakduTheme.typography.cardTitle,
                                color = colors.textPrimary,
                            )
                            Text(
                                text = DiskPreflight.formatBytes(photo.sizeBytes),
                                style = DrakduTheme.typography.caption,
                                color = colors.textSecondary,
                            )
                        }
                    }
                    CalmSecondaryButton(
                        text = stringResource(if (photo == null) Res.string.photo_pick_cta else Res.string.photo_change_cta),
                        icon = CalmIcons.Plus,
                        onClick = onPickPhoto,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                CalmSectionCard {
                    IosSegmentedPill(
                        options = listOf(
                            PhotoOutputFormat.JPEG to stringResource(Res.string.photo_format_jpg),
                            PhotoOutputFormat.PNG to stringResource(Res.string.photo_format_png),
                        ),
                        selected = state.photoFormat,
                        onSelect = onSetFormat,
                    )

                    val presets = listOf(
                        PhotoResizePreset.ORIGINAL to stringResource(Res.string.photo_preset_original),
                        PhotoResizePreset.MAX_1600 to stringResource(Res.string.photo_preset_1600),
                        PhotoResizePreset.PASSPORT_35X45 to stringResource(Res.string.photo_preset_passport),
                        PhotoResizePreset.ID_SQUARE_300 to stringResource(Res.string.photo_preset_id),
                        PhotoResizePreset.CUSTOM to stringResource(Res.string.photo_preset_custom),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        presets.forEach { (preset, label) ->
                            val selected = preset == state.photoPreset
                            Surface(
                                onClick = { onSetPreset(preset) },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) colors.primary else colors.surfaceSubtle,
                                border = BorderStroke(0.5.dp, if (selected) colors.primary else colors.hairline),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .pointerHoverIcon(PointerIcon.Hand),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                ) {
                                    Text(
                                        text = label,
                                        style = DrakduTheme.typography.caption.copy(
                                            fontSize = 13.sp,
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        ),
                                        color = if (selected) colors.onPrimary else colors.textSecondary,
                                    )
                                }
                            }
                        }
                    }

                    if (state.photoPreset == PhotoResizePreset.CUSTOM) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CalmTextField(
                                value = state.photoCustomWidthText,
                                onValueChange = onSetCustomWidth,
                                label = stringResource(Res.string.photo_width_label),
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f),
                            )
                            CalmTextField(
                                value = state.photoCustomHeightText,
                                onValueChange = onSetCustomHeight,
                                label = stringResource(Res.string.photo_height_label),
                                keyboardType = KeyboardType.Number,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    CalmTextField(
                        value = state.photoTargetKbText,
                        onValueChange = onSetTargetKb,
                        label = stringResource(Res.string.photo_target_kb_label),
                        keyboardType = KeyboardType.Number,
                    )

                    CalmPrimaryButton(
                        text = stringResource(Res.string.photo_run_cta),
                        enabled = state.photoFile != null && !isRunning,
                        busy = isRunning,
                        onClick = onRunCompress,
                    )
                }

                if (jobState is JobQueueState.Running) {
                    CalmProgressCard(jobState.progress, onCancel = onCancel)
                }

                state.activeResult?.takeIf { it.toolId == "photo_compress" }?.let { result ->
                    CalmResultCard(
                        result = result,
                        savedDestination = state.savedDestination,
                        onSave = onSave,
                        onDiscard = onDiscard,
                        onDone = onDiscard,
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

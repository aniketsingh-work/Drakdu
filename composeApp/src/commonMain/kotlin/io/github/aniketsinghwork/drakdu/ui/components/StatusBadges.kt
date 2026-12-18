package io.github.aniketsinghwork.drakdu.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import io.github.aniketsinghwork.drakdu.core.DiskPreflight
import io.github.aniketsinghwork.drakdu.core.JobProgress
import io.github.aniketsinghwork.drakdu.core.JobStage
import io.github.aniketsinghwork.drakdu.core.PdfOperationResult
import io.github.aniketsinghwork.drakdu.core.ResultNoteCode
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.action_cancel
import io.github.aniketsinghwork.drakdu.resources.action_discard
import io.github.aniketsinghwork.drakdu.resources.action_done
import io.github.aniketsinghwork.drakdu.resources.action_save_as_new
import io.github.aniketsinghwork.drakdu.resources.action_save_files
import io.github.aniketsinghwork.drakdu.resources.badge_offline_ready
import io.github.aniketsinghwork.drakdu.resources.label_note_already_optimized
import io.github.aniketsinghwork.drakdu.resources.label_note_best_effort
import io.github.aniketsinghwork.drakdu.resources.label_note_target_reached
import io.github.aniketsinghwork.drakdu.resources.label_result_output_name
import io.github.aniketsinghwork.drakdu.resources.label_result_outputs_count
import io.github.aniketsinghwork.drakdu.resources.label_result_ready
import io.github.aniketsinghwork.drakdu.resources.label_result_saved
import io.github.aniketsinghwork.drakdu.resources.label_result_size_change
import io.github.aniketsinghwork.drakdu.resources.label_saves_new_note
import io.github.aniketsinghwork.drakdu.resources.label_size_after
import io.github.aniketsinghwork.drakdu.resources.label_size_before
import io.github.aniketsinghwork.drakdu.resources.stage_cleaning
import io.github.aniketsinghwork.drakdu.resources.stage_optimizing
import io.github.aniketsinghwork.drakdu.resources.stage_page_progress
import io.github.aniketsinghwork.drakdu.resources.stage_preparing
import io.github.aniketsinghwork.drakdu.resources.stage_processing
import io.github.aniketsinghwork.drakdu.resources.stage_reading
import io.github.aniketsinghwork.drakdu.resources.stage_writing
import io.github.aniketsinghwork.drakdu.ui.theme.CalmMotion
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

@Composable
fun OfflineReadyBadge(modifier: Modifier = Modifier) {
    val colors = DrakduTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(DrakduTheme.radii.pill),
        color = colors.positiveContainer.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, colors.positive.copy(alpha = 0.22f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(colors.positive, CircleShape),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(Res.string.badge_offline_ready),
                style = DrakduTheme.typography.caption,
                color = colors.positive,
            )
        }
    }
}

@Composable
fun CalmProgressCard(
    progress: JobProgress,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DrakduTheme.colors
    val duration = if (DrakduTheme.reducedMotion) 0 else CalmMotion.STANDARD_MS
    val animatedFraction by animateFloatAsState(
        targetValue = progress.fraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = duration),
        label = "job-progress",
    )

    val stageText = when (progress.stage) {
        JobStage.PREPARING -> stringResource(Res.string.stage_preparing)
        JobStage.READING -> stringResource(Res.string.stage_reading)
        JobStage.PROCESSING -> stringResource(Res.string.stage_processing)
        JobStage.OPTIMIZING -> stringResource(Res.string.stage_optimizing)
        JobStage.WRITING -> stringResource(Res.string.stage_writing)
        JobStage.CLEANING_UP -> stringResource(Res.string.stage_cleaning)
    }

    CalmSectionCard(modifier = modifier) {
        Text(
            text = stageText,
            style = DrakduTheme.typography.cardTitle,
            color = colors.textPrimary,
        )
        if (progress.currentPage != null && progress.totalPages != null && progress.totalPages > 0) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(Res.string.stage_page_progress, progress.currentPage, progress.totalPages),
                style = DrakduTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        LinearProgressIndicator(
            progress = { animatedFraction },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(DrakduTheme.radii.pill)),
            color = colors.primary,
            trackColor = colors.surfaceSubtle,
        )
        Spacer(modifier = Modifier.height(18.dp))
        CalmSecondaryButton(
            text = stringResource(Res.string.action_cancel),
            onClick = onCancel,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
fun CalmResultCard(
    result: PdfOperationResult,
    savedDestination: String?,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DrakduTheme.colors
    val spacing = DrakduTheme.spacing
    val maxBytes = maxOf(result.inputTotalBytes, result.outputTotalBytes, 1L)
    val beforeFrac = (result.inputTotalBytes.toFloat() / maxBytes).coerceIn(0.06f, 1f)
    val afterFrac = (result.outputTotalBytes.toFloat() / maxBytes).coerceIn(0.06f, 1f)

    CalmSectionCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(colors.positiveContainer, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = CalmIcons.Check,
                    contentDescription = null,
                    tint = colors.positive,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = if (savedDestination == null) {
                        stringResource(Res.string.label_result_ready)
                    } else {
                        stringResource(Res.string.label_result_saved, savedDestination)
                    },
                    style = DrakduTheme.typography.cardTitle,
                    color = colors.textPrimary,
                )
                if (result.outputs.size == 1) {
                    Text(
                        text = stringResource(Res.string.label_result_output_name, result.outputs.first().suggestedName),
                        style = DrakduTheme.typography.caption,
                        color = colors.textSecondary,
                    )
                } else {
                    Text(
                        text = stringResource(Res.string.label_result_outputs_count, result.outputs.size),
                        style = DrakduTheme.typography.caption,
                        color = colors.textSecondary,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(spacing.lg))

        val deltaPercent = if (result.inputTotalBytes > 0L) {
            val change = ((result.outputTotalBytes - result.inputTotalBytes) * 100.0 / result.inputTotalBytes).roundToInt()
            if (change > 0) "+$change%" else "$change%"
        } else {
            "0%"
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(DrakduTheme.radii.row),
            color = colors.surfaceSubtle,
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(
                        Res.string.label_result_size_change,
                        DiskPreflight.formatBytes(result.inputTotalBytes),
                        DiskPreflight.formatBytes(result.outputTotalBytes),
                        deltaPercent,
                    ),
                    style = DrakduTheme.typography.label,
                    color = colors.textPrimary,
                )
                SizeCompareBar(
                    label = stringResource(Res.string.label_size_before),
                    value = DiskPreflight.formatBytes(result.inputTotalBytes),
                    fraction = beforeFrac,
                    barColor = colors.outlineHover,
                )
                SizeCompareBar(
                    label = stringResource(Res.string.label_size_after),
                    value = DiskPreflight.formatBytes(result.outputTotalBytes),
                    fraction = afterFrac,
                    barColor = if (result.outputTotalBytes <= result.inputTotalBytes) colors.positive else colors.primary,
                )
            }
        }

        when (result.noteCode) {
            ResultNoteCode.TARGET_REACHED -> {
                Spacer(modifier = Modifier.height(spacing.sm))
                CalmCallout(stringResource(Res.string.label_note_target_reached), CalloutTone.POSITIVE)
            }
            ResultNoteCode.BEST_EFFORT_SMALLEST -> {
                Spacer(modifier = Modifier.height(spacing.sm))
                CalmCallout(stringResource(Res.string.label_note_best_effort), CalloutTone.INFO)
            }
            ResultNoteCode.ALREADY_OPTIMIZED -> {
                Spacer(modifier = Modifier.height(spacing.sm))
                CalmCallout(stringResource(Res.string.label_note_already_optimized), CalloutTone.INFO)
            }
            null -> Unit
        }

        if (savedDestination == null) {
            Spacer(modifier = Modifier.height(spacing.sm))
            Text(
                text = stringResource(Res.string.label_saves_new_note),
                style = DrakduTheme.typography.caption,
                color = colors.textSecondary,
            )
            Spacer(modifier = Modifier.height(spacing.lg))
            CalmPrimaryButton(
                text = stringResource(
                    if (result.outputs.size == 1) Res.string.action_save_as_new else Res.string.action_save_files,
                ),
                onClick = onSave,
            )
            Spacer(modifier = Modifier.height(spacing.sm))
            CalmSecondaryButton(
                text = stringResource(Res.string.action_discard),
                onClick = onDiscard,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Spacer(modifier = Modifier.height(spacing.lg))
            CalmPrimaryButton(
                text = stringResource(Res.string.action_done),
                onClick = onDone,
            )
        }
    }
}

@Composable
private fun SizeCompareBar(
    label: String,
    value: String,
    fraction: Float,
    barColor: androidx.compose.ui.graphics.Color,
) {
    val colors = DrakduTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = DrakduTheme.typography.caption, color = colors.textSecondary)
            Text(value, style = DrakduTheme.typography.caption, color = colors.textPrimary)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(DrakduTheme.radii.pill))
                .background(colors.surfaceCard),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(DrakduTheme.radii.pill))
                    .background(barColor),
            )
        }
    }
}

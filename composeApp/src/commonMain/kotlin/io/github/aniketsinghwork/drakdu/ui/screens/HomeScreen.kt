package io.github.aniketsinghwork.drakdu.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.dp
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.app_name
import io.github.aniketsinghwork.drakdu.resources.cd_open_settings
import io.github.aniketsinghwork.drakdu.resources.home_drop_button
import io.github.aniketsinghwork.drakdu.resources.home_drop_subtitle
import io.github.aniketsinghwork.drakdu.resources.home_drop_title
import io.github.aniketsinghwork.drakdu.resources.home_greeting
import io.github.aniketsinghwork.drakdu.resources.home_privacy_footer
import io.github.aniketsinghwork.drakdu.resources.home_recent_clear
import io.github.aniketsinghwork.drakdu.resources.home_section_recent
import io.github.aniketsinghwork.drakdu.resources.tool_compress_desc
import io.github.aniketsinghwork.drakdu.resources.tool_compress_title
import io.github.aniketsinghwork.drakdu.resources.tool_merge_desc
import io.github.aniketsinghwork.drakdu.resources.tool_merge_title
import io.github.aniketsinghwork.drakdu.resources.tool_security_desc
import io.github.aniketsinghwork.drakdu.resources.tool_security_title
import io.github.aniketsinghwork.drakdu.resources.tool_split_desc
import io.github.aniketsinghwork.drakdu.resources.tool_split_title
import io.github.aniketsinghwork.drakdu.ui.components.CalmDropzoneCard
import io.github.aniketsinghwork.drakdu.ui.components.CalmFileRow
import io.github.aniketsinghwork.drakdu.ui.components.CalmIcons
import io.github.aniketsinghwork.drakdu.ui.components.CalmSectionCard
import io.github.aniketsinghwork.drakdu.ui.components.CalmToolCard
import io.github.aniketsinghwork.drakdu.ui.components.DrakduBrandMark
import io.github.aniketsinghwork.drakdu.ui.components.OfflineReadyBadge
import io.github.aniketsinghwork.drakdu.ui.components.SanctuaryScaffold
import io.github.aniketsinghwork.drakdu.ui.state.DrakduScreen
import io.github.aniketsinghwork.drakdu.ui.state.DrakduUiState
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme
import org.jetbrains.compose.resources.stringResource

/**
 * Adaptive Calm Sanctuary Home:
 * - Wide windows (>= 640dp): balanced 2x2 Bento Grid + compact drag-drop / open bar.
 * - Narrow phones (< 640dp): clean single-column stack.
 * Shipped bricks only — zero "Coming soon" clutter.
 */
@Composable
fun HomeScreen(
    state: DrakduUiState,
    onOpenScreen: (DrakduScreen) -> Unit,
    onQuickOpen: () -> Unit,
    onClearHistory: () -> Unit,
) {
    val colors = DrakduTheme.colors
    val spacing = DrakduTheme.spacing

    SanctuaryScaffold(
        title = stringResource(Res.string.app_name),
        subtitle = stringResource(Res.string.home_greeting),
        isHero = true,
        heroBrandMark = { DrakduBrandMark(size = 48.dp) },
        heroBadge = { OfflineReadyBadge() },
        actions = {
            Surface(
                shape = CircleShape,
                color = colors.surfaceCard.copy(alpha = 0.85f),
                border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineSoft),
                shadowElevation = 2.dp,
                modifier = Modifier.size(spacing.minTouchTarget),
            ) {
                IconButton(
                    onClick = { onOpenScreen(DrakduScreen.SETTINGS) },
                    modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                ) {
                    Icon(
                        imageVector = CalmIcons.Settings,
                        contentDescription = stringResource(Res.string.cd_open_settings),
                        tint = colors.textPrimary,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
        },
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val useTwoColumns = maxWidth >= 640.dp
            if (useTwoColumns) {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        CalmToolCard(
                            icon = CalmIcons.Merge,
                            accent = colors.toolMerge,
                            title = stringResource(Res.string.tool_merge_title),
                            description = stringResource(Res.string.tool_merge_desc),
                            onClick = { onOpenScreen(DrakduScreen.MERGE) },
                            modifier = Modifier.weight(1f),
                        )
                        CalmToolCard(
                            icon = CalmIcons.Split,
                            accent = colors.toolSplit,
                            title = stringResource(Res.string.tool_split_title),
                            description = stringResource(Res.string.tool_split_desc),
                            onClick = { onOpenScreen(DrakduScreen.SPLIT) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        CalmToolCard(
                            icon = CalmIcons.Compress,
                            accent = colors.toolCompress,
                            title = stringResource(Res.string.tool_compress_title),
                            description = stringResource(Res.string.tool_compress_desc),
                            onClick = { onOpenScreen(DrakduScreen.COMPRESS) },
                            modifier = Modifier.weight(1f),
                        )
                        CalmToolCard(
                            icon = CalmIcons.Lock,
                            accent = colors.toolSecurity,
                            title = stringResource(Res.string.tool_security_title),
                            description = stringResource(Res.string.tool_security_desc),
                            onClick = { onOpenScreen(DrakduScreen.SECURITY) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    CalmToolCard(
                        icon = CalmIcons.Merge,
                        accent = colors.toolMerge,
                        title = stringResource(Res.string.tool_merge_title),
                        description = stringResource(Res.string.tool_merge_desc),
                        onClick = { onOpenScreen(DrakduScreen.MERGE) },
                    )
                    CalmToolCard(
                        icon = CalmIcons.Split,
                        accent = colors.toolSplit,
                        title = stringResource(Res.string.tool_split_title),
                        description = stringResource(Res.string.tool_split_desc),
                        onClick = { onOpenScreen(DrakduScreen.SPLIT) },
                    )
                    CalmToolCard(
                        icon = CalmIcons.Compress,
                        accent = colors.toolCompress,
                        title = stringResource(Res.string.tool_compress_title),
                        description = stringResource(Res.string.tool_compress_desc),
                        onClick = { onOpenScreen(DrakduScreen.COMPRESS) },
                    )
                    CalmToolCard(
                        icon = CalmIcons.Lock,
                        accent = colors.toolSecurity,
                        title = stringResource(Res.string.tool_security_title),
                        description = stringResource(Res.string.tool_security_desc),
                        onClick = { onOpenScreen(DrakduScreen.SECURITY) },
                    )
                }
            }

            Spacer(modifier = Modifier.height(0.dp))
        }

        Spacer(modifier = Modifier.height(22.dp))

        CalmDropzoneCard(
            title = stringResource(Res.string.home_drop_title),
            subtitle = stringResource(Res.string.home_drop_subtitle),
            buttonText = stringResource(Res.string.home_drop_button),
            compact = true,
            onClick = onQuickOpen,
        )

        if (state.historyEnabled && state.recentFiles.isNotEmpty()) {
            Spacer(modifier = Modifier.height(22.dp))
            CalmSectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.home_section_recent),
                        style = DrakduTheme.typography.sectionTitle,
                        color = colors.textPrimary,
                    )
                    TextButton(
                        onClick = onClearHistory,
                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Text(
                            text = stringResource(Res.string.home_recent_clear),
                            style = DrakduTheme.typography.label,
                            color = colors.primary,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(spacing.sm))
                Column(verticalArrangement = Arrangement.spacedBy(spacing.sm)) {
                    state.recentFiles.take(5).forEach { entry ->
                        CalmFileRow(
                            fileName = entry.fileName,
                            metadata = entry.toolId,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = CalmIcons.ShieldCheck,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(Res.string.home_privacy_footer),
                style = DrakduTheme.typography.caption,
                color = colors.textSecondary,
            )
        }
    }
}

package io.github.aniketsinghwork.drakdu.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.unit.dp
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.cd_back
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme
import org.jetbrains.compose.resources.stringResource

/**
 * Calm Sanctuary v2 page container: luminous icy sky-mist wash + soft ambient radial halos
 * + centered adaptive max width + RTL-safe top header.
 */
@Composable
fun SanctuaryScaffold(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    isHero: Boolean = false,
    heroBrandMark: (@Composable () -> Unit)? = null,
    heroBadge: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = DrakduTheme.colors
    val spacing = DrakduTheme.spacing
    val typo = DrakduTheme.typography

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0.0f to colors.skyMistTop,
                    0.28f to colors.skyMistMid,
                    0.56f to colors.canvas,
                    1.0f to colors.canvas,
                ),
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        // Soft atmospheric halos (purely decorative, zero jank).
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.skyHalo, Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.06f),
                    radius = size.maxDimension * 0.55f,
                ),
                center = Offset(size.width * 0.85f, size.height * 0.06f),
                radius = size.maxDimension * 0.55f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(colors.warmHalo, Color.Transparent),
                    center = Offset(size.width * 0.14f, size.height * 0.88f),
                    radius = size.maxDimension * 0.48f,
                ),
                center = Offset(size.width * 0.14f, size.height * 0.88f),
                radius = size.maxDimension * 0.48f,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = if (isHero) spacing.maxHomeWidth else spacing.maxContentWidth)
                    .padding(horizontal = spacing.screenHorizontal, vertical = spacing.xl),
            ) {
                if (isHero) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            if (heroBrandMark != null) heroBrandMark()
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        text = title,
                                        style = typo.displayTitle,
                                        color = colors.textPrimary,
                                    )
                                    if (heroBadge != null) heroBadge()
                                }
                                if (!subtitle.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = subtitle,
                                        style = typo.bodySmall,
                                        color = colors.textSecondary,
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
                    }
                    Spacer(modifier = Modifier.height(spacing.sectionGap))
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f),
                        ) {
                            if (onBack != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = colors.surfaceCard.copy(alpha = 0.85f),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, colors.outlineSoft),
                                    shadowElevation = 2.dp,
                                    modifier = Modifier.size(spacing.minTouchTarget),
                                ) {
                                    IconButton(
                                        onClick = onBack,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .pointerHoverIcon(PointerIcon.Hand),
                                    ) {
                                        Icon(
                                            imageVector = CalmIcons.Back,
                                            contentDescription = stringResource(Res.string.cd_back),
                                            tint = colors.textPrimary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                            }
                            Column {
                                Text(
                                    text = title,
                                    style = typo.screenTitle,
                                    color = colors.textPrimary,
                                )
                                if (!subtitle.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = subtitle,
                                        style = typo.bodySmall,
                                        color = colors.textSecondary,
                                    )
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
                    }
                    Spacer(modifier = Modifier.height(spacing.xl))
                }

                content()

                Spacer(modifier = Modifier.height(spacing.xxl))
            }
        }
    }
}

package io.github.aniketsinghwork.drakdu.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.action_move_down
import io.github.aniketsinghwork.drakdu.resources.action_move_up
import io.github.aniketsinghwork.drakdu.resources.action_remove
import io.github.aniketsinghwork.drakdu.resources.tool_action_open
import io.github.aniketsinghwork.drakdu.ui.theme.CalmMotion
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme
import io.github.aniketsinghwork.drakdu.ui.theme.ToolAccent
import org.jetbrains.compose.resources.stringResource

enum class CalloutTone {
    INFO,
    WARNING,
    ERROR,
    POSITIVE,
}

@Composable
fun CalmSectionCard(
    title: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = DrakduTheme.colors
    val radii = DrakduTheme.radii
    val spacing = DrakduTheme.spacing
    val shape = RoundedCornerShape(radii.card)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = shape,
                ambientColor = colors.shadowAmbient,
                spotColor = colors.shadowSpot,
            ),
        shape = shape,
        color = colors.surfaceCard,
        border = BorderStroke(1.dp, colors.outlineSoft.copy(alpha = 0.85f)),
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            if (title != null) {
                Text(
                    text = title,
                    style = DrakduTheme.typography.sectionTitle,
                    color = colors.textPrimary,
                )
                Spacer(modifier = Modifier.height(spacing.md))
            }
            content()
        }
    }
}

/**
 * Tactile bento card with muted coastal icon tile, ambient slate-tinted shadow,
 * Desktop hover lift, pointer cursor, and quiet "Open ->" affordance.
 */
@Composable
fun CalmToolCard(
    icon: ImageVector,
    accent: ToolAccent,
    title: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DrakduTheme.colors
    val radii = DrakduTheme.radii
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val duration = if (DrakduTheme.reducedMotion) 0 else CalmMotion.HOVER_MS

    val elevation by animateDpAsState(
        targetValue = if (isHovered) 18.dp else 8.dp,
        animationSpec = tween(duration),
        label = "card-elevation",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isHovered) colors.outlineHover else colors.outlineSoft.copy(alpha = 0.8f),
        animationSpec = tween(duration),
        label = "card-border",
    )
    val bgColor by animateColorAsState(
        targetValue = if (isHovered) colors.surfaceCardHover else colors.surfaceCard,
        animationSpec = tween(duration),
        label = "card-bg",
    )
    val shape = RoundedCornerShape(radii.card)

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = modifier
            .fillMaxWidth()
            .hoverable(interactionSource)
            .pointerHoverIcon(PointerIcon.Hand)
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = colors.shadowAmbient,
                spotColor = colors.shadowSpot,
            ),
        shape = shape,
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(accent.container, RoundedCornerShape(radii.iconTile)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent.content,
                        modifier = Modifier.size(23.dp),
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .background(
                            if (isHovered) colors.primaryContainer else colors.surfaceSubtle,
                            RoundedCornerShape(radii.pill),
                        )
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.tool_action_open),
                        style = DrakduTheme.typography.caption,
                        color = if (isHovered) colors.onPrimaryContainer else colors.textSecondary,
                    )
                    Icon(
                        imageVector = CalmIcons.ArrowRight,
                        contentDescription = null,
                        tint = if (isHovered) colors.onPrimaryContainer else colors.textSecondary,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = title,
                style = DrakduTheme.typography.cardTitle,
                color = colors.textPrimary,
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = description,
                style = DrakduTheme.typography.bodySmall,
                color = colors.textSecondary,
            )
        }
    }
}

/**
 * Selectable radio-style card for multi-word choices (avoids cramped multi-line pill bars).
 */
@Composable
fun CalmOptionCard(
    title: String,
    description: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DrakduTheme.colors
    val radii = DrakduTheme.radii
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val duration = if (DrakduTheme.reducedMotion) 0 else CalmMotion.HOVER_MS

    val borderColor by animateColorAsState(
        targetValue = when {
            selected -> colors.primary
            isHovered && enabled -> colors.outlineHover
            else -> colors.outlineSoft
        },
        animationSpec = tween(duration),
        label = "option-border",
    )
    val bgColor by animateColorAsState(
        targetValue = when {
            selected -> colors.primaryContainer.copy(alpha = if (colors.isDark) 0.72f else 0.52f)
            isHovered && enabled -> colors.surfaceSubtle.copy(alpha = 0.85f)
            else -> colors.surfaceSubtle.copy(alpha = 0.48f)
        },
        animationSpec = tween(duration),
        label = "option-bg",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .hoverable(interactionSource)
            .clip(RoundedCornerShape(radii.row))
            .clickable(
                enabled = enabled,
                role = Role.RadioButton,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier),
        shape = RoundedCornerShape(radii.row),
        color = bgColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 14.dp)) {
                Text(
                    text = title,
                    style = DrakduTheme.typography.label,
                    color = if (enabled) colors.textPrimary else colors.textSecondary,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = DrakduTheme.typography.caption,
                    color = colors.textSecondary,
                )
            }
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .background(
                        color = if (selected) colors.primary else colors.surfaceCard,
                        shape = CircleShape,
                    )
                    .then(
                        if (!selected) {
                            Modifier.border(1.5.dp, colors.outlineHover.copy(alpha = 0.7f), CircleShape)
                        } else {
                            Modifier
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Icon(
                        imageVector = CalmIcons.Check,
                        contentDescription = null,
                        tint = colors.onPrimary,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
        }
    }
}

/**
 * Inviting dashed dropzone surface paired with an explicit button (WCAG 2.2 AA alternative).
 */
@Composable
fun CalmDropzoneCard(
    title: String,
    subtitle: String,
    buttonText: String,
    onClick: () -> Unit,
    compact: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = DrakduTheme.colors
    val radii = DrakduTheme.radii
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val duration = if (DrakduTheme.reducedMotion) 0 else CalmMotion.HOVER_MS
    val bg by animateColorAsState(
        targetValue = if (isHovered) colors.primaryContainer.copy(alpha = 0.48f) else colors.surfaceDropzone,
        animationSpec = tween(duration),
        label = "dropzone-bg",
    )
    val dashedColor by animateColorAsState(
        targetValue = if (isHovered) colors.primary else colors.outlineDashed,
        animationSpec = tween(duration),
        label = "dropzone-stroke",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .hoverable(interactionSource)
            .clip(RoundedCornerShape(radii.card))
            .background(bg)
            .clickable(onClick = onClick)
            .pointerHoverIcon(PointerIcon.Hand),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRoundRect(
                color = dashedColor,
                cornerRadius = CornerRadius(radii.card.toPx(), radii.card.toPx()),
                style = Stroke(
                    width = 1.4.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f),
                ),
            )
        }
        if (compact) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f).padding(end = 16.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(colors.primaryContainer, RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = CalmIcons.FileDrop,
                            contentDescription = null,
                            tint = colors.onPrimaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = title,
                            style = DrakduTheme.typography.label,
                            color = colors.textPrimary,
                        )
                        Text(
                            text = subtitle,
                            style = DrakduTheme.typography.caption,
                            color = colors.textSecondary,
                        )
                    }
                }
                CalmSecondaryButton(text = buttonText, onClick = onClick)
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .background(colors.primaryContainer, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = CalmIcons.FileDrop,
                        contentDescription = null,
                        tint = colors.onPrimaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = title,
                    style = DrakduTheme.typography.cardTitle,
                    color = colors.textPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = DrakduTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
                Spacer(modifier = Modifier.height(16.dp))
                CalmSecondaryButton(text = buttonText, icon = CalmIcons.Plus, onClick = onClick)
            }
        }
    }
}

@Composable
fun CalmFileRow(
    fileName: String,
    metadata: String,
    onMoveUp: (() -> Unit)? = null,
    onMoveDown: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val colors = DrakduTheme.colors
    val radii = DrakduTheme.radii
    val spacing = DrakduTheme.spacing

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(radii.row),
        color = colors.surfaceSubtle,
        border = BorderStroke(1.dp, colors.outlineSoft.copy(alpha = 0.7f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(colors.primaryContainer, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = CalmIcons.Document,
                    contentDescription = null,
                    tint = colors.onPrimaryContainer,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f).padding(vertical = 8.dp)) {
                Text(
                    text = fileName,
                    style = DrakduTheme.typography.label,
                    color = colors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = metadata,
                    style = DrakduTheme.typography.caption,
                    color = colors.textSecondary,
                )
            }
            Row(horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                if (onMoveUp != null) {
                    IconButton(
                        onClick = onMoveUp,
                        modifier = Modifier.size(spacing.minTouchTarget).pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Icon(
                            imageVector = CalmIcons.ArrowUp,
                            contentDescription = stringResource(Res.string.action_move_up),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                if (onMoveDown != null) {
                    IconButton(
                        onClick = onMoveDown,
                        modifier = Modifier.size(spacing.minTouchTarget).pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Icon(
                            imageVector = CalmIcons.ArrowDown,
                            contentDescription = stringResource(Res.string.action_move_down),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                if (onRemove != null) {
                    IconButton(
                        onClick = onRemove,
                        modifier = Modifier.size(spacing.minTouchTarget).pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Icon(
                            imageVector = CalmIcons.Close,
                            contentDescription = stringResource(Res.string.action_remove),
                            tint = colors.textSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CalmCallout(
    message: String,
    tone: CalloutTone = CalloutTone.INFO,
    modifier: Modifier = Modifier,
) {
    val colors = DrakduTheme.colors
    val container = when (tone) {
        CalloutTone.INFO -> colors.primaryContainer
        CalloutTone.WARNING -> colors.warningContainer
        CalloutTone.ERROR -> colors.dangerContainer
        CalloutTone.POSITIVE -> colors.positiveContainer
    }
    val content = when (tone) {
        CalloutTone.INFO -> colors.onPrimaryContainer
        CalloutTone.WARNING -> colors.warning
        CalloutTone.ERROR -> colors.danger
        CalloutTone.POSITIVE -> colors.positive
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(DrakduTheme.radii.row),
        color = container,
    ) {
        Text(
            text = message,
            style = DrakduTheme.typography.bodySmall,
            color = content,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
    }
}

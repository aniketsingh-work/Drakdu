package io.github.aniketsinghwork.drakdu.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.action_hide_password
import io.github.aniketsinghwork.drakdu.resources.action_show_password
import io.github.aniketsinghwork.drakdu.ui.theme.CalmMotion
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme
import org.jetbrains.compose.resources.stringResource

@Composable
fun CalmPrimaryButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    busy: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colors = DrakduTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val duration = if (DrakduTheme.reducedMotion) 0 else CalmMotion.HOVER_MS
    val bg by animateColorAsState(
        targetValue = if (isHovered && enabled && !busy) colors.primaryHover else colors.primary,
        animationSpec = tween(duration),
        label = "primary-btn-bg",
    )

    Button(
        onClick = onClick,
        enabled = enabled && !busy,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(DrakduTheme.radii.pill),
        colors = ButtonDefaults.buttonColors(
            containerColor = bg,
            contentColor = colors.onPrimary,
            disabledContainerColor = colors.surfaceSubtle,
            disabledContentColor = colors.textSecondary,
        ),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 2.dp,
            pressedElevation = 0.dp,
            hoveredElevation = 4.dp,
            disabledElevation = 0.dp,
        ),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .hoverable(interactionSource)
            .then(if (enabled && !busy) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier),
    ) {
        if (busy) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = colors.onPrimary,
            )
            Spacer(modifier = Modifier.width(10.dp))
        }
        Text(text = text, style = DrakduTheme.typography.label)
    }
}

@Composable
fun CalmSecondaryButton(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    val colors = DrakduTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val duration = if (DrakduTheme.reducedMotion) 0 else CalmMotion.HOVER_MS
    val border by animateColorAsState(
        targetValue = if (isHovered && enabled) colors.outlineHover else colors.outlineSoft,
        animationSpec = tween(duration),
        label = "sec-btn-border",
    )
    val bg by animateColorAsState(
        targetValue = if (isHovered && enabled) colors.surfaceCard else colors.surfaceSubtle,
        animationSpec = tween(duration),
        label = "sec-btn-bg",
    )

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        shape = RoundedCornerShape(DrakduTheme.radii.pill),
        border = BorderStroke(1.dp, border),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = bg,
            contentColor = colors.textPrimary,
            disabledContentColor = colors.textSecondary,
        ),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        modifier = modifier
            .heightIn(min = DrakduTheme.spacing.minTouchTarget)
            .hoverable(interactionSource)
            .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier),
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(text = text, style = DrakduTheme.typography.label, maxLines = 1)
    }
}

/**
 * Compact segmented control — ONLY use for short 1–2 word labels (e.g. Unlock | Lock).
 * For multi-word descriptions, use [CalmOptionCard].
 */
@Composable
fun <T> CalmSegmentedToggle(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DrakduTheme.colors
    val radii = DrakduTheme.radii

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(radii.pill),
        color = colors.surfaceSubtle,
        border = BorderStroke(1.dp, colors.outlineSoft.copy(alpha = 0.65f)),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                Surface(
                    onClick = { onSelect(value) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 44.dp)
                        .pointerHoverIcon(PointerIcon.Hand),
                    shape = RoundedCornerShape(radii.pill),
                    color = if (isSelected) colors.surfaceCard else colors.surfaceSubtle,
                    shadowElevation = if (isSelected) 2.dp else 0.dp,
                    border = if (isSelected) BorderStroke(1.dp, colors.outlineSoft) else null,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = label,
                            style = DrakduTheme.typography.label,
                            color = if (isSelected) colors.primary else colors.textSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CalmSwitchRow(
    title: String,
    description: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DrakduTheme.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable { onCheckedChange(!checked) }
            .pointerHoverIcon(PointerIcon.Hand)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, style = DrakduTheme.typography.body, color = colors.textPrimary)
            if (!description.isNullOrBlank()) {
                Text(
                    text = description,
                    style = DrakduTheme.typography.bodySmall,
                    color = colors.textSecondary,
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.onPrimary,
                checkedTrackColor = colors.primary,
                uncheckedThumbColor = colors.surfaceCard,
                uncheckedTrackColor = colors.outlineSoft,
                uncheckedBorderColor = colors.outlineSoft,
            ),
        )
    }
}

@Composable
fun CalmTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    singleLine: Boolean = true,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val colors = DrakduTheme.colors
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        label = { Text(label, style = DrakduTheme.typography.bodySmall) },
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        shape = RoundedCornerShape(DrakduTheme.radii.input),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.primary,
            unfocusedBorderColor = colors.outlineSoft,
            focusedLabelColor = colors.primary,
            unfocusedLabelColor = colors.textSecondary,
            focusedTextColor = colors.textPrimary,
            unfocusedTextColor = colors.textPrimary,
            focusedContainerColor = colors.surfaceCard,
            unfocusedContainerColor = colors.surfaceSubtle.copy(alpha = 0.7f),
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
fun CalmPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    var visible by remember { mutableStateOf(false) }
    val colors = DrakduTheme.colors

    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        label = { Text(label, style = DrakduTheme.typography.bodySmall) },
        singleLine = true,
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        trailingIcon = {
            IconButton(
                onClick = { visible = !visible },
                modifier = Modifier
                    .size(DrakduTheme.spacing.minTouchTarget)
                    .pointerHoverIcon(PointerIcon.Hand),
            ) {
                Icon(
                    imageVector = if (visible) CalmIcons.EyeOff else CalmIcons.Eye,
                    contentDescription = stringResource(
                        if (visible) Res.string.action_hide_password else Res.string.action_show_password,
                    ),
                    tint = colors.textSecondary,
                )
            }
        },
        shape = RoundedCornerShape(DrakduTheme.radii.input),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = colors.primary,
            unfocusedBorderColor = colors.outlineSoft,
            focusedLabelColor = colors.primary,
            unfocusedLabelColor = colors.textSecondary,
            focusedTextColor = colors.textPrimary,
            unfocusedTextColor = colors.textPrimary,
            focusedContainerColor = colors.surfaceCard,
            unfocusedContainerColor = colors.surfaceSubtle.copy(alpha = 0.7f),
        ),
        modifier = modifier.fillMaxWidth(),
    )
}

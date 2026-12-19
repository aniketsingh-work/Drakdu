package io.github.aniketsinghwork.drakdu.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.nav_ai
import io.github.aniketsinghwork.drakdu.resources.nav_library
import io.github.aniketsinghwork.drakdu.resources.nav_network
import io.github.aniketsinghwork.drakdu.ui.state.DrakduScreen
import io.github.aniketsinghwork.drakdu.ui.theme.CalmMotion
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme
import org.jetbrains.compose.resources.stringResource

/**
 * Circular translucent/white iOS header icon button (48dp touch target for accessibility).
 */
@Composable
fun IosCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DrakduTheme.colors
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = colors.surfaceCard,
        border = BorderStroke(0.5.dp, colors.hairline),
        shadowElevation = 2.dp,
        modifier = modifier
            .size(44.dp)
            .pointerHoverIcon(PointerIcon.Hand),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = colors.textPrimary,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/**
 * Calm iOS rounded pill search bar matching the Stitch App Drawer & Add Modules specs.
 */
@Composable
fun IosSearchPill(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val colors = DrakduTheme.colors
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = colors.surfaceSubtle,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = CalmIcons.Search,
                contentDescription = null,
                tint = colors.textSecondary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = DrakduTheme.typography.body.copy(fontSize = 15.sp),
                        color = colors.textSecondary,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = DrakduTheme.typography.body.copy(
                        fontSize = 15.sp,
                        color = colors.textPrimary,
                    ),
                    cursorBrush = SolidColor(colors.primary),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (value.isNotEmpty()) {
                Icon(
                    imageVector = CalmIcons.Close,
                    contentDescription = null,
                    tint = colors.textSecondary,
                    modifier = Modifier
                        .size(16.dp)
                        .clickable { onValueChange("") }
                        .pointerHoverIcon(PointerIcon.Hand),
                )
            }
        }
    }
}

/**
 * Sleek translucent floating 3-tab iOS pill dock: Library | AI | Network.
 */
@Composable
fun IosFloatingDock(
    activeScreen: DrakduScreen,
    onSelect: (DrakduScreen) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DrakduTheme.colors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 12.dp, start = 24.dp, end = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = colors.dockSurface,
            border = BorderStroke(0.5.dp, colors.hairline),
            modifier = Modifier
                .shadow(
                    elevation = 12.dp,
                    shape = RoundedCornerShape(999.dp),
                    ambientColor = colors.shadowAmbient,
                    spotColor = colors.shadowSpot,
                ),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DockTabItem(
                    icon = CalmIcons.LibraryGrid,
                    label = stringResource(Res.string.nav_library),
                    selected = activeScreen == DrakduScreen.HOME,
                    onClick = { onSelect(DrakduScreen.HOME) },
                )
                DockTabItem(
                    icon = CalmIcons.Sparkle,
                    label = stringResource(Res.string.nav_ai),
                    selected = activeScreen == DrakduScreen.LOCAL_AI,
                    onClick = { onSelect(DrakduScreen.LOCAL_AI) },
                )
                DockTabItem(
                    icon = CalmIcons.MeshNodes,
                    label = stringResource(Res.string.nav_network),
                    selected = activeScreen == DrakduScreen.NETWORK,
                    onClick = { onSelect(DrakduScreen.NETWORK) },
                )
            }
        }
    }
}

@Composable
private fun DockTabItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = DrakduTheme.colors
    val duration = if (DrakduTheme.reducedMotion) 0 else CalmMotion.HOVER_MS
    val bg by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else colors.dockSurface.copy(alpha = 0f),
        animationSpec = tween(duration),
        label = "dock-tab-bg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.textSecondary,
        animationSpec = tween(duration),
        label = "dock-tab-tint",
    )
    val interactionSource = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
            )
            .pointerHoverIcon(PointerIcon.Hand)
            .padding(horizontal = 20.dp, vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(19.dp),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = DrakduTheme.typography.caption.copy(
                fontSize = 10.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = contentColor,
        )
    }
}

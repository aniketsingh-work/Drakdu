package io.github.aniketsinghwork.drakdu.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
 * Tactile iOS spring press scale feedback. Respects [DrakduTheme.reducedMotion].
 */
fun Modifier.iosPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.96f,
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val reduced = DrakduTheme.reducedMotion
    val scale by animateFloatAsState(
        targetValue = if (isPressed && !reduced) pressedScale else 1f,
        animationSpec = if (reduced) snap() else spring(
            dampingRatio = 0.72f,
            stiffness = 520f,
        ),
        label = "ios-press-scale",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/**
 * Circular translucent/white iOS header icon button with spring press bounce.
 */
@Composable
fun IosCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DrakduTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = CircleShape,
        color = colors.surfaceCard,
        border = BorderStroke(0.5.dp, colors.hairline),
        shadowElevation = 2.dp,
        modifier = modifier
            .size(44.dp)
            .iosPressScale(interactionSource, 0.92f)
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
    focusRequester: FocusRequester? = null,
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier),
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
 * Uniform sliding-bubble segmented control.
 * Every segment has identical width and ONE shared capsule glides smoothly between them.
 */
@Composable
fun <T> IosSegmentedPill(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 40.dp,
) {
    val colors = DrakduTheme.colors
    val reduced = DrakduTheme.reducedMotion
    val activeIndex = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = colors.surfaceSubtle,
        modifier = modifier
            .fillMaxWidth()
            .height(height),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding(3.dp),
        ) {
            val slotWidth = maxWidth / options.size.coerceAtLeast(1)
            val indicatorOffset by animateDpAsState(
                targetValue = slotWidth * activeIndex,
                animationSpec = if (reduced) snap() else spring(
                    dampingRatio = 0.86f,
                    stiffness = 430f,
                ),
                label = "seg-bubble-x",
            )

            // Uniform sliding white active pill bubble
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = colors.surfaceCard,
                border = BorderStroke(0.5.dp, colors.hairline),
                shadowElevation = 1.5.dp,
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(slotWidth)
                    .fillMaxHeight(),
            ) {}

            Row(modifier = Modifier.fillMaxWidth().fillMaxHeight()) {
                options.forEach { (value, label) ->
                    val isSelected = value == selected
                    val textColor by animateColorAsState(
                        targetValue = if (isSelected) colors.textPrimary else colors.textSecondary,
                        animationSpec = if (reduced) snap() else tween(CalmMotion.HOVER_MS),
                        label = "seg-label-color",
                    )
                    val interaction = remember { MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                onClick = { onSelect(value) },
                            )
                            .iosPressScale(interaction, 0.95f)
                            .pointerHoverIcon(PointerIcon.Hand),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = label,
                            style = DrakduTheme.typography.caption.copy(
                                fontSize = 12.5.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = textColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Sleek translucent floating 3-tab iOS pill dock: Library | AI | Network.
 * Uses ONE shared uniform sliding active bubble (identical width, height, velocity) across all tabs.
 */
@Composable
fun IosFloatingDock(
    activeScreen: DrakduScreen,
    onSelect: (DrakduScreen) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DrakduTheme.colors
    val reduced = DrakduTheme.reducedMotion
    val tabs = listOf(
        Triple(DrakduScreen.HOME, CalmIcons.LibraryGrid, stringResource(Res.string.nav_library)),
        Triple(DrakduScreen.LOCAL_AI, CalmIcons.Sparkle, stringResource(Res.string.nav_ai)),
        Triple(DrakduScreen.NETWORK, CalmIcons.MeshNodes, stringResource(Res.string.nav_network)),
    )
    val activeIndex = tabs.indexOfFirst { it.first == activeScreen }.coerceAtLeast(0)
    val tabWidth = 84.dp
    val tabHeight = 46.dp
    val indicatorOffset by animateDpAsState(
        targetValue = tabWidth * activeIndex,
        animationSpec = if (reduced) snap() else spring(
            dampingRatio = 0.86f,
            stiffness = 410f,
        ),
        label = "dock-bubble-x",
    )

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
            modifier = Modifier.shadow(
                elevation = 14.dp,
                shape = RoundedCornerShape(999.dp),
                ambientColor = colors.shadowAmbient,
                spotColor = colors.shadowSpot,
            ),
        ) {
            Box(modifier = Modifier.padding(horizontal = 5.dp, vertical = 5.dp)) {
                // Shared uniform sliding bubble
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(tabWidth)
                        .height(tabHeight)
                        .background(colors.primaryContainer, RoundedCornerShape(999.dp)),
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    tabs.forEach { (screen, icon, label) ->
                        val selected = screen == activeScreen
                        val contentColor by animateColorAsState(
                            targetValue = if (selected) colors.primary else colors.textSecondary,
                            animationSpec = if (reduced) snap() else tween(CalmMotion.STANDARD_MS),
                            label = "dock-tint",
                        )
                        val interaction = remember { MutableInteractionSource() }
                        Column(
                            modifier = Modifier
                                .width(tabWidth)
                                .height(tabHeight)
                                .clip(RoundedCornerShape(999.dp))
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    onClick = { onSelect(screen) },
                                )
                                .iosPressScale(interaction, 0.93f)
                                .pointerHoverIcon(PointerIcon.Hand),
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
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

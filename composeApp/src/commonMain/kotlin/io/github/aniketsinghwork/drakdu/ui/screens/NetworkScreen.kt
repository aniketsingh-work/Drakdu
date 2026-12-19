package io.github.aniketsinghwork.drakdu.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aniketsinghwork.drakdu.core.ModuleFilter
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.cd_open_settings
import io.github.aniketsinghwork.drakdu.resources.network_host_note
import io.github.aniketsinghwork.drakdu.resources.network_host_wiki
import io.github.aniketsinghwork.drakdu.resources.network_no_peers
import io.github.aniketsinghwork.drakdu.resources.network_no_peers_hint
import io.github.aniketsinghwork.drakdu.resources.network_section_links
import io.github.aniketsinghwork.drakdu.resources.network_section_nearby
import io.github.aniketsinghwork.drakdu.resources.network_title
import io.github.aniketsinghwork.drakdu.resources.network_toggle_hotspot
import io.github.aniketsinghwork.drakdu.resources.network_toggle_mesh
import io.github.aniketsinghwork.drakdu.resources.network_toggle_wifi_drop
import io.github.aniketsinghwork.drakdu.ui.components.CalmCallout
import io.github.aniketsinghwork.drakdu.ui.components.CalmIcons
import io.github.aniketsinghwork.drakdu.ui.components.CalloutTone
import io.github.aniketsinghwork.drakdu.ui.components.IosCircleIconButton
import io.github.aniketsinghwork.drakdu.ui.components.IosFloatingDock
import io.github.aniketsinghwork.drakdu.ui.state.DrakduScreen
import io.github.aniketsinghwork.drakdu.ui.state.DrakduUiState
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme
import org.jetbrains.compose.resources.stringResource

/**
 * Calm iOS AirDrop/Settings-inspired Mesh & Local Network screen matching Stitch Screen 06.
 * Honest zero-slop state: no fake connected devices or fake signal telemetry.
 * Top-right sliders icon navigates cleanly to SettingsScreen.
 */
@Composable
fun NetworkScreen(
    state: DrakduUiState,
    onOpenScreen: (DrakduScreen) -> Unit,
    onOpenAddModules: (ModuleFilter) -> Unit,
    onSetMeshRelay: (Boolean) -> Unit,
    onSetWifiDrop: (Boolean) -> Unit,
    onSetLocalHotspot: (Boolean) -> Unit,
) {
    val colors = DrakduTheme.colors
    var showHostNote by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 104.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(Res.string.network_title),
                        style = DrakduTheme.typography.displayTitle.copy(
                            fontSize = 34.sp,
                            letterSpacing = (-0.9).sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = colors.textPrimary,
                    )
                    IosCircleIconButton(
                        icon = CalmIcons.Settings,
                        contentDescription = stringResource(Res.string.cd_open_settings),
                        onClick = { onOpenScreen(DrakduScreen.SETTINGS) },
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Calm minimalist concentric ring graphic (zero glowing radar slop)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(138.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val ringColor = colors.primary.copy(alpha = 0.14f)
                    val dotColor = colors.primary
                    Canvas(modifier = Modifier.size(132.dp)) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val stroke = Stroke(width = 1.dp.toPx())
                        drawCircle(color = ringColor, radius = size.minDimension * 0.28f, center = center, style = stroke)
                        drawCircle(color = ringColor, radius = size.minDimension * 0.39f, center = center, style = stroke)
                        drawCircle(color = ringColor, radius = size.minDimension * 0.49f, center = center, style = stroke)
                        // Subtle resting anchor dots
                        drawCircle(
                            color = dotColor.copy(alpha = 0.72f),
                            radius = 3.5.dp.toPx(),
                            center = Offset(center.x + size.minDimension * 0.34f, center.y - size.minDimension * 0.36f),
                        )
                        drawCircle(
                            color = dotColor.copy(alpha = 0.38f),
                            radius = 3.dp.toPx(),
                            center = Offset(center.x - size.minDimension * 0.39f, center.y + size.minDimension * 0.30f),
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = colors.primary,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = CalmIcons.PhoneDevice,
                                contentDescription = null,
                                tint = colors.onPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                SectionKicker(stringResource(Res.string.network_section_nearby))
                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    onClick = { onOpenAddModules(ModuleFilter.NETWORK) },
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceCard,
                    border = BorderStroke(0.5.dp, colors.hairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerHoverIcon(PointerIcon.Hand),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(colors.catNetwork.container, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = CalmIcons.MeshNodes,
                                contentDescription = null,
                                tint = colors.catNetwork.content,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(Res.string.network_no_peers),
                                style = DrakduTheme.typography.body.copy(
                                    fontSize = 15.5.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = colors.textPrimary,
                            )
                            Text(
                                text = stringResource(Res.string.network_no_peers_hint),
                                style = DrakduTheme.typography.caption.copy(fontSize = 12.5.sp),
                                color = colors.textSecondary,
                            )
                        }
                        Icon(
                            imageVector = CalmIcons.ChevronForward,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                SectionKicker(stringResource(Res.string.network_section_links))
                Spacer(modifier = Modifier.height(8.dp))

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceCard,
                    border = BorderStroke(0.5.dp, colors.hairline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        NetworkSwitchRow(
                            title = stringResource(Res.string.network_toggle_mesh),
                            checked = state.meshRelayEnabled,
                            onCheckedChange = onSetMeshRelay,
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 18.dp),
                            thickness = 0.5.dp,
                            color = colors.hairline,
                        )
                        NetworkSwitchRow(
                            title = stringResource(Res.string.network_toggle_wifi_drop),
                            checked = state.wifiDropEnabled,
                            onCheckedChange = onSetWifiDrop,
                        )
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 18.dp),
                            thickness = 0.5.dp,
                            color = colors.hairline,
                        )
                        NetworkSwitchRow(
                            title = stringResource(Res.string.network_toggle_hotspot),
                            checked = state.localHotspotEnabled,
                            onCheckedChange = onSetLocalHotspot,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    onClick = { showHostNote = !showHostNote },
                    shape = RoundedCornerShape(18.dp),
                    color = colors.surfaceCard,
                    border = BorderStroke(0.5.dp, colors.hairline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .pointerHoverIcon(PointerIcon.Hand),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = CalmIcons.AntennaHost,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(21.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(Res.string.network_host_wiki),
                            style = DrakduTheme.typography.body.copy(
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = CalmIcons.ChevronForward,
                            contentDescription = null,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }

                AnimatedVisibility(visible = showHostNote) {
                    Column {
                        Spacer(modifier = Modifier.height(12.dp))
                        CalmCallout(
                            message = stringResource(Res.string.network_host_note),
                            tone = CalloutTone.INFO,
                        )
                    }
                }
            }
        }

        IosFloatingDock(
            activeScreen = DrakduScreen.NETWORK,
            onSelect = onOpenScreen,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun SectionKicker(text: String) {
    Text(
        text = text,
        style = DrakduTheme.typography.caption.copy(
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.8.sp,
        ),
        color = DrakduTheme.colors.textSecondary,
        modifier = Modifier.padding(start = 6.dp),
    )
}

@Composable
private fun NetworkSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = DrakduTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 54.dp)
            .clickable { onCheckedChange(!checked) }
            .pointerHoverIcon(PointerIcon.Hand)
            .padding(horizontal = 18.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = DrakduTheme.typography.body.copy(
                fontSize = 15.5.sp,
                fontWeight = FontWeight.Normal,
            ),
            color = colors.textPrimary,
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = colors.surfaceCard,
                checkedTrackColor = colors.primary,
                uncheckedThumbColor = colors.surfaceCard,
                uncheckedTrackColor = colors.surfaceSubtle,
                uncheckedBorderColor = colors.hairline,
            ),
        )
    }
}

package io.github.aniketsinghwork.drakdu.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aniketsinghwork.drakdu.core.ModuleFilter
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.ai_composer_placeholder
import io.github.aniketsinghwork.drakdu.resources.ai_empty_cta
import io.github.aniketsinghwork.drakdu.resources.ai_empty_desc
import io.github.aniketsinghwork.drakdu.resources.ai_empty_title
import io.github.aniketsinghwork.drakdu.resources.ai_model_pill
import io.github.aniketsinghwork.drakdu.resources.cd_attach
import io.github.aniketsinghwork.drakdu.resources.cd_chat_history
import io.github.aniketsinghwork.drakdu.resources.cd_new_chat
import io.github.aniketsinghwork.drakdu.resources.cd_send
import io.github.aniketsinghwork.drakdu.resources.cd_voice
import io.github.aniketsinghwork.drakdu.ui.components.CalmIcons
import io.github.aniketsinghwork.drakdu.ui.components.CalmSecondaryButton
import io.github.aniketsinghwork.drakdu.ui.components.IosCircleIconButton
import io.github.aniketsinghwork.drakdu.ui.components.IosFloatingDock
import io.github.aniketsinghwork.drakdu.ui.state.DrakduScreen
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme
import org.jetbrains.compose.resources.stringResource

/**
 * Calm iOS Local AI Assistant view matching Stitch Screen 04.
 * Honest zero-hallucination state: prompts the user to install a local model pack
 * rather than showing fake LLM responses before the inference engine ships.
 */
@Composable
fun LocalAiScreen(
    onOpenScreen: (DrakduScreen) -> Unit,
    onOpenAddModules: (ModuleFilter) -> Unit,
) {
    val colors = DrakduTheme.colors
    var prompt by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 20.dp),
            ) {
                Spacer(modifier = Modifier.height(10.dp))

                // Minimal top bar: menu icon, subtle model pill, new-chat icon
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clickable { onOpenScreen(DrakduScreen.HOME) }
                            .pointerHoverIcon(PointerIcon.Hand),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Icon(
                            imageVector = CalmIcons.MenuLines,
                            contentDescription = stringResource(Res.string.cd_chat_history),
                            tint = colors.textPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Surface(
                        onClick = { onOpenAddModules(ModuleFilter.AI) },
                        shape = RoundedCornerShape(999.dp),
                        color = colors.surfaceCard,
                        border = BorderStroke(0.5.dp, colors.hairline),
                        shadowElevation = 1.dp,
                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text(
                                text = stringResource(Res.string.ai_model_pill),
                                style = DrakduTheme.typography.label.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = colors.textPrimary,
                            )
                            Icon(
                                imageVector = CalmIcons.ArrowDown,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }

                    IosCircleIconButton(
                        icon = CalmIcons.NewChat,
                        contentDescription = stringResource(Res.string.cd_new_chat),
                        onClick = { prompt = "" },
                    )
                }

                // Centered calm empty state (zero fake telemetry or fake answers)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .background(colors.catAi.container, RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = CalmIcons.Sparkle,
                            contentDescription = null,
                            tint = colors.catAi.content,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                    Text(
                        text = stringResource(Res.string.ai_empty_title),
                        style = DrakduTheme.typography.cardTitle.copy(
                            fontSize = 20.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = colors.textPrimary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(Res.string.ai_empty_desc),
                        style = DrakduTheme.typography.bodySmall.copy(fontSize = 14.5.sp),
                        color = colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(22.dp))
                    CalmSecondaryButton(
                        text = stringResource(Res.string.ai_empty_cta),
                        icon = CalmIcons.Plus,
                        onClick = { onOpenAddModules(ModuleFilter.AI) },
                    )
                }

                // Floating rounded composer bar above the dock
                Surface(
                    shape = RoundedCornerShape(28.dp),
                    color = colors.surfaceCard,
                    border = BorderStroke(0.5.dp, colors.hairline),
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = CalmIcons.Plus,
                            contentDescription = stringResource(Res.string.cd_attach),
                            tint = colors.textSecondary,
                            modifier = Modifier
                                .size(22.dp)
                                .clickable { onOpenAddModules(ModuleFilter.AI) }
                                .pointerHoverIcon(PointerIcon.Hand),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (prompt.isEmpty()) {
                                Text(
                                    text = stringResource(Res.string.ai_composer_placeholder),
                                    style = DrakduTheme.typography.body,
                                    color = colors.textSecondary,
                                )
                            }
                            BasicTextField(
                                value = prompt,
                                onValueChange = { prompt = it },
                                singleLine = true,
                                textStyle = DrakduTheme.typography.body.copy(color = colors.textPrimary),
                                cursorBrush = SolidColor(colors.primary),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = CalmIcons.MicOutline,
                            contentDescription = stringResource(Res.string.cd_voice),
                            tint = colors.textSecondary,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { onOpenAddModules(ModuleFilter.AI) }
                                .pointerHoverIcon(PointerIcon.Hand),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Surface(
                            onClick = { onOpenAddModules(ModuleFilter.AI) },
                            shape = CircleShape,
                            color = colors.primary,
                            modifier = Modifier
                                .size(38.dp)
                                .pointerHoverIcon(PointerIcon.Hand),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = CalmIcons.SendArrowUp,
                                    contentDescription = stringResource(Res.string.cd_send),
                                    tint = colors.onPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(84.dp))
            }
        }

        IosFloatingDock(
            activeScreen = DrakduScreen.LOCAL_AI,
            onSelect = onOpenScreen,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

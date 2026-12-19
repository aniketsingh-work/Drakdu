package io.github.aniketsinghwork.drakdu.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aniketsinghwork.drakdu.core.Sha256
import io.github.aniketsinghwork.drakdu.core.TextUtilities
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.cd_back
import io.github.aniketsinghwork.drakdu.resources.text_case_lower
import io.github.aniketsinghwork.drakdu.resources.text_case_sentence
import io.github.aniketsinghwork.drakdu.resources.text_case_title
import io.github.aniketsinghwork.drakdu.resources.text_case_upper
import io.github.aniketsinghwork.drakdu.resources.text_clear
import io.github.aniketsinghwork.drakdu.resources.text_copied
import io.github.aniketsinghwork.drakdu.resources.text_copy
import io.github.aniketsinghwork.drakdu.resources.text_encode_b64_dec
import io.github.aniketsinghwork.drakdu.resources.text_encode_b64_enc
import io.github.aniketsinghwork.drakdu.resources.text_encode_invalid
import io.github.aniketsinghwork.drakdu.resources.text_encode_sha
import io.github.aniketsinghwork.drakdu.resources.text_encode_url_dec
import io.github.aniketsinghwork.drakdu.resources.text_encode_url_enc
import io.github.aniketsinghwork.drakdu.resources.text_input_label
import io.github.aniketsinghwork.drakdu.resources.text_json_minify
import io.github.aniketsinghwork.drakdu.resources.text_json_pretty
import io.github.aniketsinghwork.drakdu.resources.text_pass_generate
import io.github.aniketsinghwork.drakdu.resources.text_pass_length
import io.github.aniketsinghwork.drakdu.resources.text_pass_numbers
import io.github.aniketsinghwork.drakdu.resources.text_pass_symbols
import io.github.aniketsinghwork.drakdu.resources.text_stat_chars
import io.github.aniketsinghwork.drakdu.resources.text_stat_lines
import io.github.aniketsinghwork.drakdu.resources.text_stat_min
import io.github.aniketsinghwork.drakdu.resources.text_stat_read
import io.github.aniketsinghwork.drakdu.resources.text_stat_words
import io.github.aniketsinghwork.drakdu.resources.text_tab_case
import io.github.aniketsinghwork.drakdu.resources.text_tab_count
import io.github.aniketsinghwork.drakdu.resources.text_tab_encode
import io.github.aniketsinghwork.drakdu.resources.text_tab_json
import io.github.aniketsinghwork.drakdu.resources.text_tab_pass
import io.github.aniketsinghwork.drakdu.resources.text_tools_title
import io.github.aniketsinghwork.drakdu.ui.components.CalmIcons
import io.github.aniketsinghwork.drakdu.ui.components.CalmPrimaryButton
import io.github.aniketsinghwork.drakdu.ui.components.CalmSecondaryButton
import io.github.aniketsinghwork.drakdu.ui.components.CalmTextField
import io.github.aniketsinghwork.drakdu.ui.components.IosCircleIconButton
import io.github.aniketsinghwork.drakdu.ui.components.IosSegmentedPill
import io.github.aniketsinghwork.drakdu.ui.theme.CalmMotion
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme
import org.jetbrains.compose.resources.stringResource

private enum class TextToolTab { STATS, CASE, ENCODE, JSON, PASSWORD }

/**
 * Offline everyday web utilities people usually open random websites for:
 * live Word/Char stats, Case converter, Base64/URL/SHA-256, JSON formatter, Password generator.
 */
@Suppress("DEPRECATION")
@Composable
fun TextToolsScreen(
    onBack: () -> Unit,
) {
    val colors = DrakduTheme.colors
    val reduced = DrakduTheme.reducedMotion
    val clipboard = LocalClipboardManager.current

    var tab by remember { mutableStateOf(TextToolTab.STATS) }
    var input by remember { mutableStateOf("") }
    var output by remember { mutableStateOf("") }
    var copiedFlash by remember { mutableStateOf(false) }

    var passLen by remember { mutableStateOf(18) }
    var passNumbers by remember { mutableStateOf(true) }
    var passSymbols by remember { mutableStateOf(true) }
    var generatedPass by remember { mutableStateOf(TextUtilities.generatePassword(18, true, true)) }

    val stats = TextUtilities.analyze(input)
    val invalidMsg = stringResource(Res.string.text_encode_invalid)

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
                .verticalScroll(rememberScrollState())
                .padding(bottom = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Spacer(modifier = Modifier.height(14.dp))

                IosCircleIconButton(
                    icon = CalmIcons.Back,
                    contentDescription = stringResource(Res.string.cd_back),
                    onClick = onBack,
                )

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(Res.string.text_tools_title),
                    style = DrakduTheme.typography.displayTitle.copy(
                        fontSize = 32.sp,
                        letterSpacing = (-0.8).sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = colors.textPrimary,
                )

                Spacer(modifier = Modifier.height(14.dp))

                IosSegmentedPill(
                    options = listOf(
                        TextToolTab.STATS to stringResource(Res.string.text_tab_count),
                        TextToolTab.CASE to stringResource(Res.string.text_tab_case),
                        TextToolTab.ENCODE to stringResource(Res.string.text_tab_encode),
                        TextToolTab.JSON to stringResource(Res.string.text_tab_json),
                        TextToolTab.PASSWORD to stringResource(Res.string.text_tab_pass),
                    ),
                    selected = tab,
                    onSelect = {
                        tab = it
                        copiedFlash = false
                    },
                    height = 40.dp,
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (tab != TextToolTab.PASSWORD) {
                    CalmTextField(
                        value = input,
                        onValueChange = {
                            input = it
                            copiedFlash = false
                        },
                        label = stringResource(Res.string.text_input_label),
                        singleLine = false,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }

                AnimatedContent(
                    targetState = tab,
                    transitionSpec = {
                        val ms = if (reduced) 0 else CalmMotion.HOVER_MS
                        fadeIn(tween(ms)) togetherWith fadeOut(tween(ms))
                    },
                    label = "text-tool-panel",
                ) { active ->
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colors.surfaceCard,
                        border = BorderStroke(0.5.dp, colors.hairline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            when (active) {
                                TextToolTab.STATS -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        StatBox(stringResource(Res.string.text_stat_words), stats.words.toString(), Modifier.weight(1f))
                                        StatBox(stringResource(Res.string.text_stat_chars), stats.characters.toString(), Modifier.weight(1f))
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        StatBox(stringResource(Res.string.text_stat_lines), stats.lines.toString(), Modifier.weight(1f))
                                        StatBox(
                                            stringResource(Res.string.text_stat_read),
                                            stringResource(Res.string.text_stat_min, stats.readMinutes),
                                            Modifier.weight(1f),
                                        )
                                    }
                                }

                                TextToolTab.CASE -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        ToolPillChip(stringResource(Res.string.text_case_upper)) { output = input.uppercase() }
                                        ToolPillChip(stringResource(Res.string.text_case_lower)) { output = input.lowercase() }
                                        ToolPillChip(stringResource(Res.string.text_case_title)) { output = TextUtilities.toTitleCase(input) }
                                        ToolPillChip(stringResource(Res.string.text_case_sentence)) { output = TextUtilities.toSentenceCase(input) }
                                    }
                                    OutputBox(output, copiedFlash) {
                                        clipboard.setText(AnnotatedString(output))
                                        copiedFlash = true
                                    }
                                }

                                TextToolTab.ENCODE -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        ToolPillChip(stringResource(Res.string.text_encode_b64_enc)) { output = TextUtilities.base64Encode(input) }
                                        ToolPillChip(stringResource(Res.string.text_encode_b64_dec)) { output = TextUtilities.base64Decode(input) ?: invalidMsg }
                                        ToolPillChip(stringResource(Res.string.text_encode_url_enc)) { output = TextUtilities.urlEncode(input) }
                                        ToolPillChip(stringResource(Res.string.text_encode_url_dec)) { output = TextUtilities.urlDecode(input) ?: invalidMsg }
                                        ToolPillChip(stringResource(Res.string.text_encode_sha)) { output = Sha256.digestHex(input.encodeToByteArray()) }
                                    }
                                    OutputBox(output, copiedFlash) {
                                        clipboard.setText(AnnotatedString(output))
                                        copiedFlash = true
                                    }
                                }

                                TextToolTab.JSON -> {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        ToolPillChip(stringResource(Res.string.text_json_pretty)) { output = TextUtilities.prettyJson(input) }
                                        ToolPillChip(stringResource(Res.string.text_json_minify)) { output = TextUtilities.minifyJson(input) }
                                    }
                                    OutputBox(output, copiedFlash, monospace = true) {
                                        clipboard.setText(AnnotatedString(output))
                                        copiedFlash = true
                                    }
                                }

                                TextToolTab.PASSWORD -> {
                                    SelectionContainer {
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = colors.surfaceSubtle,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Text(
                                                text = generatedPass,
                                                style = DrakduTheme.typography.cardTitle.copy(
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 18.sp,
                                                    letterSpacing = 0.6.sp,
                                                ),
                                                color = colors.textPrimary,
                                                modifier = Modifier.padding(16.dp),
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        listOf(12, 18, 24, 32).forEach { len ->
                                            ToolPillChip(
                                                label = len.toString(),
                                                selected = passLen == len,
                                            ) {
                                                passLen = len
                                                generatedPass = TextUtilities.generatePassword(len, passNumbers, passSymbols)
                                                copiedFlash = false
                                            }
                                        }
                                        ToolPillChip(
                                            label = stringResource(Res.string.text_pass_numbers),
                                            selected = passNumbers,
                                        ) {
                                            passNumbers = !passNumbers
                                            generatedPass = TextUtilities.generatePassword(passLen, passNumbers, passSymbols)
                                        }
                                        ToolPillChip(
                                            label = stringResource(Res.string.text_pass_symbols),
                                            selected = passSymbols,
                                        ) {
                                            passSymbols = !passSymbols
                                            generatedPass = TextUtilities.generatePassword(passLen, passNumbers, passSymbols)
                                        }
                                    }
                                    Text(
                                        text = stringResource(Res.string.text_pass_length, passLen),
                                        style = DrakduTheme.typography.caption,
                                        color = colors.textSecondary,
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        CalmPrimaryButton(
                                            text = stringResource(Res.string.text_pass_generate),
                                            onClick = {
                                                generatedPass = TextUtilities.generatePassword(passLen, passNumbers, passSymbols)
                                                copiedFlash = false
                                            },
                                            modifier = Modifier.weight(1f),
                                        )
                                        CalmSecondaryButton(
                                            text = stringResource(if (copiedFlash) Res.string.text_copied else Res.string.text_copy),
                                            onClick = {
                                                clipboard.setText(AnnotatedString(generatedPass))
                                                copiedFlash = true
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (tab != TextToolTab.PASSWORD && input.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    CalmSecondaryButton(
                        text = stringResource(Res.string.text_clear),
                        onClick = {
                            input = ""
                            output = ""
                            copiedFlash = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun StatBox(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = DrakduTheme.colors
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = colors.surfaceSubtle,
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = value,
                style = DrakduTheme.typography.screenTitle.copy(
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = colors.primary,
            )
            Text(
                text = label,
                style = DrakduTheme.typography.caption,
                color = colors.textSecondary,
            )
        }
    }
}

@Composable
private fun ToolPillChip(
    label: String,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = DrakduTheme.colors
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) colors.primaryContainer else colors.surfaceSubtle,
        border = BorderStroke(0.5.dp, if (selected) colors.primary.copy(alpha = 0.4f) else colors.hairline),
        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
    ) {
        Text(
            text = label,
            style = DrakduTheme.typography.caption.copy(
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = if (selected) colors.primary else colors.textPrimary,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun OutputBox(
    text: String,
    copied: Boolean,
    monospace: Boolean = false,
    onCopy: () -> Unit,
) {
    val colors = DrakduTheme.colors
    if (text.isNotEmpty()) {
        SelectionContainer {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = colors.surfaceSubtle,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = text,
                    style = DrakduTheme.typography.bodySmall.copy(
                        fontFamily = if (monospace) FontFamily.Monospace else DrakduTheme.typography.bodySmall.fontFamily,
                    ),
                    color = colors.textPrimary,
                    modifier = Modifier.padding(14.dp),
                )
            }
        }
        CalmSecondaryButton(
            text = stringResource(if (copied) Res.string.text_copied else Res.string.text_copy),
            onClick = onCopy,
        )
    }
}

package io.github.aniketsinghwork.drakdu.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aniketsinghwork.drakdu.core.DiffKind
import io.github.aniketsinghwork.drakdu.core.DiskPreflight
import io.github.aniketsinghwork.drakdu.core.PickedFile
import io.github.aniketsinghwork.drakdu.core.TextDiff
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.cd_back
import io.github.aniketsinghwork.drakdu.resources.diff_modified_label
import io.github.aniketsinghwork.drakdu.resources.diff_no_changes
import io.github.aniketsinghwork.drakdu.resources.diff_original_label
import io.github.aniketsinghwork.drakdu.resources.file_tab_diff
import io.github.aniketsinghwork.drakdu.resources.file_tab_hash
import io.github.aniketsinghwork.drakdu.resources.file_tools_title
import io.github.aniketsinghwork.drakdu.resources.hash_expected_label
import io.github.aniketsinghwork.drakdu.resources.hash_match
import io.github.aniketsinghwork.drakdu.resources.hash_mismatch
import io.github.aniketsinghwork.drakdu.resources.hash_pick_file
import io.github.aniketsinghwork.drakdu.resources.hash_too_large
import io.github.aniketsinghwork.drakdu.resources.text_copied
import io.github.aniketsinghwork.drakdu.resources.text_copy
import io.github.aniketsinghwork.drakdu.ui.components.CalmCallout
import io.github.aniketsinghwork.drakdu.ui.components.CalmIcons
import io.github.aniketsinghwork.drakdu.ui.components.CalmPrimaryButton
import io.github.aniketsinghwork.drakdu.ui.components.CalmSecondaryButton
import io.github.aniketsinghwork.drakdu.ui.components.CalmTextField
import io.github.aniketsinghwork.drakdu.ui.components.CalloutTone
import io.github.aniketsinghwork.drakdu.ui.components.IosCircleIconButton
import io.github.aniketsinghwork.drakdu.ui.components.IosSegmentedPill
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private enum class FileToolTab { HASH, DIFF }

/**
 * Offline File SHA-256 Checksum Verifier & Text Diff Compare.
 */
@Suppress("DEPRECATION")
@Composable
fun FileToolsScreen(
    onBack: () -> Unit,
    onPickAndHash: suspend () -> Pair<PickedFile, String?>?,
) {
    val colors = DrakduTheme.colors
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var tab by remember { mutableStateOf(FileToolTab.HASH) }
    var pickedFile by remember { mutableStateOf<PickedFile?>(null) }
    var computedHash by remember { mutableStateOf<String?>(null) }
    var tooLarge by remember { mutableStateOf(false) }
    var expectedHash by remember { mutableStateOf("") }
    var copied by remember { mutableStateOf(false) }

    var originalText by remember { mutableStateOf("") }
    var modifiedText by remember { mutableStateOf("") }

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
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Spacer(modifier = Modifier.height(0.dp))

                IosCircleIconButton(
                    icon = CalmIcons.Back,
                    contentDescription = stringResource(Res.string.cd_back),
                    onClick = onBack,
                )

                Text(
                    text = stringResource(Res.string.file_tools_title),
                    style = DrakduTheme.typography.displayTitle.copy(
                        fontSize = 32.sp,
                        letterSpacing = (-0.8).sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = colors.textPrimary,
                )

                IosSegmentedPill(
                    options = listOf(
                        FileToolTab.HASH to stringResource(Res.string.file_tab_hash),
                        FileToolTab.DIFF to stringResource(Res.string.file_tab_diff),
                    ),
                    selected = tab,
                    onSelect = { tab = it },
                )

                if (tab == FileToolTab.HASH) {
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
                            CalmPrimaryButton(
                                text = stringResource(Res.string.hash_pick_file),
                                onClick = {
                                    copied = false
                                    scope.launch {
                                        val res = onPickAndHash() ?: return@launch
                                        pickedFile = res.first
                                        computedHash = res.second
                                        tooLarge = res.second == null
                                    }
                                },
                            )
                            pickedFile?.let { f ->
                                Text(
                                    text = "${f.displayName} · ${DiskPreflight.formatBytes(f.sizeBytes)}",
                                    style = DrakduTheme.typography.caption,
                                    color = colors.textSecondary,
                                )
                            }
                            if (tooLarge) {
                                CalmCallout(stringResource(Res.string.hash_too_large), CalloutTone.WARNING)
                            }
                            computedHash?.let { digest ->
                                SelectionContainer {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = colors.surfaceSubtle,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = digest,
                                            style = DrakduTheme.typography.caption.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 12.sp,
                                            ),
                                            color = colors.textPrimary,
                                            modifier = Modifier.padding(12.dp),
                                        )
                                    }
                                }
                                CalmSecondaryButton(
                                    text = stringResource(if (copied) Res.string.text_copied else Res.string.text_copy),
                                    onClick = {
                                        clipboard.setText(AnnotatedString(digest))
                                        copied = true
                                    },
                                )
                                CalmTextField(
                                    value = expectedHash,
                                    onValueChange = { expectedHash = it },
                                    label = stringResource(Res.string.hash_expected_label),
                                )
                                if (expectedHash.isNotBlank()) {
                                    val match = expectedHash.trim().equals(digest, ignoreCase = true)
                                    CalmCallout(
                                        message = stringResource(if (match) Res.string.hash_match else Res.string.hash_mismatch),
                                        tone = if (match) CalloutTone.POSITIVE else CalloutTone.ERROR,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    CalmTextField(
                        value = originalText,
                        onValueChange = { originalText = it },
                        label = stringResource(Res.string.diff_original_label),
                        singleLine = false,
                    )
                    CalmTextField(
                        value = modifiedText,
                        onValueChange = { modifiedText = it },
                        label = stringResource(Res.string.diff_modified_label),
                        singleLine = false,
                    )
                    val diff = remember(originalText, modifiedText) {
                        TextDiff.compare(originalText, modifiedText)
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surfaceCard,
                        border = BorderStroke(0.5.dp, colors.hairline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (diff.isEmpty() || diff.all { it.kind == DiffKind.SAME }) {
                                Text(
                                    text = stringResource(Res.string.diff_no_changes),
                                    style = DrakduTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(6.dp),
                                )
                            } else {
                                diff.forEach { line ->
                                    val bg = when (line.kind) {
                                        DiffKind.ADDED -> colors.positiveContainer
                                        DiffKind.REMOVED -> colors.dangerContainer
                                        DiffKind.SAME -> colors.surfaceCard
                                    }
                                    val prefix = when (line.kind) {
                                        DiffKind.ADDED -> "+ "
                                        DiffKind.REMOVED -> "− "
                                        DiffKind.SAME -> "  "
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(bg, RoundedCornerShape(6.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp),
                                    ) {
                                        Text(
                                            text = "$prefix${line.text}",
                                            style = DrakduTheme.typography.caption.copy(fontFamily = FontFamily.Monospace),
                                            color = colors.textPrimary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

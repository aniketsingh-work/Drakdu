package io.github.aniketsinghwork.drakdu.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.action_remove
import io.github.aniketsinghwork.drakdu.resources.cd_back
import io.github.aniketsinghwork.drakdu.resources.checklist_action_add
import io.github.aniketsinghwork.drakdu.resources.checklist_add_placeholder
import io.github.aniketsinghwork.drakdu.resources.checklist_clear_done
import io.github.aniketsinghwork.drakdu.resources.checklist_progress
import io.github.aniketsinghwork.drakdu.resources.checklist_reset
import io.github.aniketsinghwork.drakdu.resources.notes_action_save
import io.github.aniketsinghwork.drakdu.resources.notes_empty
import io.github.aniketsinghwork.drakdu.resources.notes_empty_hint
import io.github.aniketsinghwork.drakdu.resources.notes_export_md
import io.github.aniketsinghwork.drakdu.resources.notes_import_md
import io.github.aniketsinghwork.drakdu.resources.notes_new_body
import io.github.aniketsinghwork.drakdu.resources.notes_new_title
import io.github.aniketsinghwork.drakdu.resources.notes_search_placeholder
import io.github.aniketsinghwork.drakdu.resources.notes_tab_checklist
import io.github.aniketsinghwork.drakdu.resources.notes_tab_notes
import io.github.aniketsinghwork.drakdu.resources.notes_title
import io.github.aniketsinghwork.drakdu.resources.survival_export_card
import io.github.aniketsinghwork.drakdu.ui.components.CalloutTone
import io.github.aniketsinghwork.drakdu.ui.components.CalmCallout
import io.github.aniketsinghwork.drakdu.ui.components.CalmIcons
import io.github.aniketsinghwork.drakdu.ui.components.CalmPrimaryButton
import io.github.aniketsinghwork.drakdu.ui.components.CalmSecondaryButton
import io.github.aniketsinghwork.drakdu.ui.components.CalmTextField
import io.github.aniketsinghwork.drakdu.ui.components.IosCircleIconButton
import io.github.aniketsinghwork.drakdu.ui.components.IosSearchPill
import io.github.aniketsinghwork.drakdu.ui.components.IosSegmentedPill
import io.github.aniketsinghwork.drakdu.ui.state.DrakduUiState
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme
import org.jetbrains.compose.resources.stringResource

private enum class NotesTab { NOTES, CHECKLIST }

/**
 * Clean offline Notes & Emergency Checklist screen persisted locally on device.
 */
@Composable
fun NotesScreen(
    state: DrakduUiState,
    onBack: () -> Unit,
    onSaveNote: (title: String, body: String) -> Unit,
    onDeleteNote: (String) -> Unit,
    onToggleChecklist: (String) -> Unit,
    onAddChecklist: (String) -> Unit,
    onDeleteChecklist: (String) -> Unit,
    onResetChecklist: () -> Unit,
    onClearCompletedChecklist: () -> Unit,
    onExportMarkdown: () -> Unit,
    onImportMarkdown: () -> Unit,
    onExportEmergencyCard: () -> Unit,
) {
    val colors = DrakduTheme.colors
    var activeTab by remember(state.openNotesOnChecklist) {
        mutableStateOf(if (state.openNotesOnChecklist) NotesTab.CHECKLIST else NotesTab.NOTES)
    }
    var noteTitle by remember { mutableStateOf("") }
    var noteBody by remember { mutableStateOf("") }
    var noteSearch by remember { mutableStateOf("") }
    var newCheckItem by remember { mutableStateOf("") }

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
                    text = stringResource(Res.string.notes_title),
                    style = DrakduTheme.typography.displayTitle.copy(
                        fontSize = 32.sp,
                        letterSpacing = (-0.8).sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = colors.textPrimary,
                )

                Spacer(modifier = Modifier.height(14.dp))

                state.notice?.let {
                    CalmCallout(it.localizedText(), CalloutTone.POSITIVE)
                    Spacer(modifier = Modifier.height(12.dp))
                }
                state.error?.let {
                    CalmCallout(it.localizedText(), CalloutTone.ERROR)
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CalmSecondaryButton(
                        text = stringResource(Res.string.notes_import_md),
                        onClick = onImportMarkdown,
                        modifier = Modifier.weight(1f),
                    )
                    CalmSecondaryButton(
                        text = stringResource(Res.string.notes_export_md),
                        onClick = onExportMarkdown,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                IosSegmentedPill(
                    options = listOf(
                        NotesTab.NOTES to stringResource(Res.string.notes_tab_notes),
                        NotesTab.CHECKLIST to stringResource(Res.string.notes_tab_checklist),
                    ),
                    selected = activeTab,
                    onSelect = { activeTab = it },
                )

                Spacer(modifier = Modifier.height(18.dp))

                if (activeTab == NotesTab.NOTES) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surfaceCard,
                        border = BorderStroke(0.5.dp, colors.hairline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CalmTextField(
                                value = noteTitle,
                                onValueChange = { noteTitle = it },
                                label = stringResource(Res.string.notes_new_title),
                            )
                            CalmTextField(
                                value = noteBody,
                                onValueChange = { noteBody = it },
                                label = stringResource(Res.string.notes_new_body),
                            )
                            CalmPrimaryButton(
                                text = stringResource(Res.string.notes_action_save),
                                enabled = noteTitle.isNotBlank() || noteBody.isNotBlank(),
                                onClick = {
                                    onSaveNote(noteTitle, noteBody)
                                    noteTitle = ""
                                    noteBody = ""
                                },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    val filteredNotes = if (noteSearch.isBlank()) {
                        state.notes
                    } else {
                        state.notes.filter {
                            it.title.contains(noteSearch, ignoreCase = true) ||
                                it.body.contains(noteSearch, ignoreCase = true)
                        }
                    }

                    if (state.notes.isNotEmpty()) {
                        IosSearchPill(
                            value = noteSearch,
                            onValueChange = { noteSearch = it },
                            placeholder = stringResource(Res.string.notes_search_placeholder),
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    if (filteredNotes.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp, horizontal = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = stringResource(Res.string.notes_empty),
                                style = DrakduTheme.typography.cardTitle,
                                color = colors.textPrimary,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = stringResource(Res.string.notes_empty_hint),
                                style = DrakduTheme.typography.bodySmall,
                                color = colors.textSecondary,
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = colors.surfaceCard,
                            border = BorderStroke(0.5.dp, colors.hairline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                filteredNotes.forEachIndexed { idx, note ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
                                        verticalAlignment = Alignment.Top,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = note.title,
                                                style = DrakduTheme.typography.body.copy(
                                                    fontSize = 15.5.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (note.body.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = note.body,
                                                    style = DrakduTheme.typography.bodySmall,
                                                    color = colors.textSecondary,
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onDeleteNote(note.id) },
                                            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                                        ) {
                                            Icon(
                                                imageVector = CalmIcons.Close,
                                                contentDescription = stringResource(Res.string.action_remove),
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                        }
                                    }
                                    if (idx < filteredNotes.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 16.dp),
                                            thickness = 0.5.dp,
                                            color = colors.hairline,
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    val doneCount = state.checklist.count { it.checked }
                    val totalCount = state.checklist.size
                    val progress = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount.toFloat()
                    val animatedProgress by animateFloatAsState(
                        targetValue = progress,
                        animationSpec = spring(dampingRatio = 0.85f, stiffness = 320f),
                        label = "chk-progress",
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(Res.string.checklist_progress, doneCount, totalCount),
                            style = DrakduTheme.typography.caption.copy(
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = colors.primary,
                        )
                        if (doneCount > 0) {
                            TextButton(
                                onClick = onClearCompletedChecklist,
                                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                            ) {
                                Text(
                                    text = stringResource(Res.string.checklist_clear_done),
                                    style = DrakduTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        color = colors.primary,
                        trackColor = colors.surfaceSubtle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                    )
                    Spacer(modifier = Modifier.height(14.dp))

                    // Checklist Tab
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CalmTextField(
                            value = newCheckItem,
                            onValueChange = { newCheckItem = it },
                            label = stringResource(Res.string.checklist_add_placeholder),
                            modifier = Modifier.weight(1f),
                        )
                        CalmSecondaryButton(
                            text = stringResource(Res.string.checklist_action_add),
                            enabled = newCheckItem.isNotBlank(),
                            onClick = {
                                onAddChecklist(newCheckItem)
                                newCheckItem = ""
                            },
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surfaceCard,
                        border = BorderStroke(0.5.dp, colors.hairline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            state.checklist.forEachIndexed { idx, item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 52.dp)
                                        .clickable { onToggleChecklist(item.id) }
                                        .pointerHoverIcon(PointerIcon.Hand)
                                        .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    val checkPop by animateFloatAsState(
                                        targetValue = if (item.checked) 1f else 0.92f,
                                        animationSpec = spring(dampingRatio = 0.65f, stiffness = 500f),
                                        label = "chk-pop",
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .graphicsLayer {
                                                scaleX = checkPop
                                                scaleY = checkPop
                                            }
                                            .background(
                                                if (item.checked) colors.primary else colors.surfaceSubtle,
                                                CircleShape,
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (item.checked) {
                                            Icon(
                                                imageVector = CalmIcons.Check,
                                                contentDescription = null,
                                                tint = colors.onPrimary,
                                                modifier = Modifier.size(13.dp),
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = item.label,
                                        style = DrakduTheme.typography.body.copy(
                                            fontSize = 15.sp,
                                            textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                                        ),
                                        color = if (item.checked) colors.textSecondary else colors.textPrimary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = { onDeleteChecklist(item.id) },
                                        modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                                    ) {
                                        Icon(
                                            imageVector = CalmIcons.Close,
                                            contentDescription = stringResource(Res.string.action_remove),
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                }
                                if (idx < state.checklist.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 48.dp),
                                        thickness = 0.5.dp,
                                        color = colors.hairline,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    CalmPrimaryButton(
                        text = stringResource(Res.string.survival_export_card),
                        onClick = onExportEmergencyCard,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(
                            onClick = onResetChecklist,
                            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                        ) {
                            Text(
                                text = stringResource(Res.string.checklist_reset),
                                style = DrakduTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.textSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

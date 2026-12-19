package io.github.aniketsinghwork.drakdu.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aniketsinghwork.drakdu.core.DrawerCategory
import io.github.aniketsinghwork.drakdu.core.ModuleCatalog
import io.github.aniketsinghwork.drakdu.core.ModuleFilter
import io.github.aniketsinghwork.drakdu.core.OfflineModuleEntry
import io.github.aniketsinghwork.drakdu.core.OfflineModuleId
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.cd_close
import io.github.aniketsinghwork.drakdu.resources.mod_ai_meta
import io.github.aniketsinghwork.drakdu.resources.mod_ai_title
import io.github.aniketsinghwork.drakdu.resources.mod_maps_meta
import io.github.aniketsinghwork.drakdu.resources.mod_maps_title
import io.github.aniketsinghwork.drakdu.resources.mod_medical_meta
import io.github.aniketsinghwork.drakdu.resources.mod_medical_title
import io.github.aniketsinghwork.drakdu.resources.mod_mesh_meta
import io.github.aniketsinghwork.drakdu.resources.mod_mesh_title
import io.github.aniketsinghwork.drakdu.resources.mod_ocr_meta
import io.github.aniketsinghwork.drakdu.resources.mod_ocr_title
import io.github.aniketsinghwork.drakdu.resources.mod_whisper_meta
import io.github.aniketsinghwork.drakdu.resources.mod_whisper_title
import io.github.aniketsinghwork.drakdu.resources.mod_wiki_meta
import io.github.aniketsinghwork.drakdu.resources.mod_wiki_title
import io.github.aniketsinghwork.drakdu.resources.modules_action_get
import io.github.aniketsinghwork.drakdu.resources.modules_action_installed
import io.github.aniketsinghwork.drakdu.resources.modules_action_remove
import io.github.aniketsinghwork.drakdu.resources.modules_brick3_note
import io.github.aniketsinghwork.drakdu.resources.modules_filter_ai
import io.github.aniketsinghwork.drakdu.resources.modules_filter_all
import io.github.aniketsinghwork.drakdu.resources.modules_filter_knowledge
import io.github.aniketsinghwork.drakdu.resources.modules_filter_network
import io.github.aniketsinghwork.drakdu.resources.modules_filter_tools
import io.github.aniketsinghwork.drakdu.resources.modules_free_space
import io.github.aniketsinghwork.drakdu.resources.modules_import_checksum_error
import io.github.aniketsinghwork.drakdu.resources.modules_import_invalid
import io.github.aniketsinghwork.drakdu.resources.modules_import_pack
import io.github.aniketsinghwork.drakdu.resources.modules_import_schema_error
import io.github.aniketsinghwork.drakdu.resources.modules_import_size_error
import io.github.aniketsinghwork.drakdu.resources.modules_import_success
import io.github.aniketsinghwork.drakdu.resources.modules_import_too_large
import io.github.aniketsinghwork.drakdu.resources.modules_pack_meta
import io.github.aniketsinghwork.drakdu.resources.modules_search
import io.github.aniketsinghwork.drakdu.resources.modules_section_installed
import io.github.aniketsinghwork.drakdu.resources.modules_title
import io.github.aniketsinghwork.drakdu.ui.components.CalmCallout
import io.github.aniketsinghwork.drakdu.ui.components.CalmIcons
import io.github.aniketsinghwork.drakdu.ui.components.CalloutTone
import io.github.aniketsinghwork.drakdu.ui.components.IosSearchPill
import io.github.aniketsinghwork.drakdu.ui.state.DrakduUiState
import io.github.aniketsinghwork.drakdu.ui.state.PackFeedback
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme
import io.github.aniketsinghwork.drakdu.ui.theme.ToolAccent
import org.jetbrains.compose.resources.stringResource

/**
 * Full-bleed iOS modal sheet for browsing/installing offline `.pack` modules.
 * Matches Stitch Screen 03 ("Add Modules").
 */
@Composable
fun AddModulesSheet(
    state: DrakduUiState,
    onClose: () -> Unit,
    onSelectFilter: (ModuleFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onImportLocalPack: () -> Unit,
    onUninstallPack: (String) -> Unit,
    onOpenBuiltInReader: () -> Unit,
) {
    val colors = DrakduTheme.colors
    var showPackInfo by remember { mutableStateOf(false) }

    val resolvedRows = ModuleCatalog.filterBy(state.moduleFilter).map { entry ->
        val sizeStr = ModuleCatalog.formatCompactSize(entry.sizeBytes)
        val (title, meta, icon) = when (entry.id) {
            OfflineModuleId.WIKIPEDIA_EN -> Triple(
                stringResource(Res.string.mod_wiki_title),
                stringResource(Res.string.mod_wiki_meta, sizeStr),
                CalmIcons.BookOpen,
            )
            OfflineModuleId.OFFLINE_MAPS -> Triple(
                stringResource(Res.string.mod_maps_title),
                stringResource(Res.string.mod_maps_meta, sizeStr),
                CalmIcons.MapFold,
            )
            OfflineModuleId.MEDICAL_GUIDE -> Triple(
                stringResource(Res.string.mod_medical_title),
                stringResource(Res.string.mod_medical_meta, sizeStr),
                CalmIcons.FirstAid,
            )
            OfflineModuleId.LOCAL_ASSISTANT_4B -> Triple(
                stringResource(Res.string.mod_ai_title),
                stringResource(Res.string.mod_ai_meta, sizeStr),
                CalmIcons.Sparkle,
            )
            OfflineModuleId.WHISPER_VOICE -> Triple(
                stringResource(Res.string.mod_whisper_title),
                stringResource(Res.string.mod_whisper_meta, sizeStr),
                CalmIcons.MicWave,
            )
            OfflineModuleId.MESH_RELAY -> Triple(
                stringResource(Res.string.mod_mesh_title),
                stringResource(Res.string.mod_mesh_meta, sizeStr),
                CalmIcons.MeshNodes,
            )
            OfflineModuleId.OCR_LANGUAGES -> Triple(
                stringResource(Res.string.mod_ocr_title),
                stringResource(Res.string.mod_ocr_meta, sizeStr),
                CalmIcons.ScanText,
            )
        }
        ModuleRowUi(entry, title, meta, icon)
    }

    val query = state.moduleSearchQuery.trim()
    val visibleRows = if (query.isEmpty()) {
        resolvedRows
    } else {
        resolvedRows.filter {
            it.title.contains(query, ignoreCase = true) ||
                it.meta.contains(query, ignoreCase = true)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x47122328))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose,
            ),
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = colors.canvas,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(top = 12.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp),
                ) {
                    Spacer(modifier = Modifier.height(10.dp))

                    // iOS sheet grabber handle
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .width(36.dp)
                                .height(4.dp)
                                .background(colors.outlineDashed.copy(alpha = 0.7f), RoundedCornerShape(999.dp)),
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Modal header: centered title + circular close button
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(Res.string.modules_title),
                            style = DrakduTheme.typography.cardTitle.copy(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = colors.textPrimary,
                            modifier = Modifier.align(Alignment.Center),
                        )
                        Surface(
                            onClick = onClose,
                            shape = CircleShape,
                            color = colors.surfaceSubtle,
                            modifier = Modifier
                                .size(34.dp)
                                .align(Alignment.CenterEnd)
                                .pointerHoverIcon(PointerIcon.Hand),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = CalmIcons.Close,
                                    contentDescription = stringResource(Res.string.cd_close),
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    IosSearchPill(
                        value = state.moduleSearchQuery,
                        onValueChange = onSearchChange,
                        placeholder = stringResource(Res.string.modules_search),
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Compact filter pill strip
                    ModuleFilterStrip(
                        selected = state.moduleFilter,
                        onSelect = onSelectFilter,
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    // Grouped inset module card
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = colors.surfaceCard,
                        border = BorderStroke(0.5.dp, colors.hairline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            visibleRows.forEachIndexed { idx, row ->
                                val accent: ToolAccent = when (row.entry.category) {
                                    DrawerCategory.KNOWLEDGE -> colors.catKnowledge
                                    DrawerCategory.LOCAL_AI -> colors.catAi
                                    DrawerCategory.FILES -> colors.catUtilities
                                    DrawerCategory.NETWORK -> colors.catNetwork
                                    DrawerCategory.UTILITIES -> colors.catUtilities
                                    DrawerCategory.SURVIVAL -> colors.catSurvival
                                }
                                ModuleListRow(
                                    title = row.title,
                                    meta = row.meta,
                                    icon = row.icon,
                                    accent = accent,
                                    installed = row.entry.builtInOrInstalled,
                                    onActionClick = {
                                        if (row.entry.builtInOrInstalled) {
                                            onOpenBuiltInReader()
                                        } else {
                                            showPackInfo = true
                                        }
                                    },
                                )
                                if (idx < visibleRows.lastIndex) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 74.dp),
                                        thickness = 0.5.dp,
                                        color = colors.hairline,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Real user-imported .pack v1 modules
                    if (state.installedPacks.isNotEmpty()) {
                        Text(
                            text = stringResource(Res.string.modules_section_installed),
                            style = DrakduTheme.typography.caption.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.8.sp,
                            ),
                            color = colors.textSecondary,
                            modifier = Modifier.padding(start = 6.dp, bottom = 8.dp),
                        )
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = colors.surfaceCard,
                            border = BorderStroke(0.5.dp, colors.hairline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                state.installedPacks.forEachIndexed { idx, rec ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .background(colors.catKnowledge.container, RoundedCornerShape(11.dp)),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                imageVector = CalmIcons.PackArchive,
                                                contentDescription = null,
                                                tint = colors.catKnowledge.content,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = rec.title,
                                                style = DrakduTheme.typography.body.copy(
                                                    fontSize = 15.sp,
                                                    fontWeight = FontWeight.Medium,
                                                ),
                                                color = colors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = stringResource(
                                                    Res.string.modules_pack_meta,
                                                    rec.version,
                                                    rec.articleCount,
                                                    ModuleCatalog.formatCompactSize(rec.sizeBytes),
                                                ),
                                                style = DrakduTheme.typography.caption.copy(fontSize = 12.sp),
                                                color = colors.textSecondary,
                                                maxLines = 1,
                                            )
                                        }
                                        Surface(
                                            onClick = { onUninstallPack(rec.id) },
                                            shape = RoundedCornerShape(999.dp),
                                            color = colors.dangerContainer,
                                            modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
                                        ) {
                                            Text(
                                                text = stringResource(Res.string.modules_action_remove),
                                                style = DrakduTheme.typography.caption.copy(
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = colors.danger,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                            )
                                        }
                                    }
                                    if (idx < state.installedPacks.lastIndex) {
                                        HorizontalDivider(
                                            modifier = Modifier.padding(start = 66.dp),
                                            thickness = 0.5.dp,
                                            color = colors.hairline,
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    // Import .pack File single inset row (real local file picker + SHA-256 verification)
                    Surface(
                        onClick = onImportLocalPack,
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
                                imageVector = CalmIcons.PackArchive,
                                contentDescription = null,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(21.dp),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(Res.string.modules_import_pack),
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

                    val feedback = state.packFeedback
                    AnimatedVisibility(visible = feedback != null) {
                        if (feedback != null) {
                            val (msg, tone) = when (feedback) {
                                is PackFeedback.Installed -> stringResource(
                                    Res.string.modules_import_success,
                                    feedback.title,
                                    feedback.articleCount,
                                ) to CalloutTone.POSITIVE
                                PackFeedback.ChecksumMismatch -> stringResource(Res.string.modules_import_checksum_error) to CalloutTone.ERROR
                                PackFeedback.SizeMismatch -> stringResource(Res.string.modules_import_size_error) to CalloutTone.ERROR
                                is PackFeedback.UnsupportedSchema -> stringResource(
                                    Res.string.modules_import_schema_error,
                                    feedback.version,
                                ) to CalloutTone.WARNING
                                PackFeedback.InvalidFormat -> stringResource(Res.string.modules_import_invalid) to CalloutTone.WARNING
                                PackFeedback.TooLarge -> stringResource(Res.string.modules_import_too_large) to CalloutTone.WARNING
                            }
                            Column {
                                Spacer(modifier = Modifier.height(12.dp))
                                CalmCallout(message = msg, tone = tone)
                            }
                        }
                    }

                    AnimatedVisibility(visible = showPackInfo && feedback == null) {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            CalmCallout(
                                message = stringResource(Res.string.modules_brick3_note),
                                tone = CalloutTone.INFO,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Quiet free-space caption (no gauge, no progress bar)
                    if (state.freeStorageBytes > 0L) {
                        Text(
                            text = stringResource(
                                Res.string.modules_free_space,
                                ModuleCatalog.formatCompactSize(state.freeStorageBytes),
                            ),
                            style = DrakduTheme.typography.caption.copy(fontSize = 12.5.sp),
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                }
            }
        }
    }
}

private data class ModuleRowUi(
    val entry: OfflineModuleEntry,
    val title: String,
    val meta: String,
    val icon: ImageVector,
)

@Composable
private fun ModuleFilterStrip(
    selected: ModuleFilter,
    onSelect: (ModuleFilter) -> Unit,
) {
    val colors = DrakduTheme.colors
    val filters = listOf(
        ModuleFilter.ALL to stringResource(Res.string.modules_filter_all),
        ModuleFilter.KNOWLEDGE to stringResource(Res.string.modules_filter_knowledge),
        ModuleFilter.AI to stringResource(Res.string.modules_filter_ai),
        ModuleFilter.TOOLS to stringResource(Res.string.modules_filter_tools),
        ModuleFilter.NETWORK to stringResource(Res.string.modules_filter_network),
    )

    Surface(
        shape = RoundedCornerShape(999.dp),
        color = colors.surfaceSubtle,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            filters.forEach { (filter, label) ->
                val isSelected = filter == selected
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (isSelected) colors.surfaceCard else Color.Transparent)
                        .clickable { onSelect(filter) }
                        .pointerHoverIcon(PointerIcon.Hand)
                        .padding(vertical = 7.dp, horizontal = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = DrakduTheme.typography.caption.copy(
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = if (isSelected) colors.textPrimary else colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun ModuleListRow(
    title: String,
    meta: String,
    icon: ImageVector,
    accent: ToolAccent,
    installed: Boolean,
    onActionClick: () -> Unit,
) {
    val colors = DrakduTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onActionClick)
            .pointerHoverIcon(PointerIcon.Hand)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(accent.container, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent.content,
                modifier = Modifier.size(22.dp),
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = DrakduTheme.typography.body.copy(
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = meta,
                style = DrakduTheme.typography.caption.copy(fontSize = 12.5.sp),
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        if (installed) {
            Icon(
                imageVector = CalmIcons.CircleCheck,
                contentDescription = stringResource(Res.string.modules_action_installed),
                tint = colors.textSecondary,
                modifier = Modifier.size(22.dp),
            )
        } else {
            Surface(
                onClick = onActionClick,
                shape = RoundedCornerShape(999.dp),
                color = colors.primaryContainer,
                modifier = Modifier.pointerHoverIcon(PointerIcon.Hand),
            ) {
                Text(
                    text = stringResource(Res.string.modules_action_get),
                    style = DrakduTheme.typography.caption.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = colors.primary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                )
            }
        }
    }
}

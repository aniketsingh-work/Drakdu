package io.github.aniketsinghwork.drakdu.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aniketsinghwork.drakdu.core.DrawerCategory
import io.github.aniketsinghwork.drakdu.core.ModuleFilter
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.cat_files
import io.github.aniketsinghwork.drakdu.resources.cat_knowledge
import io.github.aniketsinghwork.drakdu.resources.cat_local_ai
import io.github.aniketsinghwork.drakdu.resources.cat_network
import io.github.aniketsinghwork.drakdu.resources.cat_survival
import io.github.aniketsinghwork.drakdu.resources.cat_utilities
import io.github.aniketsinghwork.drakdu.resources.cd_close
import io.github.aniketsinghwork.drakdu.resources.item_add
import io.github.aniketsinghwork.drakdu.resources.item_assistant_short
import io.github.aniketsinghwork.drakdu.resources.item_calculator_short
import io.github.aniketsinghwork.drakdu.resources.item_checklist_short
import io.github.aniketsinghwork.drakdu.resources.item_compress_short
import io.github.aniketsinghwork.drakdu.resources.item_convert_short
import io.github.aniketsinghwork.drakdu.resources.item_electronics
import io.github.aniketsinghwork.drakdu.resources.item_field_botany
import io.github.aniketsinghwork.drakdu.resources.item_file_drop_short
import io.github.aniketsinghwork.drakdu.resources.item_file_tools_short
import io.github.aniketsinghwork.drakdu.resources.item_first_aid_short
import io.github.aniketsinghwork.drakdu.resources.item_guides_short
import io.github.aniketsinghwork.drakdu.resources.item_pdf_studio_short
import io.github.aniketsinghwork.drakdu.resources.item_qr_short
import io.github.aniketsinghwork.drakdu.resources.item_text_tools_short
import io.github.aniketsinghwork.drakdu.resources.item_local_host_short
import io.github.aniketsinghwork.drakdu.resources.item_medical_guide
import io.github.aniketsinghwork.drakdu.resources.item_merge_short
import io.github.aniketsinghwork.drakdu.resources.item_mesh_chat_short
import io.github.aniketsinghwork.drakdu.resources.item_ocr_short
import io.github.aniketsinghwork.drakdu.resources.item_offline_maps
import io.github.aniketsinghwork.drakdu.resources.item_open_pdf_short
import io.github.aniketsinghwork.drakdu.resources.item_radio_short
import io.github.aniketsinghwork.drakdu.resources.item_scratch_note_short
import io.github.aniketsinghwork.drakdu.resources.item_security_short
import io.github.aniketsinghwork.drakdu.resources.item_settings_short
import io.github.aniketsinghwork.drakdu.resources.item_solar_still_short
import io.github.aniketsinghwork.drakdu.resources.item_split_short
import io.github.aniketsinghwork.drakdu.resources.item_star_chart
import io.github.aniketsinghwork.drakdu.resources.item_transcribe_short
import io.github.aniketsinghwork.drakdu.resources.item_translate_short
import io.github.aniketsinghwork.drakdu.resources.item_wikipedia
import io.github.aniketsinghwork.drakdu.resources.item_wiktionary
import io.github.aniketsinghwork.drakdu.resources.item_wikivoyage
import io.github.aniketsinghwork.drakdu.resources.pdf_tab_docx
import io.github.aniketsinghwork.drakdu.resources.pdf_tab_from_images
import io.github.aniketsinghwork.drakdu.resources.pdf_tab_numbers
import io.github.aniketsinghwork.drakdu.resources.pdf_tab_organize
import io.github.aniketsinghwork.drakdu.resources.pdf_tab_redact
import io.github.aniketsinghwork.drakdu.resources.pdf_tab_watermark
import io.github.aniketsinghwork.drakdu.resources.photo_short
import io.github.aniketsinghwork.drakdu.resources.survival_export_card_short
import io.github.aniketsinghwork.drakdu.ui.components.CalmIcons
import io.github.aniketsinghwork.drakdu.ui.components.IosCircleIconButton
import io.github.aniketsinghwork.drakdu.ui.components.iosPressScale
import io.github.aniketsinghwork.drakdu.ui.state.DrakduScreen
import io.github.aniketsinghwork.drakdu.ui.state.PdfStudioTab
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme
import io.github.aniketsinghwork.drakdu.ui.theme.ToolAccent
import org.jetbrains.compose.resources.stringResource

private data class DrawerToolTile(
    val icon: ImageVector,
    val label: String,
    val isAddTile: Boolean = false,
    val onClick: () -> Unit,
)

/**
 * Frosted iOS App Library folder expansion overlay.
 * Matches Stitch Screen 02 ("Knowledge") with clean 3-column squircle grid + dashed "+ Add" tile.
 */
@Composable
fun CategoryDrawerOverlay(
    category: DrawerCategory,
    onClose: () -> Unit,
    onOpenScreen: (DrakduScreen) -> Unit,
    onOpenPdfStudio: (PdfStudioTab) -> Unit,
    onOpenArticle: (String) -> Unit,
    onOpenKnowledgeList: () -> Unit,
    onOpenNotes: (startOnChecklist: Boolean) -> Unit,
    onOpenAddModules: (ModuleFilter) -> Unit,
    onQuickOpenPdf: () -> Unit,
    onExportEmergencyCard: () -> Unit = {},
) {
    val colors = DrakduTheme.colors
    val title = when (category) {
        DrawerCategory.KNOWLEDGE -> stringResource(Res.string.cat_knowledge)
        DrawerCategory.LOCAL_AI -> stringResource(Res.string.cat_local_ai)
        DrawerCategory.FILES -> stringResource(Res.string.cat_files)
        DrawerCategory.NETWORK -> stringResource(Res.string.cat_network)
        DrawerCategory.UTILITIES -> stringResource(Res.string.cat_utilities)
        DrawerCategory.SURVIVAL -> stringResource(Res.string.cat_survival)
    }

    val accent: ToolAccent = when (category) {
        DrawerCategory.KNOWLEDGE -> colors.catKnowledge
        DrawerCategory.LOCAL_AI -> colors.catAi
        DrawerCategory.FILES -> colors.catFiles
        DrawerCategory.NETWORK -> colors.catNetwork
        DrawerCategory.UTILITIES -> colors.catUtilities
        DrawerCategory.SURVIVAL -> colors.catSurvival
    }

    val addLabel = stringResource(Res.string.item_add)
    val items: List<DrawerToolTile> = when (category) {
        DrawerCategory.KNOWLEDGE -> listOf(
            DrawerToolTile(CalmIcons.BookOpen, stringResource(Res.string.item_guides_short)) {
                onOpenKnowledgeList()
            },
            DrawerToolTile(CalmIcons.Globe, stringResource(Res.string.item_wikipedia)) {
                onOpenArticle("solar-still")
            },
            DrawerToolTile(CalmIcons.FirstAid, stringResource(Res.string.item_medical_guide)) {
                onOpenArticle("severe-bleeding")
            },
            DrawerToolTile(CalmIcons.Bookmark, stringResource(Res.string.item_wiktionary)) {
                onOpenAddModules(ModuleFilter.KNOWLEDGE)
            },
            DrawerToolTile(CalmIcons.Compass, stringResource(Res.string.item_wikivoyage)) {
                onOpenArticle("essential-knots")
            },
            DrawerToolTile(CalmIcons.MapFold, stringResource(Res.string.item_offline_maps)) {
                onOpenAddModules(ModuleFilter.KNOWLEDGE)
            },
            DrawerToolTile(CalmIcons.Leaf, stringResource(Res.string.item_field_botany)) {
                onOpenArticle("water-purification")
            },
            DrawerToolTile(CalmIcons.Chip, stringResource(Res.string.item_electronics)) {
                onOpenArticle("sos-signals")
            },
            DrawerToolTile(CalmIcons.Plus, addLabel, isAddTile = true) {
                onOpenAddModules(ModuleFilter.KNOWLEDGE)
            },
        )
        DrawerCategory.FILES -> listOf(
            DrawerToolTile(CalmIcons.Document, stringResource(Res.string.item_pdf_studio_short)) {
                onOpenPdfStudio(PdfStudioTab.COMPRESS)
            },
            DrawerToolTile(CalmIcons.Merge, stringResource(Res.string.item_merge_short)) {
                onOpenPdfStudio(PdfStudioTab.MERGE)
            },
            DrawerToolTile(CalmIcons.Split, stringResource(Res.string.item_split_short)) {
                onOpenPdfStudio(PdfStudioTab.SPLIT)
            },
            DrawerToolTile(CalmIcons.Compress, stringResource(Res.string.item_compress_short)) {
                onOpenPdfStudio(PdfStudioTab.COMPRESS)
            },
            DrawerToolTile(CalmIcons.Lock, stringResource(Res.string.item_security_short)) {
                onOpenPdfStudio(PdfStudioTab.SECURITY)
            },
            DrawerToolTile(CalmIcons.LibraryGrid, stringResource(Res.string.pdf_tab_organize)) {
                onOpenPdfStudio(PdfStudioTab.ORGANIZE)
            },
            DrawerToolTile(CalmIcons.MapFold, stringResource(Res.string.pdf_tab_from_images)) {
                onOpenPdfStudio(PdfStudioTab.FROM_IMAGES)
            },
            DrawerToolTile(CalmIcons.Compress, stringResource(Res.string.photo_short)) {
                onOpenScreen(DrakduScreen.PHOTO_COMPRESS)
            },
            DrawerToolTile(CalmIcons.ScanText, stringResource(Res.string.pdf_tab_watermark)) {
                onOpenPdfStudio(PdfStudioTab.WATERMARK)
            },
            DrawerToolTile(CalmIcons.Document, stringResource(Res.string.pdf_tab_numbers)) {
                onOpenPdfStudio(PdfStudioTab.PAGE_NUMBERS)
            },
            DrawerToolTile(CalmIcons.Lock, stringResource(Res.string.pdf_tab_redact)) {
                onOpenPdfStudio(PdfStudioTab.REDACT)
            },
            DrawerToolTile(CalmIcons.Document, stringResource(Res.string.pdf_tab_docx)) {
                onOpenPdfStudio(PdfStudioTab.DOCX_TO_PDF)
            },
            DrawerToolTile(CalmIcons.FileDrop, stringResource(Res.string.item_open_pdf_short)) {
                onClose()
                onQuickOpenPdf()
            },
            DrawerToolTile(CalmIcons.Plus, addLabel, isAddTile = true) {
                onOpenAddModules(ModuleFilter.TOOLS)
            },
        )
        DrawerCategory.LOCAL_AI -> listOf(
            DrawerToolTile(CalmIcons.Sparkle, stringResource(Res.string.item_assistant_short)) {
                onOpenScreen(DrakduScreen.LOCAL_AI)
            },
            DrawerToolTile(CalmIcons.MicWave, stringResource(Res.string.item_transcribe_short)) {
                onOpenAddModules(ModuleFilter.AI)
            },
            DrawerToolTile(CalmIcons.Translate, stringResource(Res.string.item_translate_short)) {
                onOpenAddModules(ModuleFilter.AI)
            },
            DrawerToolTile(CalmIcons.ScanText, stringResource(Res.string.item_ocr_short)) {
                onOpenAddModules(ModuleFilter.TOOLS)
            },
            DrawerToolTile(CalmIcons.Plus, addLabel, isAddTile = true) {
                onOpenAddModules(ModuleFilter.AI)
            },
        )
        DrawerCategory.NETWORK -> listOf(
            DrawerToolTile(CalmIcons.MeshNodes, stringResource(Res.string.item_mesh_chat_short)) {
                onOpenScreen(DrakduScreen.NETWORK)
            },
            DrawerToolTile(CalmIcons.SwapArrows, stringResource(Res.string.item_file_drop_short)) {
                onOpenScreen(DrakduScreen.NETWORK)
            },
            DrawerToolTile(CalmIcons.Radio, stringResource(Res.string.item_radio_short)) {
                onOpenAddModules(ModuleFilter.NETWORK)
            },
            DrawerToolTile(CalmIcons.AntennaHost, stringResource(Res.string.item_local_host_short)) {
                onOpenScreen(DrakduScreen.NETWORK)
            },
            DrawerToolTile(CalmIcons.Plus, addLabel, isAddTile = true) {
                onOpenAddModules(ModuleFilter.NETWORK)
            },
        )
        DrawerCategory.UTILITIES -> listOf(
            DrawerToolTile(CalmIcons.Ruler, stringResource(Res.string.item_convert_short)) {
                onOpenScreen(DrakduScreen.CONVERTER)
            },
            DrawerToolTile(CalmIcons.ScanText, stringResource(Res.string.item_text_tools_short)) {
                onOpenScreen(DrakduScreen.TEXT_TOOLS)
            },
            DrawerToolTile(CalmIcons.Calculator, stringResource(Res.string.item_calculator_short)) {
                onOpenScreen(DrakduScreen.CALCULATOR)
            },
            DrawerToolTile(CalmIcons.LibraryGrid, stringResource(Res.string.item_qr_short)) {
                onOpenScreen(DrakduScreen.QR_TOOL)
            },
            DrawerToolTile(CalmIcons.ShieldCheck, stringResource(Res.string.item_file_tools_short)) {
                onOpenScreen(DrakduScreen.FILE_TOOLS)
            },
            DrawerToolTile(CalmIcons.Notebook, stringResource(Res.string.item_scratch_note_short)) {
                onOpenNotes(false)
            },
            DrawerToolTile(CalmIcons.Checklist, stringResource(Res.string.item_checklist_short)) {
                onOpenNotes(true)
            },
            DrawerToolTile(CalmIcons.Settings, stringResource(Res.string.item_settings_short)) {
                onOpenScreen(DrakduScreen.SETTINGS)
            },
            DrawerToolTile(CalmIcons.Plus, addLabel, isAddTile = true) {
                onOpenAddModules(ModuleFilter.TOOLS)
            },
        )
        DrawerCategory.SURVIVAL -> listOf(
            DrawerToolTile(CalmIcons.Flame, stringResource(Res.string.item_solar_still_short)) {
                onOpenArticle("solar-still")
            },
            DrawerToolTile(CalmIcons.FirstAid, stringResource(Res.string.item_first_aid_short)) {
                onOpenArticle("severe-bleeding")
            },
            DrawerToolTile(CalmIcons.Checklist, stringResource(Res.string.item_checklist_short)) {
                onOpenNotes(true)
            },
            DrawerToolTile(CalmIcons.Radio, stringResource(Res.string.item_radio_short)) {
                onOpenArticle("sos-signals")
            },
            DrawerToolTile(CalmIcons.Document, stringResource(Res.string.survival_export_card_short)) {
                onClose()
                onExportEmergencyCard()
            },
            DrawerToolTile(CalmIcons.Plus, addLabel, isAddTile = true) {
                onOpenAddModules(ModuleFilter.KNOWLEDGE)
            },
        )
    }

    val dismissSource = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas.copy(alpha = 0.94f))
            .clickable(
                interactionSource = dismissSource,
                indication = null,
                onClick = onClose,
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = title,
                style = DrakduTheme.typography.screenTitle.copy(
                    fontSize = 28.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = (-0.5).sp,
                ),
                color = colors.textPrimary,
            )

            Spacer(modifier = Modifier.height(22.dp))

            val cardShape = RoundedCornerShape(32.dp)
            Surface(
                shape = cardShape,
                color = colors.surfaceCard.copy(alpha = 0.96f),
                border = BorderStroke(0.5.dp, colors.hairline),
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .shadow(
                        elevation = 16.dp,
                        shape = cardShape,
                        ambientColor = colors.shadowAmbient,
                        spotColor = colors.shadowSpot,
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 26.dp),
                    verticalArrangement = Arrangement.spacedBy(22.dp),
                ) {
                    items.chunked(3).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            row.forEach { tile ->
                                DrawerExpandedTile(
                                    tile = tile,
                                    accent = accent,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            repeat(3 - row.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(36.dp))

            IosCircleIconButton(
                icon = CalmIcons.Close,
                contentDescription = stringResource(Res.string.cd_close),
                onClick = onClose,
            )
        }
    }
}

@Composable
private fun DrawerExpandedTile(
    tile: DrawerToolTile,
    accent: ToolAccent,
    modifier: Modifier = Modifier,
) {
    val colors = DrakduTheme.colors
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .iosPressScale(interaction, 0.92f)
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = tile.onClick,
            )
            .pointerHoverIcon(PointerIcon.Hand),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (tile.isAddTile) {
            Box(
                modifier = Modifier.size(64.dp),
                contentAlignment = Alignment.Center,
            ) {
                val strokeColor = colors.outlineDashed
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRoundRect(
                        color = strokeColor,
                        cornerRadius = CornerRadius(18.dp.toPx(), 18.dp.toPx()),
                        style = Stroke(
                            width = 1.4.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                        ),
                    )
                }
                Icon(
                    imageVector = tile.icon,
                    contentDescription = tile.label,
                    tint = colors.textSecondary,
                    modifier = Modifier.size(24.dp),
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .background(accent.container, RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = tile.icon,
                    contentDescription = tile.label,
                    tint = accent.content,
                    modifier = Modifier.size(26.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = tile.label,
            style = DrakduTheme.typography.caption.copy(
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
            ),
            color = if (tile.isAddTile) colors.textSecondary else colors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

package io.github.aniketsinghwork.drakdu.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import kotlin.math.roundToInt
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aniketsinghwork.drakdu.core.CompressMode
import io.github.aniketsinghwork.drakdu.core.DiskPreflight
import io.github.aniketsinghwork.drakdu.core.ImagePdfFit
import io.github.aniketsinghwork.drakdu.core.JobQueueState
import io.github.aniketsinghwork.drakdu.core.PageNumberFormat
import io.github.aniketsinghwork.drakdu.core.PageNumberPosition
import io.github.aniketsinghwork.drakdu.core.RedactionRect
import io.github.aniketsinghwork.drakdu.core.SharpCompressPreset
import io.github.aniketsinghwork.drakdu.core.SplitMode
import io.github.aniketsinghwork.drakdu.platform.decodeImageBytes
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.action_add_pdfs
import io.github.aniketsinghwork.drakdu.resources.cd_back
import io.github.aniketsinghwork.drakdu.resources.cd_close
import io.github.aniketsinghwork.drakdu.resources.compress_cta
import io.github.aniketsinghwork.drakdu.resources.compress_mode_scanned_desc
import io.github.aniketsinghwork.drakdu.resources.compress_mode_sharp_desc
import io.github.aniketsinghwork.drakdu.resources.compress_preset_balanced
import io.github.aniketsinghwork.drakdu.resources.compress_preset_gentle
import io.github.aniketsinghwork.drakdu.resources.compress_preset_stronger
import io.github.aniketsinghwork.drakdu.resources.compress_target_label
import io.github.aniketsinghwork.drakdu.resources.label_encrypted
import io.github.aniketsinghwork.drakdu.resources.merge_cta
import io.github.aniketsinghwork.drakdu.resources.pdf_action_open_external
import io.github.aniketsinghwork.drakdu.resources.pdf_action_open_viewer
import io.github.aniketsinghwork.drakdu.resources.pdf_action_swap
import io.github.aniketsinghwork.drakdu.resources.pdf_action_use_output
import io.github.aniketsinghwork.drakdu.resources.pdf_chip_100kb
import io.github.aniketsinghwork.drakdu.resources.pdf_chip_1mb
import io.github.aniketsinghwork.drakdu.resources.pdf_chip_200kb
import io.github.aniketsinghwork.drakdu.resources.pdf_chip_500kb
import io.github.aniketsinghwork.drakdu.resources.pdf_extract_cta
import io.github.aniketsinghwork.drakdu.resources.pdf_extract_empty
import io.github.aniketsinghwork.drakdu.resources.pdf_fit_a4
import io.github.aniketsinghwork.drakdu.resources.pdf_fit_original
import io.github.aniketsinghwork.drakdu.resources.pdf_from_images_add
import io.github.aniketsinghwork.drakdu.resources.pdf_from_images_cta
import io.github.aniketsinghwork.drakdu.resources.pdf_from_images_empty
import io.github.aniketsinghwork.drakdu.resources.pdf_grid_compress_desc
import io.github.aniketsinghwork.drakdu.resources.pdf_grid_from_images_desc
import io.github.aniketsinghwork.drakdu.resources.pdf_grid_images_desc
import io.github.aniketsinghwork.drakdu.resources.pdf_grid_lock_desc
import io.github.aniketsinghwork.drakdu.resources.pdf_grid_merge_desc
import io.github.aniketsinghwork.drakdu.resources.pdf_grid_organize_desc
import io.github.aniketsinghwork.drakdu.resources.pdf_grid_rotate_desc
import io.github.aniketsinghwork.drakdu.resources.pdf_grid_split_desc
import io.github.aniketsinghwork.drakdu.resources.pdf_grid_text_desc
import io.github.aniketsinghwork.drakdu.resources.pdf_grid_view_desc
import io.github.aniketsinghwork.drakdu.resources.pdf_images_cta
import io.github.aniketsinghwork.drakdu.resources.pdf_images_desc
import io.github.aniketsinghwork.drakdu.resources.pdf_merge_hint
import io.github.aniketsinghwork.drakdu.resources.pdf_organize_cta
import io.github.aniketsinghwork.drakdu.resources.pdf_organize_delete
import io.github.aniketsinghwork.drakdu.resources.pdf_organize_hint
import io.github.aniketsinghwork.drakdu.resources.pdf_organize_left
import io.github.aniketsinghwork.drakdu.resources.pdf_organize_restore
import io.github.aniketsinghwork.drakdu.resources.pdf_organize_right
import io.github.aniketsinghwork.drakdu.resources.pdf_organize_rotate
import io.github.aniketsinghwork.drakdu.resources.pdf_page_label
import io.github.aniketsinghwork.drakdu.resources.pdf_pages_meta
import io.github.aniketsinghwork.drakdu.resources.pdf_pages_preview
import io.github.aniketsinghwork.drakdu.resources.pdf_preset_scanned
import io.github.aniketsinghwork.drakdu.resources.pdf_preset_sharp
import io.github.aniketsinghwork.drakdu.resources.pdf_rotate_180
import io.github.aniketsinghwork.drakdu.resources.pdf_rotate_270
import io.github.aniketsinghwork.drakdu.resources.pdf_rotate_90
import io.github.aniketsinghwork.drakdu.resources.pdf_rotate_cta
import io.github.aniketsinghwork.drakdu.resources.pdf_split_custom
import io.github.aniketsinghwork.drakdu.resources.pdf_split_every
import io.github.aniketsinghwork.drakdu.resources.pdf_split_first
import io.github.aniketsinghwork.drakdu.resources.pdf_split_last
import io.github.aniketsinghwork.drakdu.resources.pdf_studio_title
import io.github.aniketsinghwork.drakdu.resources.pdf_tab_compress
import io.github.aniketsinghwork.drakdu.resources.pdf_tab_docx
import io.github.aniketsinghwork.drakdu.resources.pdf_tab_from_images
import io.github.aniketsinghwork.drakdu.resources.pdf_tab_images
import io.github.aniketsinghwork.drakdu.resources.pdf_tab_merge
import io.github.aniketsinghwork.drakdu.resources.pdf_tab_numbers
import io.github.aniketsinghwork.drakdu.resources.pdf_tab_organize
import io.github.aniketsinghwork.drakdu.resources.pdf_tab_redact
import io.github.aniketsinghwork.drakdu.resources.pdf_tab_rotate
import io.github.aniketsinghwork.drakdu.resources.pdf_tab_security
import io.github.aniketsinghwork.drakdu.resources.pdf_tab_split
import io.github.aniketsinghwork.drakdu.resources.pdf_tab_text
import io.github.aniketsinghwork.drakdu.resources.pdf_tab_watermark
import io.github.aniketsinghwork.drakdu.resources.pdf_docx_cta
import io.github.aniketsinghwork.drakdu.resources.pdf_docx_hint
import io.github.aniketsinghwork.drakdu.resources.pdf_docx_pick
import io.github.aniketsinghwork.drakdu.resources.pdf_grid_docx_desc
import io.github.aniketsinghwork.drakdu.resources.pdf_grid_numbers_desc
import io.github.aniketsinghwork.drakdu.resources.pdf_grid_redact_desc
import io.github.aniketsinghwork.drakdu.resources.pdf_grid_watermark_desc
import io.github.aniketsinghwork.drakdu.resources.pdf_numbers_cta
import io.github.aniketsinghwork.drakdu.resources.pdf_numbers_fmt_num
import io.github.aniketsinghwork.drakdu.resources.pdf_numbers_fmt_page
import io.github.aniketsinghwork.drakdu.resources.pdf_numbers_fmt_slash
import io.github.aniketsinghwork.drakdu.resources.pdf_numbers_pos_bc
import io.github.aniketsinghwork.drakdu.resources.pdf_numbers_pos_be
import io.github.aniketsinghwork.drakdu.resources.pdf_numbers_pos_tc
import io.github.aniketsinghwork.drakdu.resources.pdf_numbers_pos_te
import io.github.aniketsinghwork.drakdu.resources.pdf_numbers_skip_first
import io.github.aniketsinghwork.drakdu.resources.pdf_redact_add
import io.github.aniketsinghwork.drakdu.resources.pdf_redact_bottom_label
import io.github.aniketsinghwork.drakdu.resources.pdf_redact_box_item
import io.github.aniketsinghwork.drakdu.resources.pdf_redact_clear
import io.github.aniketsinghwork.drakdu.resources.pdf_redact_cta
import io.github.aniketsinghwork.drakdu.resources.pdf_redact_drag_hint
import io.github.aniketsinghwork.drakdu.resources.pdf_redact_left_label
import io.github.aniketsinghwork.drakdu.resources.pdf_redact_page_label
import io.github.aniketsinghwork.drakdu.resources.pdf_redact_preview_unavailable
import io.github.aniketsinghwork.drakdu.resources.pdf_redact_right_label
import io.github.aniketsinghwork.drakdu.resources.pdf_redact_top_label
import io.github.aniketsinghwork.drakdu.resources.pdf_redact_warning
import io.github.aniketsinghwork.drakdu.resources.pdf_watermark_cta
import io.github.aniketsinghwork.drakdu.resources.pdf_watermark_label
import io.github.aniketsinghwork.drakdu.resources.pdf_watermark_range
import io.github.aniketsinghwork.drakdu.resources.pdf_target_chips_label
import io.github.aniketsinghwork.drakdu.resources.pdf_total_size
import io.github.aniketsinghwork.drakdu.resources.pdf_viewer_counter
import io.github.aniketsinghwork.drakdu.resources.pdf_viewer_next
import io.github.aniketsinghwork.drakdu.resources.pdf_viewer_prev
import io.github.aniketsinghwork.drakdu.resources.security_confirm_label
import io.github.aniketsinghwork.drakdu.resources.security_cta_lock
import io.github.aniketsinghwork.drakdu.resources.security_cta_unlock
import io.github.aniketsinghwork.drakdu.resources.security_lock_label
import io.github.aniketsinghwork.drakdu.resources.security_mode_lock
import io.github.aniketsinghwork.drakdu.resources.security_mode_unlock
import io.github.aniketsinghwork.drakdu.resources.security_privacy_note
import io.github.aniketsinghwork.drakdu.resources.security_unlock_label
import io.github.aniketsinghwork.drakdu.resources.split_cta
import io.github.aniketsinghwork.drakdu.resources.split_range_label
import io.github.aniketsinghwork.drakdu.resources.text_copied
import io.github.aniketsinghwork.drakdu.resources.text_copy
import io.github.aniketsinghwork.drakdu.ui.components.CalmCallout
import io.github.aniketsinghwork.drakdu.ui.components.CalmFileRow
import io.github.aniketsinghwork.drakdu.ui.components.CalmIcons
import io.github.aniketsinghwork.drakdu.ui.components.CalmOptionCard
import io.github.aniketsinghwork.drakdu.ui.components.CalmPasswordField
import io.github.aniketsinghwork.drakdu.ui.components.CalmPrimaryButton
import io.github.aniketsinghwork.drakdu.ui.components.CalmProgressCard
import io.github.aniketsinghwork.drakdu.ui.components.CalmResultCard
import io.github.aniketsinghwork.drakdu.ui.components.CalmSecondaryButton
import io.github.aniketsinghwork.drakdu.ui.components.CalmSwitchRow
import io.github.aniketsinghwork.drakdu.ui.components.CalmTextField
import io.github.aniketsinghwork.drakdu.ui.components.CalloutTone
import io.github.aniketsinghwork.drakdu.ui.components.IosCircleIconButton
import io.github.aniketsinghwork.drakdu.ui.components.IosSegmentedPill
import io.github.aniketsinghwork.drakdu.ui.components.iosPressScale
import io.github.aniketsinghwork.drakdu.ui.state.DrakduUiState
import io.github.aniketsinghwork.drakdu.ui.state.PdfStudioTab
import io.github.aniketsinghwork.drakdu.ui.state.SecurityMode
import io.github.aniketsinghwork.drakdu.ui.theme.CalmMotion
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme
import io.github.aniketsinghwork.drakdu.ui.theme.ToolAccent
import org.jetbrains.compose.resources.stringResource

/**
 * Unified iLovePDF-style offline PDF Studio with:
 * - Clean 2×4 tool grid when empty (pick straight into any workflow)
 * - Real rendered page thumbnails strip & full-screen interactive PDF Page Viewer
 * - One-tap "Open in app" external system viewer button
 * - Smooth chained workflows: Compress, Split, Merge, Rotate, Lock/Unlock, Extract Text, PDF → Images
 */
@Suppress("DEPRECATION")
@Composable
fun PdfStudioScreen(
    state: DrakduUiState,
    jobState: JobQueueState,
    onBack: () -> Unit,
    onSelectTab: (PdfStudioTab) -> Unit,
    onPickSingle: () -> Unit,
    onAddMergeFiles: () -> Unit,
    onMoveMergeFile: (Int, Int) -> Unit,
    onRemoveMergeFile: (String) -> Unit,
    onSetCompressMode: (CompressMode) -> Unit,
    onSetSharpPreset: (SharpCompressPreset) -> Unit,
    onSetUseTargetKb: (Boolean) -> Unit,
    onSetTargetKbText: (String) -> Unit,
    onSetSplitMode: (SplitMode) -> Unit,
    onSetSplitRangeText: (String) -> Unit,
    onSetRotateDegrees: (Int) -> Unit,
    onSetSecurityMode: (SecurityMode) -> Unit,
    onOpenViewer: (Int) -> Unit,
    onCloseViewer: () -> Unit,
    onStepViewerPage: (Int) -> Unit,
    onOpenExternal: () -> Unit,
    onRunCompress: (String, () -> Unit) -> Unit,
    onRunSplit: (String, () -> Unit) -> Unit,
    onRunMerge: () -> Unit,
    onRunRotate: (String, () -> Unit) -> Unit,
    onRunExtractText: (String, () -> Unit) -> Unit,
    onRunExportImages: (String, () -> Unit) -> Unit,
    onRunUnlock: (String, () -> Unit) -> Unit,
    onRunLock: (String, String, () -> Unit) -> Unit,
    onAddImagesForPdf: () -> Unit,
    onMoveImageForPdf: (Int, Int) -> Unit,
    onRemoveImageForPdf: (String) -> Unit,
    onSetImagesFit: (ImagePdfFit) -> Unit,
    onRunImagesToPdf: () -> Unit,
    onMoveOrganizerPage: (Int, Int) -> Unit,
    onRotateOrganizerPage: (Int) -> Unit,
    onDeleteOrganizerPage: (Int) -> Unit,
    onRestoreOrganizerPages: () -> Unit,
    onRunOrganizePages: (String, () -> Unit) -> Unit,
    onPickDocx: () -> Unit,
    onSetWatermarkText: (String) -> Unit,
    onSetWatermarkRange: (String) -> Unit,
    onSetPageNumPosition: (PageNumberPosition) -> Unit,
    onSetPageNumFormat: (PageNumberFormat) -> Unit,
    onSetPageNumSkipFirst: (Boolean) -> Unit,
    onAddRedactionRect: (RedactionRect) -> Unit,
    onRemoveRedactionRect: (Int) -> Unit,
    onClearRedactions: () -> Unit,
    onRunWatermark: (String, () -> Unit) -> Unit,
    onRunPageNumbers: (String, () -> Unit) -> Unit,
    onRunRedact: (String, () -> Unit) -> Unit,
    onRunDocxToPdf: () -> Unit,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    onContinueEditing: () -> Unit,
    onDiscard: () -> Unit,
) {
    val colors = DrakduTheme.colors
    val reduced = DrakduTheme.reducedMotion
    val clipboard = LocalClipboardManager.current
    val isRunning = jobState is JobQueueState.Running
    var unlockPassword by remember { mutableStateOf("") }
    var lockPassword by remember { mutableStateOf("") }
    var lockConfirm by remember { mutableStateOf("") }
    var textCopied by remember { mutableStateOf(false) }
    var redPage by remember { mutableStateOf("1") }
    var redLeft by remember { mutableStateOf("10") }
    var redTop by remember { mutableStateOf("20") }
    var redRight by remember { mutableStateOf("60") }
    var redBottom by remember { mutableStateOf("28") }

    val hasFiles = state.singleFile != null ||
        state.mergeFiles.isNotEmpty() ||
        state.imagesToPdfFiles.isNotEmpty() ||
        state.docxFile != null ||
        state.activePdfTab == PdfStudioTab.FROM_IMAGES ||
        state.activePdfTab == PdfStudioTab.DOCX_TO_PDF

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
                    .widthIn(max = 680.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IosCircleIconButton(
                        icon = CalmIcons.Back,
                        contentDescription = stringResource(Res.string.cd_back),
                        onClick = onBack,
                    )
                    IosCircleIconButton(
                        icon = CalmIcons.Plus,
                        contentDescription = stringResource(Res.string.action_add_pdfs),
                        onClick = when (state.activePdfTab) {
                            PdfStudioTab.MERGE -> onAddMergeFiles
                            PdfStudioTab.FROM_IMAGES -> onAddImagesForPdf
                            PdfStudioTab.DOCX_TO_PDF -> onPickDocx
                            else -> onPickSingle
                        },
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(Res.string.pdf_studio_title),
                    style = DrakduTheme.typography.displayTitle.copy(
                        fontSize = 32.sp,
                        letterSpacing = (-0.8).sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = colors.textPrimary,
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (!hasFiles) {
                    // Clean iLovePDF-style 2×4 Tool Grid!
                    val gridTiles = listOf(
                        PdfGridTile(CalmIcons.Compress, stringResource(Res.string.pdf_tab_compress), stringResource(Res.string.pdf_grid_compress_desc), colors.toolCompress) {
                            onSelectTab(PdfStudioTab.COMPRESS); onPickSingle()
                        },
                        PdfGridTile(CalmIcons.Split, stringResource(Res.string.pdf_tab_split), stringResource(Res.string.pdf_grid_split_desc), colors.toolSplit) {
                            onSelectTab(PdfStudioTab.SPLIT); onPickSingle()
                        },
                        PdfGridTile(CalmIcons.Merge, stringResource(Res.string.pdf_tab_merge), stringResource(Res.string.pdf_grid_merge_desc), colors.toolMerge) {
                            onSelectTab(PdfStudioTab.MERGE); onAddMergeFiles()
                        },
                        PdfGridTile(CalmIcons.LibraryGrid, stringResource(Res.string.pdf_tab_organize), stringResource(Res.string.pdf_grid_organize_desc), colors.catKnowledge) {
                            onSelectTab(PdfStudioTab.ORGANIZE); onPickSingle()
                        },
                        PdfGridTile(CalmIcons.MapFold, stringResource(Res.string.pdf_tab_from_images), stringResource(Res.string.pdf_grid_from_images_desc), colors.catSurvival) {
                            onSelectTab(PdfStudioTab.FROM_IMAGES); onAddImagesForPdf()
                        },
                        PdfGridTile(CalmIcons.ScanText, stringResource(Res.string.pdf_tab_watermark), stringResource(Res.string.pdf_grid_watermark_desc), colors.catAi) {
                            onSelectTab(PdfStudioTab.WATERMARK); onPickSingle()
                        },
                        PdfGridTile(CalmIcons.Document, stringResource(Res.string.pdf_tab_numbers), stringResource(Res.string.pdf_grid_numbers_desc), colors.catKnowledge) {
                            onSelectTab(PdfStudioTab.PAGE_NUMBERS); onPickSingle()
                        },
                        PdfGridTile(CalmIcons.Lock, stringResource(Res.string.pdf_tab_redact), stringResource(Res.string.pdf_grid_redact_desc), colors.toolSecurity) {
                            onSelectTab(PdfStudioTab.REDACT); onPickSingle()
                        },
                        PdfGridTile(CalmIcons.Document, stringResource(Res.string.pdf_tab_docx), stringResource(Res.string.pdf_grid_docx_desc), colors.toolMerge) {
                            onSelectTab(PdfStudioTab.DOCX_TO_PDF); onPickDocx()
                        },
                        PdfGridTile(CalmIcons.SwapArrows, stringResource(Res.string.pdf_tab_rotate), stringResource(Res.string.pdf_grid_rotate_desc), colors.catUtilities) {
                            onSelectTab(PdfStudioTab.ROTATE); onPickSingle()
                        },
                        PdfGridTile(CalmIcons.Lock, stringResource(Res.string.pdf_tab_security), stringResource(Res.string.pdf_grid_lock_desc), colors.toolSecurity) {
                            onSelectTab(PdfStudioTab.SECURITY); onPickSingle()
                        },
                        PdfGridTile(CalmIcons.ScanText, stringResource(Res.string.pdf_tab_text), stringResource(Res.string.pdf_grid_text_desc), colors.catKnowledge) {
                            onSelectTab(PdfStudioTab.TEXT); onPickSingle()
                        },
                        PdfGridTile(CalmIcons.MapFold, stringResource(Res.string.pdf_tab_images), stringResource(Res.string.pdf_grid_images_desc), colors.catSurvival) {
                            onSelectTab(PdfStudioTab.IMAGES); onPickSingle()
                        },
                        PdfGridTile(CalmIcons.Eye, stringResource(Res.string.pdf_action_open_viewer), stringResource(Res.string.pdf_grid_view_desc), colors.catAi) {
                            onSelectTab(PdfStudioTab.COMPRESS); onPickSingle()
                        },
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        gridTiles.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                pair.forEach { tile ->
                                    PdfGridCard(tile = tile, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else {
                    // Active Document Header Card with Preview + Open in app + Change
                    state.singleFile?.let { file ->
                        val info = state.singleInspect
                        val sizeStr = DiskPreflight.formatBytes(file.sizeBytes)
                        val meta = if (info != null && info.pageCount > 0) {
                            stringResource(Res.string.pdf_pages_meta, info.pageCount, sizeStr)
                        } else sizeStr

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = colors.surfaceCard,
                            border = BorderStroke(0.5.dp, colors.hairline),
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .background(colors.catFiles.container, RoundedCornerShape(13.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = CalmIcons.Document,
                                            contentDescription = null,
                                            tint = colors.catFiles.content,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = file.displayName,
                                            style = DrakduTheme.typography.body.copy(
                                                fontSize = 15.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = if (info?.isEncrypted == true) "$meta · ${stringResource(Res.string.label_encrypted)}" else meta,
                                            style = DrakduTheme.typography.caption,
                                            color = colors.textSecondary,
                                            maxLines = 1,
                                        )
                                    }
                                    QuickChip(label = stringResource(Res.string.pdf_action_swap), selected = false, onClick = onPickSingle)
                                }

                                // Real actions: Preview inside Drakdu OR Open in external PDF app
                                if (info?.isEncrypted != true) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        QuickChip(
                                            label = stringResource(Res.string.pdf_action_open_viewer),
                                            selected = true,
                                            onClick = { onOpenViewer(0) },
                                        )
                                        QuickChip(
                                            label = stringResource(Res.string.pdf_action_open_external),
                                            selected = false,
                                            onClick = onOpenExternal,
                                        )
                                    }
                                }

                                // Real rendered PDF page thumbnail strip
                                if (state.pdfThumbnails.isNotEmpty()) {
                                    Text(
                                        text = stringResource(Res.string.pdf_pages_preview),
                                        style = DrakduTheme.typography.caption.copy(fontSize = 11.5.sp, fontWeight = FontWeight.Medium),
                                        color = colors.textSecondary,
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        state.pdfThumbnails.entries.sortedBy { it.key }.forEach { (idx, bytes) ->
                                            val bmp = remember(bytes) { decodeImageBytes(bytes) }
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                modifier = Modifier
                                                    .width(74.dp)
                                                    .clickable { onOpenViewer(idx) }
                                                    .pointerHoverIcon(PointerIcon.Hand),
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = Color.White,
                                                    border = BorderStroke(0.5.dp, colors.hairline),
                                                    shadowElevation = 2.dp,
                                                    modifier = Modifier.fillMaxWidth().aspectRatio(0.72f),
                                                ) {
                                                    if (bmp != null) {
                                                        Image(
                                                            bitmap = bmp,
                                                            contentDescription = stringResource(Res.string.pdf_page_label, idx + 1),
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize(),
                                                        )
                                                    }
                                                }
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = (idx + 1).toString(),
                                                    style = DrakduTheme.typography.caption.copy(fontSize = 11.sp),
                                                    color = colors.textSecondary,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Scrollable uniform pill bar covering ALL 13 PDF Studio tools
                    val toolTabs = listOf(
                        PdfStudioTab.COMPRESS to stringResource(Res.string.pdf_tab_compress),
                        PdfStudioTab.SPLIT to stringResource(Res.string.pdf_tab_split),
                        PdfStudioTab.MERGE to stringResource(Res.string.pdf_tab_merge),
                        PdfStudioTab.ORGANIZE to stringResource(Res.string.pdf_tab_organize),
                        PdfStudioTab.FROM_IMAGES to stringResource(Res.string.pdf_tab_from_images),
                        PdfStudioTab.WATERMARK to stringResource(Res.string.pdf_tab_watermark),
                        PdfStudioTab.PAGE_NUMBERS to stringResource(Res.string.pdf_tab_numbers),
                        PdfStudioTab.REDACT to stringResource(Res.string.pdf_tab_redact),
                        PdfStudioTab.DOCX_TO_PDF to stringResource(Res.string.pdf_tab_docx),
                        PdfStudioTab.ROTATE to stringResource(Res.string.pdf_tab_rotate),
                        PdfStudioTab.SECURITY to stringResource(Res.string.pdf_tab_security),
                        PdfStudioTab.TEXT to stringResource(Res.string.pdf_tab_text),
                        PdfStudioTab.IMAGES to stringResource(Res.string.pdf_tab_images),
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        toolTabs.forEach { (tab, label) ->
                            QuickChip(
                                label = label,
                                selected = state.activePdfTab == tab,
                                onClick = { onSelectTab(tab) },
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    AnimatedContent(
                        targetState = state.activePdfTab,
                        transitionSpec = {
                            val ms = if (reduced) 0 else CalmMotion.STANDARD_MS
                            (fadeIn(tween(ms)) + slideInVertically(tween(ms)) { it / 24 }) togetherWith
                                (fadeOut(tween(ms / 2)) + slideOutVertically(tween(ms / 2)) { -it / 24 })
                        },
                        label = "pdf-tool-card",
                    ) { tab ->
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
                                when (tab) {
                                    PdfStudioTab.COMPRESS -> {
                                        CalmOptionCard(
                                            title = stringResource(Res.string.pdf_preset_sharp),
                                            description = stringResource(Res.string.compress_mode_sharp_desc),
                                            selected = state.compressMode == CompressMode.KEEP_TEXT_SHARP,
                                            enabled = !isRunning,
                                            onClick = { onSetCompressMode(CompressMode.KEEP_TEXT_SHARP) },
                                        )
                                        CalmOptionCard(
                                            title = stringResource(Res.string.pdf_preset_scanned),
                                            description = stringResource(Res.string.compress_mode_scanned_desc),
                                            selected = state.compressMode == CompressMode.SMALLER_SCANNED_COPY,
                                            enabled = !isRunning,
                                            onClick = { onSetCompressMode(CompressMode.SMALLER_SCANNED_COPY) },
                                        )
                                        if (state.compressMode == CompressMode.KEEP_TEXT_SHARP) {
                                            IosSegmentedPill(
                                                options = listOf(
                                                    SharpCompressPreset.GENTLE to stringResource(Res.string.compress_preset_gentle),
                                                    SharpCompressPreset.BALANCED to stringResource(Res.string.compress_preset_balanced),
                                                    SharpCompressPreset.STRONGER to stringResource(Res.string.compress_preset_stronger),
                                                ),
                                                selected = state.sharpPreset,
                                                onSelect = onSetSharpPreset,
                                            )
                                        } else {
                                            Text(
                                                text = stringResource(Res.string.pdf_target_chips_label),
                                                style = DrakduTheme.typography.caption.copy(fontWeight = FontWeight.Medium),
                                                color = colors.textSecondary,
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                listOf(
                                                    "100" to stringResource(Res.string.pdf_chip_100kb),
                                                    "200" to stringResource(Res.string.pdf_chip_200kb),
                                                    "500" to stringResource(Res.string.pdf_chip_500kb),
                                                    "1024" to stringResource(Res.string.pdf_chip_1mb),
                                                ).forEach { (kb, label) ->
                                                    QuickChip(
                                                        label = label,
                                                        selected = state.useTargetKb && state.targetKbText == kb,
                                                        onClick = { onSetUseTargetKb(true); onSetTargetKbText(kb) },
                                                    )
                                                }
                                            }
                                            CalmTextField(
                                                value = state.targetKbText,
                                                onValueChange = { onSetUseTargetKb(it.isNotBlank()); onSetTargetKbText(it) },
                                                label = stringResource(Res.string.compress_target_label),
                                                keyboardType = KeyboardType.Number,
                                                enabled = !isRunning,
                                            )
                                        }
                                        CalmPrimaryButton(
                                            text = stringResource(Res.string.compress_cta),
                                            enabled = state.singleFile != null && !isRunning,
                                            busy = isRunning,
                                            onClick = { onRunCompress(unlockPassword) { unlockPassword = "" } },
                                        )
                                    }

                                    PdfStudioTab.SPLIT -> {
                                        val pageCount = state.singleInspect?.pageCount
                                        Row(
                                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            QuickChip(stringResource(Res.string.pdf_split_every), state.splitMode == SplitMode.EVERY_PAGE) {
                                                onSetSplitMode(SplitMode.EVERY_PAGE)
                                            }
                                            QuickChip(stringResource(Res.string.pdf_split_first), state.splitMode == SplitMode.EXTRACT_SINGLE_PDF && state.splitRangeText == "1") {
                                                onSetSplitMode(SplitMode.EXTRACT_SINGLE_PDF); onSetSplitRangeText("1")
                                            }
                                            if (pageCount != null && pageCount > 1) {
                                                QuickChip(stringResource(Res.string.pdf_split_last), state.splitMode == SplitMode.EXTRACT_SINGLE_PDF && state.splitRangeText == pageCount.toString()) {
                                                    onSetSplitMode(SplitMode.EXTRACT_SINGLE_PDF); onSetSplitRangeText(pageCount.toString())
                                                }
                                            }
                                            QuickChip(stringResource(Res.string.pdf_split_custom), state.splitMode == SplitMode.SPLIT_BY_RANGES) {
                                                onSetSplitMode(SplitMode.SPLIT_BY_RANGES)
                                            }
                                        }
                                        if (state.splitMode != SplitMode.EVERY_PAGE) {
                                            CalmTextField(
                                                value = state.splitRangeText,
                                                onValueChange = onSetSplitRangeText,
                                                label = stringResource(Res.string.split_range_label),
                                                enabled = !isRunning,
                                            )
                                        }
                                        CalmPrimaryButton(
                                            text = stringResource(Res.string.split_cta),
                                            enabled = state.singleFile != null && !isRunning &&
                                                (state.splitMode == SplitMode.EVERY_PAGE || state.splitRangeText.isNotBlank()),
                                            busy = isRunning,
                                            onClick = { onRunSplit(unlockPassword) { unlockPassword = "" } },
                                        )
                                    }

                                    PdfStudioTab.MERGE -> {
                                        if (state.mergeFiles.isEmpty()) {
                                            Text(stringResource(Res.string.pdf_merge_hint), style = DrakduTheme.typography.bodySmall, color = colors.textSecondary)
                                        } else {
                                            val totalBytes = state.mergeFiles.sumOf { it.sizeBytes }
                                            Text(
                                                text = stringResource(Res.string.pdf_total_size, DiskPreflight.formatBytes(totalBytes)),
                                                style = DrakduTheme.typography.caption.copy(fontWeight = FontWeight.Medium),
                                                color = colors.textSecondary,
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                state.mergeFiles.forEachIndexed { idx, file ->
                                                    CalmFileRow(
                                                        fileName = file.displayName,
                                                        metadata = "#${idx + 1} · ${DiskPreflight.formatBytes(file.sizeBytes)}",
                                                        onMoveUp = if (idx > 0 && !isRunning) ({ onMoveMergeFile(idx, -1) }) else null,
                                                        onMoveDown = if (idx < state.mergeFiles.lastIndex && !isRunning) ({ onMoveMergeFile(idx, 1) }) else null,
                                                        onRemove = if (!isRunning) ({ onRemoveMergeFile(file.id) }) else null,
                                                    )
                                                }
                                            }
                                        }
                                        CalmSecondaryButton(stringResource(Res.string.action_add_pdfs), onAddMergeFiles, enabled = !isRunning, icon = CalmIcons.Plus)
                                        CalmPrimaryButton(stringResource(Res.string.merge_cta), onRunMerge, enabled = state.mergeFiles.size >= 2 && !isRunning, busy = isRunning)
                                    }

                                    PdfStudioTab.ROTATE -> {
                                        IosSegmentedPill(
                                            options = listOf(
                                                90 to stringResource(Res.string.pdf_rotate_90),
                                                180 to stringResource(Res.string.pdf_rotate_180),
                                                270 to stringResource(Res.string.pdf_rotate_270),
                                            ),
                                            selected = state.pdfRotateDegrees,
                                            onSelect = onSetRotateDegrees,
                                        )
                                        CalmPrimaryButton(
                                            text = stringResource(Res.string.pdf_rotate_cta),
                                            enabled = state.singleFile != null && !isRunning,
                                            busy = isRunning,
                                            onClick = { onRunRotate(unlockPassword) { unlockPassword = "" } },
                                        )
                                    }

                                    PdfStudioTab.SECURITY -> {
                                        IosSegmentedPill(
                                            options = listOf(
                                                SecurityMode.UNLOCK to stringResource(Res.string.security_mode_unlock),
                                                SecurityMode.LOCK to stringResource(Res.string.security_mode_lock),
                                            ),
                                            selected = state.securityMode,
                                            onSelect = onSetSecurityMode,
                                        )
                                        if (state.securityMode == SecurityMode.UNLOCK) {
                                            CalmPasswordField(unlockPassword, { unlockPassword = it }, stringResource(Res.string.security_unlock_label), enabled = !isRunning)
                                            CalmPrimaryButton(stringResource(Res.string.security_cta_unlock), enabled = state.singleFile != null && !isRunning, busy = isRunning, onClick = { onRunUnlock(unlockPassword) { unlockPassword = "" } })
                                        } else {
                                            CalmPasswordField(lockPassword, { lockPassword = it }, stringResource(Res.string.security_lock_label), enabled = !isRunning)
                                            CalmPasswordField(lockConfirm, { lockConfirm = it }, stringResource(Res.string.security_confirm_label), enabled = !isRunning)
                                            CalmPrimaryButton(
                                                text = stringResource(Res.string.security_cta_lock),
                                                enabled = state.singleFile != null && !isRunning,
                                                busy = isRunning,
                                                onClick = { onRunLock(lockPassword, lockConfirm) { lockPassword = ""; lockConfirm = "" } },
                                            )
                                        }
                                        Text(stringResource(Res.string.security_privacy_note), style = DrakduTheme.typography.caption, color = colors.textSecondary)
                                    }

                                    PdfStudioTab.TEXT -> {
                                        CalmPrimaryButton(
                                            text = stringResource(Res.string.pdf_extract_cta),
                                            enabled = state.singleFile != null && !state.extractedPdfBusy,
                                            busy = state.extractedPdfBusy,
                                            onClick = {
                                                textCopied = false
                                                onRunExtractText(unlockPassword) { unlockPassword = "" }
                                            },
                                        )
                                        state.extractedPdfText?.let { txt ->
                                            if (txt.isBlank()) {
                                                Text(stringResource(Res.string.pdf_extract_empty), style = DrakduTheme.typography.bodySmall, color = colors.textSecondary)
                                            } else {
                                                SelectionContainer {
                                                    Surface(
                                                        shape = RoundedCornerShape(14.dp),
                                                        color = colors.surfaceSubtle,
                                                        modifier = Modifier.fillMaxWidth(),
                                                    ) {
                                                        Text(
                                                            text = txt,
                                                            style = DrakduTheme.typography.bodySmall,
                                                            color = colors.textPrimary,
                                                            modifier = Modifier.padding(14.dp),
                                                        )
                                                    }
                                                }
                                                CalmSecondaryButton(
                                                    text = stringResource(if (textCopied) Res.string.text_copied else Res.string.text_copy),
                                                    onClick = { clipboard.setText(AnnotatedString(txt)); textCopied = true },
                                                )
                                            }
                                        }
                                    }

                                    PdfStudioTab.IMAGES -> {
                                        Text(stringResource(Res.string.pdf_images_desc), style = DrakduTheme.typography.bodySmall, color = colors.textSecondary)
                                        CalmPrimaryButton(
                                            text = stringResource(Res.string.pdf_images_cta),
                                            enabled = state.singleFile != null && !isRunning,
                                            busy = isRunning,
                                            onClick = { onRunExportImages(unlockPassword) { unlockPassword = "" } },
                                        )
                                    }

                                    PdfStudioTab.FROM_IMAGES -> {
                                        if (state.imagesToPdfFiles.isEmpty()) {
                                            Text(
                                                text = stringResource(Res.string.pdf_from_images_empty),
                                                style = DrakduTheme.typography.bodySmall,
                                                color = colors.textSecondary,
                                            )
                                        } else {
                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                state.imagesToPdfFiles.forEachIndexed { idx, img ->
                                                    CalmFileRow(
                                                        fileName = img.displayName,
                                                        metadata = DiskPreflight.formatBytes(img.sizeBytes),
                                                        onMoveUp = if (idx > 0) ({ onMoveImageForPdf(idx, -1) }) else null,
                                                        onMoveDown = if (idx < state.imagesToPdfFiles.lastIndex) ({ onMoveImageForPdf(idx, 1) }) else null,
                                                        onRemove = { onRemoveImageForPdf(img.id) },
                                                    )
                                                }
                                            }
                                            IosSegmentedPill(
                                                options = listOf(
                                                    ImagePdfFit.FIT_A4 to stringResource(Res.string.pdf_fit_a4),
                                                    ImagePdfFit.ORIGINAL_SIZE to stringResource(Res.string.pdf_fit_original),
                                                ),
                                                selected = state.imagesToPdfFit,
                                                onSelect = onSetImagesFit,
                                            )
                                        }
                                        CalmSecondaryButton(
                                            text = stringResource(Res.string.pdf_from_images_add),
                                            icon = CalmIcons.Plus,
                                            onClick = onAddImagesForPdf,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        CalmPrimaryButton(
                                            text = stringResource(Res.string.pdf_from_images_cta),
                                            enabled = state.imagesToPdfFiles.isNotEmpty() && !isRunning,
                                            busy = isRunning,
                                            onClick = onRunImagesToPdf,
                                        )
                                    }

                                    PdfStudioTab.ORGANIZE -> {
                                        Text(
                                            text = stringResource(Res.string.pdf_organize_hint),
                                            style = DrakduTheme.typography.bodySmall,
                                            color = colors.textSecondary,
                                        )
                                        if (state.singleFile == null) {
                                            CalmSecondaryButton(
                                                text = stringResource(Res.string.action_add_pdfs),
                                                icon = CalmIcons.Plus,
                                                onClick = onPickSingle,
                                                modifier = Modifier.fillMaxWidth(),
                                            )
                                        } else if (state.organizerEdits.isNotEmpty()) {
                                            val edits = state.organizerEdits
                                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                                edits.chunked(2).forEachIndexed { rowIdx, chunk ->
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                                    ) {
                                                        chunk.forEachIndexed { colIdx, edit ->
                                                            val globalIdx = rowIdx * 2 + colIdx
                                                            val bytes = state.pdfThumbnails[edit.sourceIndex]
                                                            val bmp = remember(bytes) { bytes?.let { decodeImageBytes(it) } }
                                                            Surface(
                                                                shape = RoundedCornerShape(14.dp),
                                                                color = colors.surfaceSubtle,
                                                                border = BorderStroke(0.5.dp, colors.hairline),
                                                                modifier = Modifier.weight(1f),
                                                            ) {
                                                                Column(
                                                                    modifier = Modifier.padding(8.dp),
                                                                    horizontalAlignment = Alignment.CenterHorizontally,
                                                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                                                ) {
                                                                    Surface(
                                                                        shape = RoundedCornerShape(8.dp),
                                                                        color = Color.White,
                                                                        modifier = Modifier
                                                                            .fillMaxWidth()
                                                                            .aspectRatio(0.75f)
                                                                            .clickable { onOpenViewer(edit.sourceIndex) }
                                                                            .pointerHoverIcon(PointerIcon.Hand),
                                                                    ) {
                                                                        if (bmp != null) {
                                                                            Image(
                                                                                bitmap = bmp,
                                                                                contentDescription = stringResource(Res.string.pdf_page_label, edit.sourceIndex + 1),
                                                                                contentScale = ContentScale.Fit,
                                                                                modifier = Modifier
                                                                                    .fillMaxSize()
                                                                                    .graphicsLayer {
                                                                                        rotationZ = edit.rotationDeltaDegrees.toFloat()
                                                                                    },
                                                                            )
                                                                        } else {
                                                                            Box(contentAlignment = Alignment.Center) {
                                                                                Text(
                                                                                    text = "${edit.sourceIndex + 1}",
                                                                                    style = DrakduTheme.typography.cardTitle,
                                                                                    color = Color(0xFF111E22),
                                                                                )
                                                                            }
                                                                        }
                                                                    }
                                                                    Text(
                                                                        text = if (edit.rotationDeltaDegrees == 0) {
                                                                            stringResource(Res.string.pdf_page_label, edit.sourceIndex + 1)
                                                                        } else {
                                                                            "${stringResource(Res.string.pdf_page_label, edit.sourceIndex + 1)} · ${edit.rotationDeltaDegrees}°"
                                                                        },
                                                                        style = DrakduTheme.typography.caption.copy(fontSize = 11.sp),
                                                                        color = colors.textPrimary,
                                                                        maxLines = 1,
                                                                    )
                                                                    Column(
                                                                        modifier = Modifier.fillMaxWidth(),
                                                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                                                    ) {
                                                                        Row(
                                                                            modifier = Modifier.fillMaxWidth(),
                                                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                                        ) {
                                                                            OrganizerMiniBtn(
                                                                                icon = CalmIcons.Back,
                                                                                cd = stringResource(Res.string.pdf_organize_left),
                                                                                enabled = globalIdx > 0,
                                                                                modifier = Modifier.weight(1f),
                                                                            ) { onMoveOrganizerPage(globalIdx, -1) }
                                                                            OrganizerMiniBtn(
                                                                                icon = CalmIcons.ChevronForward,
                                                                                cd = stringResource(Res.string.pdf_organize_right),
                                                                                enabled = globalIdx < edits.lastIndex,
                                                                                modifier = Modifier.weight(1f),
                                                                            ) { onMoveOrganizerPage(globalIdx, 1) }
                                                                        }
                                                                        Row(
                                                                            modifier = Modifier.fillMaxWidth(),
                                                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                                        ) {
                                                                            OrganizerMiniBtn(
                                                                                icon = CalmIcons.SwapArrows,
                                                                                cd = stringResource(Res.string.pdf_organize_rotate),
                                                                                enabled = true,
                                                                                modifier = Modifier.weight(1f),
                                                                            ) { onRotateOrganizerPage(globalIdx) }
                                                                            OrganizerMiniBtn(
                                                                                icon = CalmIcons.Close,
                                                                                cd = stringResource(Res.string.pdf_organize_delete),
                                                                                enabled = edits.size > 1,
                                                                                modifier = Modifier.weight(1f),
                                                                            ) { onDeleteOrganizerPage(globalIdx) }
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                        repeat(2 - chunk.size) {
                                                            Spacer(modifier = Modifier.weight(1f))
                                                        }
                                                    }
                                                }
                                            }
                                            val origCount = state.singleInspect?.pageCount ?: edits.size
                                            if (edits.size != origCount || edits.any { it.rotationDeltaDegrees != 0 }) {
                                                CalmSecondaryButton(
                                                    text = stringResource(Res.string.pdf_organize_restore),
                                                    onClick = onRestoreOrganizerPages,
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                            }
                                            CalmPrimaryButton(
                                                text = stringResource(Res.string.pdf_organize_cta, edits.size),
                                                enabled = !isRunning,
                                                busy = isRunning,
                                                onClick = { onRunOrganizePages(unlockPassword) { unlockPassword = "" } },
                                            )
                                        }
                                    }

                                    PdfStudioTab.WATERMARK -> {
                                        CalmTextField(
                                            value = state.watermarkText,
                                            onValueChange = onSetWatermarkText,
                                            label = stringResource(Res.string.pdf_watermark_label),
                                        )
                                        CalmTextField(
                                            value = state.watermarkRangeText,
                                            onValueChange = onSetWatermarkRange,
                                            label = stringResource(Res.string.pdf_watermark_range),
                                        )
                                        CalmPrimaryButton(
                                            text = stringResource(Res.string.pdf_watermark_cta),
                                            enabled = state.singleFile != null && state.watermarkText.isNotBlank() && !isRunning,
                                            busy = isRunning,
                                            onClick = { onRunWatermark(unlockPassword) { unlockPassword = "" } },
                                        )
                                    }

                                    PdfStudioTab.PAGE_NUMBERS -> {
                                        IosSegmentedPill(
                                            options = listOf(
                                                PageNumberPosition.BOTTOM_CENTER to stringResource(Res.string.pdf_numbers_pos_bc),
                                                PageNumberPosition.BOTTOM_END to stringResource(Res.string.pdf_numbers_pos_be),
                                                PageNumberPosition.TOP_CENTER to stringResource(Res.string.pdf_numbers_pos_tc),
                                                PageNumberPosition.TOP_END to stringResource(Res.string.pdf_numbers_pos_te),
                                            ),
                                            selected = state.pageNumPosition,
                                            onSelect = onSetPageNumPosition,
                                        )
                                        IosSegmentedPill(
                                            options = listOf(
                                                PageNumberFormat.NUMBER_ONLY to stringResource(Res.string.pdf_numbers_fmt_num),
                                                PageNumberFormat.X_OF_N to stringResource(Res.string.pdf_numbers_fmt_slash),
                                                PageNumberFormat.PAGE_X_OF_N to stringResource(Res.string.pdf_numbers_fmt_page),
                                            ),
                                            selected = state.pageNumFormat,
                                            onSelect = onSetPageNumFormat,
                                        )
                                        CalmSwitchRow(
                                            title = stringResource(Res.string.pdf_numbers_skip_first),
                                            checked = state.pageNumSkipFirst,
                                            onCheckedChange = onSetPageNumSkipFirst,
                                        )
                                        CalmPrimaryButton(
                                            text = stringResource(Res.string.pdf_numbers_cta),
                                            enabled = state.singleFile != null && !isRunning,
                                            busy = isRunning,
                                            onClick = { onRunPageNumbers(unlockPassword) { unlockPassword = "" } },
                                        )
                                    }

                                    PdfStudioTab.REDACT -> {
                                        CalmCallout(stringResource(Res.string.pdf_redact_warning), CalloutTone.WARNING)
                                        val maxPage = (state.singleInspect?.pageCount ?: 1).coerceAtLeast(1)
                                        val selectedPageIdx = ((redPage.toIntOrNull() ?: 1) - 1).coerceIn(0, maxPage - 1)
                                        val previewBytes = state.pdfThumbnails[selectedPageIdx]
                                        val previewBmp = remember(previewBytes) { previewBytes?.let { decodeImageBytes(it) } }
                                        if (state.singleFile != null) {
                                            Text(
                                                text = stringResource(Res.string.pdf_redact_drag_hint),
                                                style = DrakduTheme.typography.caption,
                                                color = colors.textSecondary,
                                            )
                                            if (previewBmp != null) {
                                                var canvasSize by remember(selectedPageIdx) { mutableStateOf(IntSize.Zero) }
                                                var dragStart by remember(selectedPageIdx) { mutableStateOf<Offset?>(null) }
                                                var dragEnd by remember(selectedPageIdx) { mutableStateOf<Offset?>(null) }
                                                val pageRatio = (previewBmp.width.toFloat() / previewBmp.height.coerceAtLeast(1).toFloat())
                                                    .coerceIn(0.35f, 2.6f)
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .aspectRatio(pageRatio)
                                                        .clip(RoundedCornerShape(14.dp))
                                                        .background(Color.White)
                                                        .onSizeChanged { canvasSize = it }
                                                        .pointerHoverIcon(PointerIcon.Crosshair)
                                                        .pointerInput(selectedPageIdx) {
                                                            detectDragGestures(
                                                                onDragStart = { pos ->
                                                                    dragStart = pos
                                                                    dragEnd = pos
                                                                },
                                                                onDrag = { change, _ ->
                                                                    change.consume()
                                                                    dragEnd = change.position
                                                                },
                                                                onDragEnd = {
                                                                    val s = dragStart
                                                                    val e = dragEnd
                                                                    dragStart = null
                                                                    dragEnd = null
                                                                    if (s != null && e != null && canvasSize.width > 0 && canvasSize.height > 0) {
                                                                        val w = canvasSize.width.toFloat()
                                                                        val h = canvasSize.height.toFloat()
                                                                        val l = (minOf(s.x, e.x) / w).coerceIn(0f, 0.99f)
                                                                        val r = (maxOf(s.x, e.x) / w).coerceIn(0.01f, 1f)
                                                                        val t = (minOf(s.y, e.y) / h).coerceIn(0f, 0.99f)
                                                                        val b = (maxOf(s.y, e.y) / h).coerceIn(0.01f, 1f)
                                                                        if (r - l >= 0.02f && b - t >= 0.02f) {
                                                                            redLeft = (l * 100).roundToInt().coerceIn(0, 99).toString()
                                                                            redTop = (t * 100).roundToInt().coerceIn(0, 99).toString()
                                                                            redRight = (r * 100).roundToInt().coerceIn(1, 100).toString()
                                                                            redBottom = (b * 100).roundToInt().coerceIn(1, 100).toString()
                                                                            onAddRedactionRect(RedactionRect(selectedPageIdx, l, t, r, b))
                                                                        }
                                                                    }
                                                                },
                                                                onDragCancel = {
                                                                    dragStart = null
                                                                    dragEnd = null
                                                                },
                                                            )
                                                        },
                                                ) {
                                                    Image(
                                                        bitmap = previewBmp,
                                                        contentDescription = stringResource(Res.string.pdf_page_label, selectedPageIdx + 1),
                                                        contentScale = ContentScale.FillBounds,
                                                        modifier = Modifier.fillMaxSize(),
                                                    )
                                                    Canvas(modifier = Modifier.fillMaxSize()) {
                                                        state.redactions
                                                            .filter { it.pageIndex == selectedPageIdx }
                                                            .forEach { rect ->
                                                                val rx = rect.leftFraction * size.width
                                                                val ry = rect.topFraction * size.height
                                                                val rw = (rect.rightFraction - rect.leftFraction) * size.width
                                                                val rh = (rect.bottomFraction - rect.topFraction) * size.height
                                                                drawRect(
                                                                    color = Color.Black.copy(alpha = 0.85f),
                                                                    topLeft = Offset(rx, ry),
                                                                    size = Size(rw.coerceAtLeast(1f), rh.coerceAtLeast(1f)),
                                                                )
                                                            }
                                                        val s = dragStart
                                                        val e = dragEnd
                                                        if (s != null && e != null) {
                                                            val x = minOf(s.x, e.x).coerceIn(0f, size.width)
                                                            val y = minOf(s.y, e.y).coerceIn(0f, size.height)
                                                            val w = (maxOf(s.x, e.x).coerceIn(0f, size.width) - x).coerceAtLeast(1f)
                                                            val h = (maxOf(s.y, e.y).coerceIn(0f, size.height) - y).coerceAtLeast(1f)
                                                            drawRect(
                                                                color = colors.primary.copy(alpha = 0.35f),
                                                                topLeft = Offset(x, y),
                                                                size = Size(w, h),
                                                            )
                                                            drawRect(
                                                                color = colors.primary,
                                                                topLeft = Offset(x, y),
                                                                size = Size(w, h),
                                                                style = Stroke(width = 2.dp.toPx()),
                                                            )
                                                        }
                                                    }
                                                }
                                            } else {
                                                Text(
                                                    text = stringResource(Res.string.pdf_redact_preview_unavailable),
                                                    style = DrakduTheme.typography.caption,
                                                    color = colors.textSecondary,
                                                )
                                            }
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            CalmTextField(redPage, { redPage = it.filter(Char::isDigit).take(4) }, stringResource(Res.string.pdf_redact_page_label), modifier = Modifier.weight(1f))
                                            CalmTextField(redLeft, { redLeft = it.filter(Char::isDigit).take(2) }, stringResource(Res.string.pdf_redact_left_label), modifier = Modifier.weight(1f))
                                            CalmTextField(redRight, { redRight = it.filter(Char::isDigit).take(3) }, stringResource(Res.string.pdf_redact_right_label), modifier = Modifier.weight(1f))
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            CalmTextField(redTop, { redTop = it.filter(Char::isDigit).take(2) }, stringResource(Res.string.pdf_redact_top_label), modifier = Modifier.weight(1f))
                                            CalmTextField(redBottom, { redBottom = it.filter(Char::isDigit).take(3) }, stringResource(Res.string.pdf_redact_bottom_label), modifier = Modifier.weight(1f))
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            CalmSecondaryButton(
                                                text = stringResource(Res.string.pdf_redact_add),
                                                onClick = {
                                                    val p = selectedPageIdx
                                                    redPage = (p + 1).toString()
                                                    val l = (redLeft.toIntOrNull() ?: 10).coerceIn(0, 99) / 100f
                                                    val t = (redTop.toIntOrNull() ?: 20).coerceIn(0, 99) / 100f
                                                    val r = (redRight.toIntOrNull() ?: 60).coerceIn(1, 100) / 100f
                                                    val b = (redBottom.toIntOrNull() ?: 28).coerceIn(1, 100) / 100f
                                                    onAddRedactionRect(RedactionRect(p, l, t, r, b))
                                                },
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (state.redactions.isNotEmpty()) {
                                                CalmSecondaryButton(
                                                    text = stringResource(Res.string.pdf_redact_clear),
                                                    onClick = onClearRedactions,
                                                    modifier = Modifier.weight(1f),
                                                )
                                            }
                                        }
                                        state.redactions.forEachIndexed { idx, rect ->
                                            CalmFileRow(
                                                fileName = stringResource(
                                                    Res.string.pdf_redact_box_item,
                                                    rect.pageIndex + 1,
                                                    (rect.leftFraction * 100).toInt(),
                                                    (rect.topFraction * 100).toInt(),
                                                    (rect.rightFraction * 100).toInt(),
                                                    (rect.bottomFraction * 100).toInt(),
                                                ),
                                                metadata = "",
                                                onRemove = { onRemoveRedactionRect(idx) },
                                            )
                                        }
                                        CalmPrimaryButton(
                                            text = stringResource(Res.string.pdf_redact_cta),
                                            enabled = state.singleFile != null && state.redactions.isNotEmpty() && !isRunning,
                                            busy = isRunning,
                                            onClick = { onRunRedact(unlockPassword) { unlockPassword = "" } },
                                        )
                                    }

                                    PdfStudioTab.DOCX_TO_PDF -> {
                                        Text(
                                            text = stringResource(Res.string.pdf_docx_hint),
                                            style = DrakduTheme.typography.bodySmall,
                                            color = colors.textSecondary,
                                        )
                                        state.docxFile?.let { doc ->
                                            CalmFileRow(
                                                fileName = doc.displayName,
                                                metadata = DiskPreflight.formatBytes(doc.sizeBytes),
                                            )
                                        }
                                        CalmSecondaryButton(
                                            text = stringResource(Res.string.pdf_docx_pick),
                                            icon = CalmIcons.Plus,
                                            onClick = onPickDocx,
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                        CalmPrimaryButton(
                                            text = stringResource(Res.string.pdf_docx_cta),
                                            enabled = state.docxFile != null && !isRunning,
                                            busy = isRunning,
                                            onClick = onRunDocxToPdf,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    state.error?.let { err ->
                        Spacer(modifier = Modifier.height(12.dp))
                        CalmCallout(message = err.localizedText(), tone = CalloutTone.ERROR)
                    }

                    if (jobState is JobQueueState.Running) {
                        Spacer(modifier = Modifier.height(14.dp))
                        CalmProgressCard(progress = jobState.progress, onCancel = onCancel)
                    }

                    val result = state.activeResult
                    AnimatedVisibility(visible = result != null) {
                        if (result != null) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Spacer(modifier = Modifier.height(14.dp))
                                CalmResultCard(
                                    result = result,
                                    savedDestination = state.savedDestination,
                                    onSave = onSave,
                                    onDiscard = onDiscard,
                                    onDone = onDiscard,
                                )
                                if (state.savedDestination == null && result.outputs.size == 1 && result.outputs.first().suggestedName.endsWith(".pdf", ignoreCase = true)) {
                                    CalmSecondaryButton(
                                        text = stringResource(Res.string.pdf_action_use_output),
                                        icon = CalmIcons.ArrowRight,
                                        onClick = onContinueEditing,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Full-screen interactive PDF Page Viewer overlay
        AnimatedVisibility(
            visible = state.pdfViewerOpen,
            enter = fadeIn(tween(180)) + scaleIn(spring(dampingRatio = 0.85f, stiffness = 400f), initialScale = 0.94f),
            exit = fadeOut(tween(140)) + scaleOut(tween(140), targetScale = 0.95f),
        ) {
            val totalPages = (state.singleInspect?.pageCount ?: 1).coerceAtLeast(1)
            val viewerBitmap = remember(state.pdfViewerPageBytes) {
                state.pdfViewerPageBytes?.let { decodeImageBytes(it) }
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xF20B1316))
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                Column(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(Res.string.pdf_viewer_counter, state.pdfViewerPageIndex + 1, totalPages),
                            style = DrakduTheme.typography.cardTitle,
                            color = Color.White,
                        )
                        IosCircleIconButton(
                            icon = CalmIcons.Close,
                            contentDescription = stringResource(Res.string.cd_close),
                            onClick = onCloseViewer,
                        )
                    }

                    Box(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (viewerBitmap != null) {
                            Image(
                                bitmap = viewerBitmap,
                                contentDescription = stringResource(Res.string.pdf_page_label, state.pdfViewerPageIndex + 1),
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp)),
                            )
                        } else {
                            CircularProgressIndicator(color = Color.White)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CalmSecondaryButton(
                            text = stringResource(Res.string.pdf_viewer_prev),
                            enabled = state.pdfViewerPageIndex > 0,
                            onClick = { onStepViewerPage(-1) },
                        )
                        CalmSecondaryButton(
                            text = stringResource(Res.string.pdf_action_open_external),
                            onClick = onOpenExternal,
                        )
                        CalmSecondaryButton(
                            text = stringResource(Res.string.pdf_viewer_next),
                            enabled = state.pdfViewerPageIndex < totalPages - 1,
                            onClick = { onStepViewerPage(1) },
                        )
                    }
                }
            }
        }
    }
}

private data class PdfGridTile(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val accent: ToolAccent,
    val onClick: () -> Unit,
)

@Composable
private fun PdfGridCard(tile: PdfGridTile, modifier: Modifier = Modifier) {
    val colors = DrakduTheme.colors
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = tile.onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(22.dp),
        color = colors.surfaceCard,
        border = BorderStroke(0.5.dp, colors.hairline),
        shadowElevation = 2.dp,
        modifier = modifier
            .iosPressScale(interaction, 0.95f)
            .pointerHoverIcon(PointerIcon.Hand),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(tile.accent.container, RoundedCornerShape(13.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = tile.icon,
                    contentDescription = null,
                    tint = tile.accent.content,
                    modifier = Modifier.size(21.dp),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = tile.title,
                style = DrakduTheme.typography.cardTitle.copy(fontSize = 15.5.sp),
                color = colors.textPrimary,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = tile.subtitle,
                style = DrakduTheme.typography.caption.copy(fontSize = 12.sp),
                color = colors.textSecondary,
                maxLines = 2,
            )
        }
    }
}

@Composable
private fun QuickChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = DrakduTheme.colors
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(999.dp),
        color = if (selected) colors.primaryContainer else colors.surfaceSubtle,
        border = BorderStroke(0.5.dp, if (selected) colors.primary.copy(alpha = 0.4f) else colors.hairline),
        modifier = Modifier
            .iosPressScale(interaction, 0.94f)
            .pointerHoverIcon(PointerIcon.Hand),
    ) {
        Text(
            text = label,
            style = DrakduTheme.typography.caption.copy(
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected) colors.primary else colors.textSecondary,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            maxLines = 1,
        )
    }
}

@Composable
private fun OrganizerMiniBtn(
    icon: ImageVector,
    cd: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = DrakduTheme.colors
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(10.dp),
        color = colors.surfaceCard,
        modifier = modifier
            .heightIn(min = 48.dp)
            .then(if (enabled) Modifier.pointerHoverIcon(PointerIcon.Hand) else Modifier),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = cd,
                tint = if (enabled) colors.textPrimary else colors.textSecondary.copy(alpha = 0.35f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

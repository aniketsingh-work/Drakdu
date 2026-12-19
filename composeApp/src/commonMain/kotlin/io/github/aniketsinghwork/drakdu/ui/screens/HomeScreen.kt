package io.github.aniketsinghwork.drakdu.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aniketsinghwork.drakdu.core.DrawerCategory
import io.github.aniketsinghwork.drakdu.core.GlobalSearchEngine
import io.github.aniketsinghwork.drakdu.core.KnowledgeLibrary
import io.github.aniketsinghwork.drakdu.core.ModuleFilter
import io.github.aniketsinghwork.drakdu.core.SearchIndexItem
import io.github.aniketsinghwork.drakdu.core.SearchResultKind
import io.github.aniketsinghwork.drakdu.core.UnitCategory
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.app_name
import io.github.aniketsinghwork.drakdu.resources.cat_files
import io.github.aniketsinghwork.drakdu.resources.cat_knowledge
import io.github.aniketsinghwork.drakdu.resources.cat_local_ai
import io.github.aniketsinghwork.drakdu.resources.cat_network
import io.github.aniketsinghwork.drakdu.resources.cat_survival
import io.github.aniketsinghwork.drakdu.resources.cat_utilities
import io.github.aniketsinghwork.drakdu.resources.cd_add_modules
import io.github.aniketsinghwork.drakdu.resources.converter_cat_area
import io.github.aniketsinghwork.drakdu.resources.converter_cat_data
import io.github.aniketsinghwork.drakdu.resources.converter_cat_length
import io.github.aniketsinghwork.drakdu.resources.converter_cat_speed
import io.github.aniketsinghwork.drakdu.resources.converter_cat_temp
import io.github.aniketsinghwork.drakdu.resources.converter_cat_time
import io.github.aniketsinghwork.drakdu.resources.converter_cat_volume
import io.github.aniketsinghwork.drakdu.resources.converter_cat_weight
import io.github.aniketsinghwork.drakdu.resources.converter_title
import io.github.aniketsinghwork.drakdu.resources.file_tools_title
import io.github.aniketsinghwork.drakdu.resources.home_section_recent
import io.github.aniketsinghwork.drakdu.resources.item_calculator_short
import io.github.aniketsinghwork.drakdu.resources.item_checklist_short
import io.github.aniketsinghwork.drakdu.resources.item_settings_short
import io.github.aniketsinghwork.drakdu.resources.item_text_tools_short
import io.github.aniketsinghwork.drakdu.resources.meta_ai_pack
import io.github.aniketsinghwork.drakdu.resources.meta_files_ready
import io.github.aniketsinghwork.drakdu.resources.meta_knowledge_count
import io.github.aniketsinghwork.drakdu.resources.meta_network_local
import io.github.aniketsinghwork.drakdu.resources.meta_survival_done
import io.github.aniketsinghwork.drakdu.resources.meta_utilities_count
import io.github.aniketsinghwork.drakdu.resources.notes_title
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
import io.github.aniketsinghwork.drakdu.resources.photo_title
import io.github.aniketsinghwork.drakdu.resources.qr_title
import io.github.aniketsinghwork.drakdu.resources.search_global_placeholder
import io.github.aniketsinghwork.drakdu.resources.search_kind_guide
import io.github.aniketsinghwork.drakdu.resources.search_kind_note
import io.github.aniketsinghwork.drakdu.resources.search_kind_pdf
import io.github.aniketsinghwork.drakdu.resources.search_kind_tool
import io.github.aniketsinghwork.drakdu.resources.search_kind_unit
import io.github.aniketsinghwork.drakdu.resources.search_no_results
import io.github.aniketsinghwork.drakdu.resources.search_placeholder
import io.github.aniketsinghwork.drakdu.resources.survival_export_card
import io.github.aniketsinghwork.drakdu.ui.components.CalmFileRow
import io.github.aniketsinghwork.drakdu.ui.components.CalmIcons
import io.github.aniketsinghwork.drakdu.ui.components.CalmSectionCard
import io.github.aniketsinghwork.drakdu.ui.components.IosCircleIconButton
import io.github.aniketsinghwork.drakdu.ui.components.IosFloatingDock
import io.github.aniketsinghwork.drakdu.ui.components.IosSearchPill
import io.github.aniketsinghwork.drakdu.ui.components.iosPressScale
import io.github.aniketsinghwork.drakdu.ui.state.DrakduScreen
import io.github.aniketsinghwork.drakdu.ui.state.DrakduUiState
import io.github.aniketsinghwork.drakdu.ui.state.PdfStudioTab
import io.github.aniketsinghwork.drakdu.ui.theme.CalmMotion
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme
import io.github.aniketsinghwork.drakdu.ui.theme.ToolAccent
import org.jetbrains.compose.resources.stringResource

private data class DrawerFolderSpec(
    val category: DrawerCategory,
    val label: String,
    val meta: String,
    val accent: ToolAccent,
    val icons: List<ImageVector>,
)

/**
 * Sleek iOS App Library / App Drawer home screen.
 * Zero clutter, zero status pills, zero pulsing dots.
 * Tapping any folder opens the frosted category drawer; tapping "+" opens Add Modules.
 */
@Composable
fun HomeScreen(
    state: DrakduUiState,
    onOpenScreen: (DrakduScreen) -> Unit,
    onOpenCategory: (DrawerCategory, Float, Float) -> Unit,
    onOpenAddModules: (ModuleFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onQuickOpen: () -> Unit,
    onOpenPdfStudio: (PdfStudioTab) -> Unit = {},
    onOpenArticle: (String) -> Unit = {},
    onOpenNotes: (Boolean) -> Unit = {},
    onOpenConverter: (UnitCategory) -> Unit = {},
    onExportEmergencyCard: () -> Unit = {},
) {
    val colors = DrakduTheme.colors
    val searchFocusRequester = remember { FocusRequester() }
    LaunchedEffect(state.searchFocusSignal) {
        if (state.searchFocusSignal > 0) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }
    val allGuides = KnowledgeLibrary.allArticles(state.importedArticles)
    val guideCount = allGuides.size
    val doneCount = state.checklist.count { it.checked }
    val allFolders = listOf(
        DrawerFolderSpec(
            category = DrawerCategory.KNOWLEDGE,
            label = stringResource(Res.string.cat_knowledge),
            meta = stringResource(Res.string.meta_knowledge_count, guideCount),
            accent = colors.catKnowledge,
            icons = listOf(CalmIcons.BookOpen, CalmIcons.Globe, CalmIcons.MedicalCross, CalmIcons.Bookmark),
        ),
        DrawerFolderSpec(
            category = DrawerCategory.LOCAL_AI,
            label = stringResource(Res.string.cat_local_ai),
            meta = stringResource(Res.string.meta_ai_pack),
            accent = colors.catAi,
            icons = listOf(CalmIcons.Sparkle, CalmIcons.MicWave, CalmIcons.Translate, CalmIcons.ScanText),
        ),
        DrawerFolderSpec(
            category = DrawerCategory.FILES,
            label = stringResource(Res.string.cat_files),
            meta = stringResource(Res.string.meta_files_ready),
            accent = colors.catFiles,
            icons = listOf(CalmIcons.Merge, CalmIcons.Split, CalmIcons.Compress, CalmIcons.Lock),
        ),
        DrawerFolderSpec(
            category = DrawerCategory.NETWORK,
            label = stringResource(Res.string.cat_network),
            meta = stringResource(Res.string.meta_network_local),
            accent = colors.catNetwork,
            icons = listOf(CalmIcons.MeshNodes, CalmIcons.Broadcast, CalmIcons.SwapArrows, CalmIcons.Radio),
        ),
        DrawerFolderSpec(
            category = DrawerCategory.UTILITIES,
            label = stringResource(Res.string.cat_utilities),
            meta = stringResource(Res.string.meta_utilities_count),
            accent = colors.catUtilities,
            icons = listOf(CalmIcons.Compass, CalmIcons.Ruler, CalmIcons.Calculator, CalmIcons.Notebook),
        ),
        DrawerFolderSpec(
            category = DrawerCategory.SURVIVAL,
            label = stringResource(Res.string.cat_survival),
            meta = stringResource(Res.string.meta_survival_done, doneCount, state.checklist.size),
            accent = colors.catSurvival,
            icons = listOf(CalmIcons.Flame, CalmIcons.FirstAid, CalmIcons.Checklist, CalmIcons.Flashlight),
        ),
    )

    val query = state.drawerSearchQuery.trim()
    val filteredFolders = if (query.isEmpty()) {
        allFolders
    } else {
        allFolders.filter { it.label.contains(query, ignoreCase = true) }
    }

    val pdfTitle = stringResource(Res.string.pdf_studio_title)
    val converterTitle = stringResource(Res.string.converter_title)
    val notesTitle = stringResource(Res.string.notes_title)
    val checklistTitle = stringResource(Res.string.item_checklist_short)
    val calcTitle = stringResource(Res.string.item_calculator_short)
    val qrTitle = stringResource(Res.string.qr_title)
    val textTitle = stringResource(Res.string.item_text_tools_short)
    val hashDiffTitle = stringResource(Res.string.file_tools_title)
    val settingsTitle = stringResource(Res.string.item_settings_short)
    val cardPdfTitle = stringResource(Res.string.survival_export_card)
    val photoTitle = stringResource(Res.string.photo_title)

    val pdfActionSpecs = listOf(
        Triple(PdfStudioTab.COMPRESS, stringResource(Res.string.pdf_tab_compress), "shrink size kb pdf compress"),
        Triple(PdfStudioTab.SPLIT, stringResource(Res.string.pdf_tab_split), "extract range pages pdf split"),
        Triple(PdfStudioTab.MERGE, stringResource(Res.string.pdf_tab_merge), "combine join pdf merge"),
        Triple(PdfStudioTab.ORGANIZE, stringResource(Res.string.pdf_tab_organize), "reorder delete rotate pages pdf organize"),
        Triple(PdfStudioTab.FROM_IMAGES, stringResource(Res.string.pdf_tab_from_images), "photo jpg png scan receipt pdf images"),
        Triple(PdfStudioTab.WATERMARK, stringResource(Res.string.pdf_tab_watermark), "stamp diagonal text watermark pdf"),
        Triple(PdfStudioTab.PAGE_NUMBERS, stringResource(Res.string.pdf_tab_numbers), "page numbers footer header pdf"),
        Triple(PdfStudioTab.REDACT, stringResource(Res.string.pdf_tab_redact), "redact blackout hide flatten pdf"),
        Triple(PdfStudioTab.DOCX_TO_PDF, stringResource(Res.string.pdf_tab_docx), "word docx doc convert pdf"),
        Triple(PdfStudioTab.ROTATE, stringResource(Res.string.pdf_tab_rotate), "turn orientation 90 180 pdf rotate"),
        Triple(PdfStudioTab.SECURITY, stringResource(Res.string.pdf_tab_security), "password lock unlock aes encrypt pdf"),
        Triple(PdfStudioTab.TEXT, stringResource(Res.string.pdf_tab_text), "extract copy text pdf"),
        Triple(PdfStudioTab.IMAGES, stringResource(Res.string.pdf_tab_images), "export png pages pdf images"),
    )
    val unitSpecs = listOf(
        Triple(UnitCategory.LENGTH, stringResource(Res.string.converter_cat_length), "meter km ft in mile length"),
        Triple(UnitCategory.WEIGHT, stringResource(Res.string.converter_cat_weight), "kg gram lb oz weight mass"),
        Triple(UnitCategory.TEMPERATURE, stringResource(Res.string.converter_cat_temp), "celsius fahrenheit kelvin temperature"),
        Triple(UnitCategory.VOLUME, stringResource(Res.string.converter_cat_volume), "liter ml gallon fl oz volume"),
        Triple(UnitCategory.SPEED, stringResource(Res.string.converter_cat_speed), "kmh mph knot speed"),
        Triple(UnitCategory.DATA_SIZE, stringResource(Res.string.converter_cat_data), "byte kb mb gb tb kib mib gib data storage"),
        Triple(UnitCategory.TIME, stringResource(Res.string.converter_cat_time), "ms second minute hour day week time"),
        Triple(UnitCategory.AREA, stringResource(Res.string.converter_cat_area), "sqm sqft acre hectare area"),
    )

    val globalItems = remember(allGuides, state.notes, pdfActionSpecs, unitSpecs) {
        buildList {
            add(SearchIndexItem("tool:pdf_studio", SearchResultKind.TOOL, pdfTitle, "PDF tools", "pdf studio"))
            add(SearchIndexItem("tool:photo", SearchResultKind.TOOL, photoTitle, "Exact KB, resize, strip EXIF", "photo image compress resize exif gps passport id kb"))
            add(SearchIndexItem("tool:converter", SearchResultKind.TOOL, converterTitle, "Offline units", "convert units"))
            add(SearchIndexItem("tool:notes", SearchResultKind.TOOL, notesTitle, "Local markdown notes", "note md txt"))
            add(SearchIndexItem("tool:checklist", SearchResultKind.TOOL, checklistTitle, "Emergency readiness", "survival checklist"))
            add(SearchIndexItem("tool:card_pdf", SearchResultKind.TOOL, cardPdfTitle, "Printable survival PDF", "emergency card print pdf"))
            add(SearchIndexItem("tool:calc", SearchResultKind.TOOL, calcTitle, "Offline calculator", "math calc"))
            add(SearchIndexItem("tool:qr", SearchResultKind.TOOL, qrTitle, "Text, Wi-Fi, Contact PNG", "qr vcard wifi png"))
            add(SearchIndexItem("tool:text", SearchResultKind.TOOL, textTitle, "Case, Base64, JSON, Password", "text json base64 password"))
            add(SearchIndexItem("tool:hash", SearchResultKind.TOOL, hashDiffTitle, "SHA-256 & line diff", "hash sha256 checksum diff"))
            add(SearchIndexItem("tool:settings", SearchResultKind.TOOL, settingsTitle, "Theme, history, storage", "settings dark light theme"))
            pdfActionSpecs.forEach { (tab, label, kw) ->
                add(SearchIndexItem("pdf:${tab.name}", SearchResultKind.PDF_ACTION, label, pdfTitle, kw))
            }
            allGuides.forEach { guide ->
                add(SearchIndexItem("guide:${guide.id}", SearchResultKind.GUIDE, guide.title, guide.category, guide.summary))
            }
            state.notes.forEach { note ->
                add(SearchIndexItem("note:${note.id}", SearchResultKind.NOTE, note.title, note.body.take(80), note.body))
            }
            unitSpecs.forEach { (cat, label, kw) ->
                add(SearchIndexItem("unit:${cat.name}", SearchResultKind.UNIT, label, converterTitle, kw))
            }
        }
    }
    val globalResults = remember(query, globalItems) { GlobalSearchEngine.search(query, globalItems) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            val density = LocalDensity.current
            val rootWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
            val rootHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
            val isWide = maxWidth >= 680.dp
            val contentMaxWidth = if (isWide) 680.dp else maxWidth
            val columns = if (isWide) 3 else 2

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 104.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = contentMaxWidth)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                ) {
                    Spacer(modifier = Modifier.height(if (isWide) 28.dp else 18.dp))

                    // Minimal iOS Header: Bold title left, crisp "+" button right.
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(Res.string.app_name),
                            style = DrakduTheme.typography.displayTitle.copy(
                                fontSize = 34.sp,
                                letterSpacing = (-0.9).sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = colors.textPrimary,
                        )
                        IosCircleIconButton(
                            icon = CalmIcons.Plus,
                            contentDescription = stringResource(Res.string.cd_add_modules),
                            onClick = { onOpenAddModules(ModuleFilter.ALL) },
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    IosSearchPill(
                        value = state.drawerSearchQuery,
                        onValueChange = onSearchChange,
                        placeholder = stringResource(Res.string.search_global_placeholder),
                        focusRequester = searchFocusRequester,
                    )

                    Spacer(modifier = Modifier.height(22.dp))

                    if (query.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = colors.surfaceCard,
                            border = BorderStroke(0.5.dp, colors.hairline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (globalResults.isEmpty()) {
                                Text(
                                    text = stringResource(Res.string.search_no_results),
                                    style = DrakduTheme.typography.bodySmall,
                                    color = colors.textSecondary,
                                    modifier = Modifier.padding(18.dp),
                                )
                            } else {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    globalResults.forEachIndexed { idx, item ->
                                        val kindLabel = when (item.kind) {
                                            SearchResultKind.TOOL -> stringResource(Res.string.search_kind_tool)
                                            SearchResultKind.PDF_ACTION -> stringResource(Res.string.search_kind_pdf)
                                            SearchResultKind.GUIDE -> stringResource(Res.string.search_kind_guide)
                                            SearchResultKind.NOTE -> stringResource(Res.string.search_kind_note)
                                            SearchResultKind.UNIT -> stringResource(Res.string.search_kind_unit)
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .clickable {
                                                    onSearchChange("")
                                                    when {
                                                        item.id == "tool:pdf_studio" -> onOpenPdfStudio(PdfStudioTab.COMPRESS)
                                                        item.id == "tool:photo" -> onOpenScreen(DrakduScreen.PHOTO_COMPRESS)
                                                        item.id == "tool:converter" -> onOpenConverter(UnitCategory.LENGTH)
                                                        item.id == "tool:notes" -> onOpenNotes(false)
                                                        item.id == "tool:checklist" -> onOpenNotes(true)
                                                        item.id == "tool:card_pdf" -> onExportEmergencyCard()
                                                        item.id == "tool:calc" -> onOpenScreen(DrakduScreen.CALCULATOR)
                                                        item.id == "tool:qr" -> onOpenScreen(DrakduScreen.QR_TOOL)
                                                        item.id == "tool:text" -> onOpenScreen(DrakduScreen.TEXT_TOOLS)
                                                        item.id == "tool:hash" -> onOpenScreen(DrakduScreen.FILE_TOOLS)
                                                        item.id == "tool:settings" -> onOpenScreen(DrakduScreen.SETTINGS)
                                                        item.id.startsWith("pdf:") -> {
                                                            PdfStudioTab.entries.firstOrNull { it.name == item.id.removePrefix("pdf:") }
                                                                ?.let(onOpenPdfStudio)
                                                        }
                                                        item.id.startsWith("guide:") -> onOpenArticle(item.id.removePrefix("guide:"))
                                                        item.id.startsWith("note:") -> onOpenNotes(false)
                                                        item.id.startsWith("unit:") -> {
                                                            UnitCategory.entries.firstOrNull { it.name == item.id.removePrefix("unit:") }
                                                                ?.let(onOpenConverter)
                                                        }
                                                    }
                                                }
                                                .pointerHoverIcon(PointerIcon.Hand)
                                                .padding(horizontal = 16.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                                Text(
                                                    text = item.title,
                                                    style = DrakduTheme.typography.label,
                                                    color = colors.textPrimary,
                                                )
                                                if (item.subtitle.isNotBlank()) {
                                                    Text(
                                                        text = item.subtitle,
                                                        style = DrakduTheme.typography.caption,
                                                        color = colors.textSecondary,
                                                        maxLines = 1,
                                                    )
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = colors.surfaceSubtle,
                                            ) {
                                                Text(
                                                    text = kindLabel,
                                                    style = DrakduTheme.typography.caption.copy(fontSize = 11.sp),
                                                    color = colors.textSecondary,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                                )
                                            }
                                        }
                                        if (idx < globalResults.lastIndex) {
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
                        Spacer(modifier = Modifier.height(20.dp))
                    }

                    // Categorized App Library folder grid
                    val rows = filteredFolders.chunked(columns)
                    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                        rows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                rowItems.forEach { folder ->
                                    var originX = 0.5f
                                    var originY = 0.4f
                                    AppLibraryFolderCard(
                                        spec = folder,
                                        onPositioned = { cx, cy ->
                                            originX = (cx / rootWidthPx).coerceIn(0.08f, 0.92f)
                                            originY = (cy / rootHeightPx).coerceIn(0.12f, 0.88f)
                                        },
                                        onClick = {
                                            when (folder.category) {
                                                DrawerCategory.NETWORK -> onOpenScreen(DrakduScreen.NETWORK)
                                                else -> onOpenCategory(folder.category, originX, originY)
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                repeat(columns - rowItems.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // Show recent filenames ONLY when the user explicitly opted in inside Settings
                    if (state.historyEnabled && state.recentFiles.isNotEmpty() && query.isEmpty()) {
                        Spacer(modifier = Modifier.height(24.dp))
                        CalmSectionCard(title = stringResource(Res.string.home_section_recent)) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                state.recentFiles.take(3).forEach { entry ->
                                    CalmFileRow(
                                        fileName = entry.fileName,
                                        metadata = entry.toolId,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }

        // Translucent floating iOS 3-tab dock
        IosFloatingDock(
            activeScreen = DrakduScreen.HOME,
            onSelect = onOpenScreen,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }
}

@Composable
private fun AppLibraryFolderCard(
    spec: DrawerFolderSpec,
    onPositioned: (Float, Float) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = DrakduTheme.colors
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val duration = if (DrakduTheme.reducedMotion) 0 else CalmMotion.HOVER_MS

    val elevation by animateDpAsState(
        targetValue = if (isHovered) 10.dp else 4.dp,
        animationSpec = tween(duration),
        label = "folder-elev",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isHovered) colors.outlineHover else colors.hairline,
        animationSpec = tween(duration),
        label = "folder-border",
    )
    val cardShape = RoundedCornerShape(26.dp)

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            onClick = onClick,
            interactionSource = interactionSource,
            shape = cardShape,
            color = colors.surfaceCard,
            border = BorderStroke(0.5.dp, borderColor),
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .onGloballyPositioned { coords ->
                    val pos = coords.positionInRoot()
                    onPositioned(
                        pos.x + coords.size.width / 2f,
                        pos.y + coords.size.height / 2f,
                    )
                }
                .iosPressScale(interactionSource, 0.94f)
                .hoverable(interactionSource)
                .pointerHoverIcon(PointerIcon.Hand)
                .shadow(
                    elevation = elevation,
                    shape = cardShape,
                    ambientColor = colors.shadowAmbient,
                    spotColor = colors.shadowSpot,
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MiniAppTile(icon = spec.icons[0], accent = spec.accent, modifier = Modifier.weight(1f))
                    MiniAppTile(icon = spec.icons[1], accent = spec.accent, modifier = Modifier.weight(1f))
                }
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MiniAppTile(icon = spec.icons[2], accent = spec.accent, modifier = Modifier.weight(1f))
                    MiniAppTile(icon = spec.icons[3], accent = spec.accent, modifier = Modifier.weight(1f))
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = spec.label,
            style = DrakduTheme.typography.caption.copy(
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = colors.textPrimary,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
        Text(
            text = spec.meta,
            style = DrakduTheme.typography.caption.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Normal,
            ),
            color = colors.textSecondary,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Composable
private fun MiniAppTile(
    icon: ImageVector,
    accent: ToolAccent,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(accent.container, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent.content,
            modifier = Modifier.size(24.dp),
        )
    }
}

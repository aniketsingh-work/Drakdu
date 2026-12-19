package io.github.aniketsinghwork.drakdu.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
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
import io.github.aniketsinghwork.drakdu.core.KnowledgeLibrary
import io.github.aniketsinghwork.drakdu.core.ModuleFilter
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.app_name
import io.github.aniketsinghwork.drakdu.resources.cat_files
import io.github.aniketsinghwork.drakdu.resources.cat_knowledge
import io.github.aniketsinghwork.drakdu.resources.cat_local_ai
import io.github.aniketsinghwork.drakdu.resources.cat_network
import io.github.aniketsinghwork.drakdu.resources.cat_survival
import io.github.aniketsinghwork.drakdu.resources.cat_utilities
import io.github.aniketsinghwork.drakdu.resources.cd_add_modules
import io.github.aniketsinghwork.drakdu.resources.home_section_recent
import io.github.aniketsinghwork.drakdu.resources.meta_ai_pack
import io.github.aniketsinghwork.drakdu.resources.meta_files_ready
import io.github.aniketsinghwork.drakdu.resources.meta_knowledge_count
import io.github.aniketsinghwork.drakdu.resources.meta_network_local
import io.github.aniketsinghwork.drakdu.resources.meta_survival_done
import io.github.aniketsinghwork.drakdu.resources.meta_utilities_count
import io.github.aniketsinghwork.drakdu.resources.search_placeholder
import io.github.aniketsinghwork.drakdu.ui.components.CalmFileRow
import io.github.aniketsinghwork.drakdu.ui.components.CalmIcons
import io.github.aniketsinghwork.drakdu.ui.components.CalmSectionCard
import io.github.aniketsinghwork.drakdu.ui.components.IosCircleIconButton
import io.github.aniketsinghwork.drakdu.ui.components.IosFloatingDock
import io.github.aniketsinghwork.drakdu.ui.components.IosSearchPill
import io.github.aniketsinghwork.drakdu.ui.components.iosPressScale
import io.github.aniketsinghwork.drakdu.ui.state.DrakduScreen
import io.github.aniketsinghwork.drakdu.ui.state.DrakduUiState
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
) {
    val colors = DrakduTheme.colors
    val guideCount = KnowledgeLibrary.allArticles(state.importedArticles).size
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
                        placeholder = stringResource(Res.string.search_placeholder),
                    )

                    Spacer(modifier = Modifier.height(22.dp))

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

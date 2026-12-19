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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aniketsinghwork.drakdu.core.KnowledgeLibrary
import io.github.aniketsinghwork.drakdu.core.ModuleFilter
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.cd_back
import io.github.aniketsinghwork.drakdu.resources.cd_bookmark
import io.github.aniketsinghwork.drakdu.resources.cd_contents
import io.github.aniketsinghwork.drakdu.resources.cd_share
import io.github.aniketsinghwork.drakdu.resources.search_placeholder
import io.github.aniketsinghwork.drakdu.resources.wiki_aa
import io.github.aniketsinghwork.drakdu.resources.wiki_contents_title
import io.github.aniketsinghwork.drakdu.ui.components.CalmIcons
import io.github.aniketsinghwork.drakdu.ui.components.IosCircleIconButton
import io.github.aniketsinghwork.drakdu.ui.state.DrakduUiState
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme
import org.jetbrains.compose.resources.stringResource

/**
 * Editorial offline reference reader matching Stitch Screen 05 ("Solar still").
 * Features serif typography, a crisp vector Canvas pit solar still cross-section,
 * persisted bookmark toggle, font-size cycling ("Aa"), and table of contents.
 */
@Composable
fun WikipediaReaderScreen(
    state: DrakduUiState,
    onBack: () -> Unit,
    onOpenSearch: () -> Unit,
    onToggleBookmark: () -> Unit,
    onCycleTextScale: () -> Unit,
    onOpenAddModules: (ModuleFilter) -> Unit,
) {
    val colors = DrakduTheme.colors
    val article = KnowledgeLibrary.findById(state.activeArticleId, state.importedArticles)
    val paperBg = if (colors.isDark) colors.canvas else Color(0xFFFAFBFB)
    val diagramSurface = if (colors.isDark) colors.surfaceCard else colors.canvas
    val bodySp = when (state.wikiTextScaleStep) {
        0 -> 15.5.sp
        2 -> 19.sp
        else -> 17.sp
    }
    var showContents by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(paperBg),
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
                    .padding(horizontal = 24.dp),
            ) {
                Spacer(modifier = Modifier.height(10.dp))

                // Quiet reader nav bar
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

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = CalmIcons.Bookmark,
                            contentDescription = stringResource(Res.string.cd_bookmark),
                            tint = if (state.wikiBookmarked) colors.primary else colors.textSecondary,
                            modifier = Modifier
                                .size(22.dp)
                                .clickable(onClick = onToggleBookmark)
                                .pointerHoverIcon(PointerIcon.Hand),
                        )
                        Icon(
                            imageVector = CalmIcons.Search,
                            contentDescription = stringResource(Res.string.search_placeholder),
                            tint = colors.textSecondary,
                            modifier = Modifier
                                .size(22.dp)
                                .clickable(onClick = onOpenSearch)
                                .pointerHoverIcon(PointerIcon.Hand),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = article.kicker,
                    style = DrakduTheme.typography.caption.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 1.2.sp,
                    ),
                    color = colors.textSecondary,
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = article.title,
                    style = TextStyle(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 32.sp,
                        lineHeight = 36.sp,
                        letterSpacing = (-0.5).sp,
                        color = colors.textPrimary,
                    ),
                )

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(thickness = 0.5.dp, color = colors.hairline)

                AnimatedVisibility(visible = showContents && article.sections.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = diagramSurface,
                        border = BorderStroke(0.5.dp, colors.hairline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(Res.string.wiki_contents_title),
                                style = DrakduTheme.typography.label.copy(fontSize = 13.sp),
                                color = colors.textSecondary,
                            )
                            article.sections.forEach { sec ->
                                Text(
                                    text = sec.heading,
                                    style = DrakduTheme.typography.bodySmall,
                                    color = colors.primary,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = article.summary,
                    style = TextStyle(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Normal,
                        fontSize = bodySp,
                        lineHeight = bodySp * 1.56f,
                        color = colors.textPrimary,
                    ),
                )

                if (article.diagramId == KnowledgeLibrary.DIAGRAM_SOLAR_STILL) {
                    Spacer(modifier = Modifier.height(22.dp))
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = diagramSurface,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            SolarStillDiagram(
                                inkColor = colors.textPrimary,
                                accentColor = colors.primary,
                                soilColor = colors.outlineDashed,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(132.dp),
                            )
                            article.diagramCaption?.let { cap ->
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = cap,
                                    style = DrakduTheme.typography.caption.copy(fontSize = 12.5.sp),
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }

                article.sections.forEach { section ->
                    Spacer(modifier = Modifier.height(22.dp))
                    Text(
                        text = section.heading,
                        style = TextStyle(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 21.sp,
                            color = colors.textPrimary,
                        ),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = section.body,
                        style = TextStyle(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Normal,
                            fontSize = bodySp,
                            lineHeight = bodySp * 1.56f,
                            color = colors.textPrimary,
                        ),
                    )
                }
            }
        }

        // Translucent floating reader pill (Contents | Aa | Share)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 14.dp)
                .align(Alignment.BottomCenter),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = colors.dockSurface,
                border = BorderStroke(0.5.dp, colors.hairline),
                modifier = Modifier.shadow(
                    elevation = 10.dp,
                    shape = RoundedCornerShape(999.dp),
                    ambientColor = colors.shadowAmbient,
                    spotColor = colors.shadowSpot,
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(26.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = CalmIcons.ListContents,
                        contentDescription = stringResource(Res.string.cd_contents),
                        tint = if (showContents) colors.primary else colors.textPrimary,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable { showContents = !showContents }
                            .pointerHoverIcon(PointerIcon.Hand),
                    )
                    Text(
                        text = stringResource(Res.string.wiki_aa),
                        style = TextStyle(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp,
                            color = colors.textPrimary,
                        ),
                        modifier = Modifier
                            .clickable(onClick = onCycleTextScale)
                            .pointerHoverIcon(PointerIcon.Hand),
                    )
                    Icon(
                        imageVector = CalmIcons.Share,
                        contentDescription = stringResource(Res.string.cd_share),
                        tint = colors.textPrimary,
                        modifier = Modifier
                            .size(19.dp)
                            .clickable { onOpenAddModules(ModuleFilter.KNOWLEDGE) }
                            .pointerHoverIcon(PointerIcon.Hand),
                    )
                }
            }
        }
    }
}

/**
 * Crisp minimalist architectural cross-section of a pit solar still.
 */
@Composable
private fun SolarStillDiagram(
    inkColor: Color,
    accentColor: Color,
    soilColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        val thinStroke = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)

        // Soil hatch lines
        val hatchCoords = listOf(
            Offset(0.08f, 0.42f) to Offset(0.14f, 0.42f),
            Offset(0.12f, 0.56f) to Offset(0.17f, 0.56f),
            Offset(0.18f, 0.72f) to Offset(0.24f, 0.72f),
            Offset(0.84f, 0.42f) to Offset(0.91f, 0.42f),
            Offset(0.81f, 0.56f) to Offset(0.87f, 0.56f),
            Offset(0.76f, 0.72f) to Offset(0.82f, 0.72f),
            Offset(0.32f, 0.92f) to Offset(0.40f, 0.92f),
            Offset(0.47f, 0.92f) to Offset(0.55f, 0.92f),
            Offset(0.61f, 0.92f) to Offset(0.69f, 0.92f),
        )
        hatchCoords.forEach { (a, b) ->
            drawLine(
                color = soilColor.copy(alpha = 0.65f),
                start = Offset(w * a.x, h * a.y),
                end = Offset(w * b.x, h * b.y),
                strokeWidth = 1.1.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        // Ground & shallow pit curve
        val ground = Path().apply {
            moveTo(w * 0.04f, h * 0.28f)
            lineTo(w * 0.20f, h * 0.28f)
            cubicTo(w * 0.26f, h * 0.28f, w * 0.28f, h * 0.80f, w * 0.36f, h * 0.82f)
            lineTo(w * 0.64f, h * 0.82f)
            cubicTo(w * 0.72f, h * 0.80f, w * 0.74f, h * 0.28f, w * 0.80f, h * 0.28f)
            lineTo(w * 0.96f, h * 0.28f)
        }
        drawPath(ground, color = inkColor, style = stroke)

        // Anchor stones on rims
        drawArc(
            color = inkColor,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.16f, h * 0.23f),
            size = Size(w * 0.06f, h * 0.10f),
            style = thinStroke,
        )
        drawArc(
            color = inkColor,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.78f, h * 0.23f),
            size = Size(w * 0.06f, h * 0.10f),
            style = thinStroke,
        )

        // Clear plastic cover dipped toward center
        val cover = Path().apply {
            moveTo(w * 0.19f, h * 0.28f)
            quadraticTo(w * 0.42f, h * 0.42f, w * 0.50f, h * 0.46f)
            quadraticTo(w * 0.58f, h * 0.42f, w * 0.81f, h * 0.28f)
        }
        drawPath(cover, color = accentColor, style = stroke)

        // Central weight stone on top of plastic dip
        drawOval(
            color = inkColor,
            topLeft = Offset(w * 0.472f, h * 0.365f),
            size = Size(w * 0.056f, h * 0.085f),
            style = thinStroke,
        )

        // Central collection basin + water level
        val cup = Path().apply {
            moveTo(w * 0.425f, h * 0.59f)
            lineTo(w * 0.44f, h * 0.82f)
            moveTo(w * 0.575f, h * 0.59f)
            lineTo(w * 0.56f, h * 0.82f)
        }
        drawPath(cup, color = inkColor, style = stroke)
        drawLine(
            color = accentColor,
            start = Offset(w * 0.436f, h * 0.72f),
            end = Offset(w * 0.564f, h * 0.72f),
            strokeWidth = 1.6.dp.toPx(),
            cap = StrokeCap.Round,
        )

        // Condensation droplets beneath plastic cover + falling center drop
        val dropOffsets = listOf(0.36f to 0.41f, 0.43f to 0.45f, 0.57f to 0.45f, 0.64f to 0.41f)
        dropOffsets.forEach { (dx, dy) ->
            drawCircle(
                color = accentColor,
                radius = 1.8.dp.toPx(),
                center = Offset(w * dx, h * dy),
            )
        }
        // Center droplet
        val mainDrop = Path().apply {
            moveTo(w * 0.50f, h * 0.49f)
            quadraticTo(w * 0.514f, h * 0.54f, w * 0.50f, h * 0.55f)
            quadraticTo(w * 0.486f, h * 0.54f, w * 0.50f, h * 0.49f)
            close()
        }
        drawPath(mainDrop, color = accentColor)

        // Subtle rising vapor arrows
        listOf(0.31f, 0.69f).forEach { vx ->
            val arrow = Path().apply {
                moveTo(w * vx, h * 0.68f)
                quadraticTo(w * (vx + 0.01f), h * 0.60f, w * vx, h * 0.54f)
            }
            drawPath(arrow, color = soilColor, style = thinStroke)
            drawLine(
                color = soilColor,
                start = Offset(w * (vx - 0.011f), h * 0.565f),
                end = Offset(w * vx, h * 0.538f),
                strokeWidth = 1.1.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawLine(
                color = soilColor,
                start = Offset(w * (vx + 0.011f), h * 0.565f),
                end = Offset(w * vx, h * 0.538f),
                strokeWidth = 1.1.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

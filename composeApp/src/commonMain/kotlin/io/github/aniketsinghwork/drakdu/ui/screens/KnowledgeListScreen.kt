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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aniketsinghwork.drakdu.core.KnowledgeArticle
import io.github.aniketsinghwork.drakdu.core.KnowledgeLibrary
import io.github.aniketsinghwork.drakdu.core.ModuleFilter
import io.github.aniketsinghwork.drakdu.resources.Res
import io.github.aniketsinghwork.drakdu.resources.cat_knowledge
import io.github.aniketsinghwork.drakdu.resources.cd_add_modules
import io.github.aniketsinghwork.drakdu.resources.cd_back
import io.github.aniketsinghwork.drakdu.resources.knowledge_empty
import io.github.aniketsinghwork.drakdu.resources.knowledge_empty_hint
import io.github.aniketsinghwork.drakdu.resources.knowledge_item_count
import io.github.aniketsinghwork.drakdu.resources.knowledge_search_placeholder
import io.github.aniketsinghwork.drakdu.resources.knowledge_section_guides
import io.github.aniketsinghwork.drakdu.resources.knowledge_section_saved
import io.github.aniketsinghwork.drakdu.ui.components.CalmIcons
import io.github.aniketsinghwork.drakdu.ui.components.IosCircleIconButton
import io.github.aniketsinghwork.drakdu.ui.components.IosSearchPill
import io.github.aniketsinghwork.drakdu.ui.state.DrakduUiState
import io.github.aniketsinghwork.drakdu.ui.theme.DrakduTheme
import org.jetbrains.compose.resources.stringResource

/**
 * Searchable Offline Knowledge Library index.
 * Combines built-in survival & first-aid guides with articles imported via `.pack` v1 files.
 */
@Composable
fun KnowledgeListScreen(
    state: DrakduUiState,
    onBack: () -> Unit,
    onSearchChange: (String) -> Unit,
    onOpenArticle: (String) -> Unit,
    onOpenAddModules: (ModuleFilter) -> Unit,
) {
    val colors = DrakduTheme.colors
    val results = KnowledgeLibrary.search(state.knowledgeSearchQuery, state.importedArticles)
    val saved = results.filter { it.id in state.bookmarkedArticleIds }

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
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 640.dp)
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
                        contentDescription = stringResource(Res.string.cd_add_modules),
                        onClick = { onOpenAddModules(ModuleFilter.KNOWLEDGE) },
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = stringResource(Res.string.cat_knowledge),
                    style = DrakduTheme.typography.displayTitle.copy(
                        fontSize = 32.sp,
                        letterSpacing = (-0.8).sp,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = colors.textPrimary,
                )

                Spacer(modifier = Modifier.height(12.dp))

                IosSearchPill(
                    value = state.knowledgeSearchQuery,
                    onValueChange = onSearchChange,
                    placeholder = stringResource(Res.string.knowledge_search_placeholder),
                )

                Spacer(modifier = Modifier.height(20.dp))

                if (results.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(Res.string.knowledge_empty),
                            style = DrakduTheme.typography.cardTitle,
                            color = colors.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = stringResource(Res.string.knowledge_empty_hint),
                            style = DrakduTheme.typography.bodySmall,
                            color = colors.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                } else {
                    if (saved.isNotEmpty() && state.knowledgeSearchQuery.isBlank()) {
                        KnowledgeSectionLabel(stringResource(Res.string.knowledge_section_saved))
                        Spacer(modifier = Modifier.height(8.dp))
                        ArticleGroupCard(
                            articles = saved,
                            bookmarkedIds = state.bookmarkedArticleIds,
                            onOpenArticle = onOpenArticle,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        KnowledgeSectionLabel(stringResource(Res.string.knowledge_section_guides))
                        Text(
                            text = stringResource(Res.string.knowledge_item_count, results.size),
                            style = DrakduTheme.typography.caption.copy(fontSize = 12.sp),
                            color = colors.textSecondary,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    ArticleGroupCard(
                        articles = results,
                        bookmarkedIds = state.bookmarkedArticleIds,
                        onOpenArticle = onOpenArticle,
                    )
                }
            }
        }
    }
}

@Composable
private fun KnowledgeSectionLabel(text: String) {
    Text(
        text = text,
        style = DrakduTheme.typography.caption.copy(
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            letterSpacing = 0.8.sp,
        ),
        color = DrakduTheme.colors.textSecondary,
        modifier = Modifier.padding(start = 6.dp),
    )
}

@Composable
private fun ArticleGroupCard(
    articles: List<KnowledgeArticle>,
    bookmarkedIds: Set<String>,
    onOpenArticle: (String) -> Unit,
) {
    val colors = DrakduTheme.colors
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceCard,
        border = BorderStroke(0.5.dp, colors.hairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            articles.forEachIndexed { idx, article ->
                val icon = when (article.category) {
                    "medical" -> CalmIcons.FirstAid
                    "water" -> CalmIcons.BookOpen
                    "shelter" -> CalmIcons.Flame
                    "signals" -> CalmIcons.Radio
                    else -> CalmIcons.Bookmark
                }
                val accent = when (article.category) {
                    "medical" -> colors.catSurvival
                    "water" -> colors.catKnowledge
                    "shelter" -> colors.catUtilities
                    "signals" -> colors.catNetwork
                    else -> colors.catKnowledge
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenArticle(article.id) }
                        .pointerHoverIcon(PointerIcon.Hand)
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(accent.container, RoundedCornerShape(11.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent.content,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = article.title,
                            style = DrakduTheme.typography.body.copy(
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Medium,
                            ),
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = article.kicker,
                            style = DrakduTheme.typography.caption.copy(fontSize = 11.5.sp),
                            color = colors.textSecondary,
                            maxLines = 1,
                        )
                    }
                    if (article.id in bookmarkedIds) {
                        Icon(
                            imageVector = CalmIcons.Bookmark,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Icon(
                        imageVector = CalmIcons.ChevronForward,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                }
                if (idx < articles.lastIndex) {
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 66.dp),
                        thickness = 0.5.dp,
                        color = colors.hairline,
                    )
                }
            }
        }
    }
}

package io.github.aniketsinghwork.drakdu.core

enum class SearchResultKind {
    TOOL,
    PDF_ACTION,
    GUIDE,
    NOTE,
    UNIT,
}

data class SearchIndexItem(
    val id: String,
    val kind: SearchResultKind,
    val title: String,
    val subtitle: String,
    val keywords: String = "",
)

/**
 * Fast, offline global launcher search ranking prefix/title hits above body/keyword hits.
 */
object GlobalSearchEngine {
    fun search(query: String, items: List<SearchIndexItem>, limit: Int = 12): List<SearchIndexItem> {
        val tokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (tokens.isEmpty()) return emptyList()

        return items.mapNotNull { item ->
            val titleLower = item.title.lowercase()
            val subLower = item.subtitle.lowercase()
            val keyLower = item.keywords.lowercase()
            val haystack = "$titleLower $subLower $keyLower"
            if (!tokens.all { haystack.contains(it) }) return@mapNotNull null

            var score = 0
            for (tok in tokens) {
                score += when {
                    titleLower == tok -> 100
                    titleLower.startsWith(tok) -> 60
                    titleLower.contains(tok) -> 35
                    keyLower.contains(tok) -> 18
                    subLower.contains(tok) -> 10
                    else -> 1
                }
            }
            item to score
        }
            .sortedWith(compareByDescending<Pair<SearchIndexItem, Int>> { it.second }.thenBy { it.first.title })
            .take(limit)
            .map { it.first }
    }
}

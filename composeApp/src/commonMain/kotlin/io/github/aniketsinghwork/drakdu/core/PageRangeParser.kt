package io.github.aniketsinghwork.drakdu.core

/**
 * Parses 1-based PDF page range expressions like "1-3, 5, 8-10" into explicit groups.
 */
object PageRangeParser {
    fun parseGroups(spec: String, pageCount: Int): Result<List<List<Int>>> {
        if (pageCount <= 0) {
            return Result.failure(DrakduException.InvalidPageRange("Document has no pages"))
        }
        val trimmed = spec.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(DrakduException.InvalidPageRange("Enter at least one page or range"))
        }

        val tokens = trimmed.split(',').map { it.trim() }
        if (tokens.any { it.isEmpty() }) {
            return Result.failure(DrakduException.InvalidPageRange("Remove extra commas"))
        }

        val groups = mutableListOf<List<Int>>()
        for (token in tokens) {
            if (token.contains('-')) {
                val parts = token.split('-')
                if (parts.size != 2) {
                    return Result.failure(DrakduException.InvalidPageRange("Invalid range: $token"))
                }
                val start = parts[0].trim().toIntOrNull()
                val end = parts[1].trim().toIntOrNull()
                if (start == null || end == null) {
                    return Result.failure(DrakduException.InvalidPageRange("Invalid range: $token"))
                }
                if (start < 1 || end < 1 || start > pageCount || end > pageCount || start > end) {
                    return Result.failure(
                        DrakduException.InvalidPageRange("Range $token is outside 1–$pageCount"),
                    )
                }
                groups.add((start..end).toList())
            } else {
                val single = token.toIntOrNull()
                    ?: return Result.failure(DrakduException.InvalidPageRange("Invalid page: $token"))
                if (single !in 1..pageCount) {
                    return Result.failure(
                        DrakduException.InvalidPageRange("Page $single is outside 1–$pageCount"),
                    )
                }
                groups.add(listOf(single))
            }
        }
        return Result.success(groups)
    }

    /**
     * Combines all requested pages into a single ordered list (duplicates removed, order preserved).
     */
    fun parseMergedSelection(spec: String, pageCount: Int): Result<List<Int>> {
        return parseGroups(spec, pageCount).map { groups ->
            groups.flatten().distinct()
        }
    }

    fun everyPageGroups(pageCount: Int): List<List<Int>> {
        if (pageCount <= 0) return emptyList()
        return (1..pageCount).map { listOf(it) }
    }
}

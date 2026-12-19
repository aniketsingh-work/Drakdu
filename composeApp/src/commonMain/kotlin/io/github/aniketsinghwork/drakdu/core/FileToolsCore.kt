package io.github.aniketsinghwork.drakdu.core

enum class DiffKind {
    SAME,
    ADDED,
    REMOVED,
}

data class DiffLine(
    val kind: DiffKind,
    val text: String,
)

/**
 * Simple offline line-by-line diff utility using LCS so users can compare configs,
 * notes, or copied text locally without pasting private data into web diff sites.
 */
object TextDiff {
    fun compare(original: String, modified: String): List<DiffLine> {
        val a = if (original.isEmpty()) emptyList() else original.lines()
        val b = if (modified.isEmpty()) emptyList() else modified.lines()
        val n = a.size
        val m = b.size
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in n - 1 downTo 0) {
            for (j in m - 1 downTo 0) {
                dp[i][j] = if (a[i] == b[j]) dp[i + 1][j + 1] + 1 else maxOf(dp[i + 1][j], dp[i][j + 1])
            }
        }
        val out = mutableListOf<DiffLine>()
        var i = 0
        var j = 0
        while (i < n && j < m) {
            when {
                a[i] == b[j] -> { out.add(DiffLine(DiffKind.SAME, a[i])); i++; j++ }
                dp[i + 1][j] >= dp[i][j + 1] -> { out.add(DiffLine(DiffKind.REMOVED, a[i])); i++ }
                else -> { out.add(DiffLine(DiffKind.ADDED, b[j])); j++ }
            }
        }
        while (i < n) out.add(DiffLine(DiffKind.REMOVED, a[i++]))
        while (j < m) out.add(DiffLine(DiffKind.ADDED, b[j++]))
        return out
    }
}

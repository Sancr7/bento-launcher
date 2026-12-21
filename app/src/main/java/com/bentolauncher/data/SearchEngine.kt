package com.bentolauncher.data

import com.bentolauncher.model.AppEntry

object SearchEngine {

    /**
     * Filters and ranks installed apps using multi-tier relevance scoring:
     * exact match > prefix > word-boundary prefix > substring > fuzzy subsequence > package match.
     */
    fun search(apps: List<AppEntry>, rawQuery: String): List<AppEntry> {
        val query = rawQuery.trim().lowercase()
        if (query.isEmpty()) return apps

        return apps.mapNotNull { app ->
            val score = scoreApp(app, query)
            if (score > 0) score to app else null
        }.sortedWith(
            compareByDescending<Pair<Int, AppEntry>> { it.first }
                .thenByDescending { it.second.usageMillisToday }
                .thenBy { it.second.label.lowercase() }
        ).map { it.second }
    }

    internal fun scoreApp(app: AppEntry, normalizedQuery: String): Int {
        val label = app.label.lowercase()
        val pkg = app.packageName.lowercase()

        if (label == normalizedQuery) return 1000
        if (label.startsWith(normalizedQuery)) return 800 - (label.length - normalizedQuery.length).coerceAtMost(100)

        val words = label.split(' ', '-', '_', '.')
        if (words.any { it.startsWith(normalizedQuery) }) return 600

        val containsIndex = label.indexOf(normalizedQuery)
        if (containsIndex >= 0) return 400 - containsIndex.coerceAtMost(80)

        if (isSubsequence(normalizedQuery, label)) return 200

        if (pkg.contains(normalizedQuery)) return 100

        return 0
    }

    internal fun isSubsequence(query: String, target: String): Boolean {
        var qi = 0
        var ti = 0
        while (qi < query.length && ti < target.length) {
            if (query[qi] == target[ti]) {
                qi++
            }
            ti++
        }
        return qi == query.length
    }
}

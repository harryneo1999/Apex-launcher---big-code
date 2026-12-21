package com.apex.primehome.dock

import java.util.Locale
import kotlin.math.ln

/**
 * In-memory search indexer & ranker for apps, contacts, shortcuts, fuzzy matches,
 * and offline micro-results.
 */
class SearchIndexer(
    private val includeMicroResults: Boolean = true,
    private val enableFuzzyFallback: Boolean = true
) {
    private val entries = LinkedHashMap<String, SearchIndexEntry>()

    fun replaceAll(newEntries: Collection<SearchIndexEntry>) {
        entries.clear()
        for (e in newEntries) entries[e.id] = e
    }

    fun upsert(entry: SearchIndexEntry) {
        entries[entry.id] = entry
    }

    fun remove(id: String) {
        entries.remove(id)
    }

    fun size(): Int = entries.size

    fun search(query: String, nowMs: Long = System.currentTimeMillis(), limit: Int = 25): List<SearchResult> {
        val q = query.trim().lowercase(Locale.US)
        val results = ArrayList<SearchResult>()

        if (q.isEmpty()) {
            val ranked = entries.values
                .sortedWith(
                    compareByDescending<SearchIndexEntry> { it.pinned }
                        .thenByDescending { it.launchCount }
                        .thenByDescending { it.lastLaunchedMs }
                        .thenBy { it.title.lowercase(Locale.US) }
                )
                .take(limit)
            for (e in ranked) {
                results.add(SearchResult(entry = e, score = scoreEntry(e, "", nowMs)))
            }
            return results
        }

        if (includeMicroResults) {
            MicroResultEvaluator.evaluate(query)?.let { micro ->
                results.add(SearchResult(entry = micro, score = 10_000.0, inlineAnswer = micro.title))
            }
        }

        for (entry in entries.values) {
            val matchScore = matchScore(entry, q)
            if (matchScore > 0.0) {
                val total = matchScore + recencyAndFrequencyBonus(entry, nowMs) + if (entry.pinned) 25.0 else 0.0
                results.add(SearchResult(entry = entry, score = total))
            }
        }

        return results
            .sortedByDescending { it.score }
            .take(limit)
    }

    private fun scoreEntry(entry: SearchIndexEntry, q: String, nowMs: Long): Double =
        matchScore(entry, q) + recencyAndFrequencyBonus(entry, nowMs) + if (entry.pinned) 25.0 else 0.0

    private fun matchScore(entry: SearchIndexEntry, q: String): Double {
        if (q.isEmpty()) return 1.0
        val title = entry.title.lowercase(Locale.US)
        if (title == q) return 120.0
        if (title.startsWith(q)) return 90.0
        if (title.split(' ').any { it.startsWith(q) }) return 75.0
        if (title.contains(q)) return 55.0
        if (entry.keywords.any { it.lowercase(Locale.US).startsWith(q) }) return 45.0
        if (entry.keywords.any { it.lowercase(Locale.US).contains(q) }) return 30.0
        if (entry.subtitle.lowercase(Locale.US).contains(q)) return 20.0
        if (enableFuzzyFallback && q.length >= 2) {
            val fuzzy = FuzzyMatcher.subsequenceScore(title, q)
            if (fuzzy > 0.0) return fuzzy
        }
        return 0.0
    }

    private fun recencyAndFrequencyBonus(entry: SearchIndexEntry, nowMs: Long): Double {
        val freq = ln((entry.launchCount + 1).toDouble()) * 4.0
        val ageHours = ((nowMs - entry.lastLaunchedMs).coerceAtLeast(0L)) / 3_600_000.0
        val recency = if (entry.lastLaunchedMs > 0L) (24.0 / (ageHours + 1.0)).coerceAtMost(24.0) else 0.0
        return freq + recency
    }
}

package com.apex.primehome.dock

import java.util.Locale

/**
 * Lightweight subsequence & typo-tolerant matcher for launcher search.
 */
object FuzzyMatcher {

    fun subsequenceScore(candidate: String, query: String): Double {
        val c = candidate.lowercase(Locale.US)
        val q = query.lowercase(Locale.US)
        if (q.isEmpty()) return 0.0
        if (c == q) return 120.0
        if (c.startsWith(q)) return 90.0
        if (c.contains(q)) return 55.0

        var cIdx = 0
        var qIdx = 0
        var consecutive = 0
        var maxConsecutive = 0
        while (cIdx < c.length && qIdx < q.length) {
            if (c[cIdx] == q[qIdx]) {
                qIdx++
                consecutive++
                if (consecutive > maxConsecutive) maxConsecutive = consecutive
            } else {
                consecutive = 0
            }
            cIdx++
        }
        if (qIdx < q.length) return 0.0
        val coverage = q.length.toDouble() / c.length.coerceAtLeast(1).toDouble()
        return 18.0 + maxConsecutive * 4.0 + coverage * 15.0
    }
}

package com.apex.primehome.dock

import android.content.Context
import android.content.SharedPreferences

/**
 * Bounded MRU query history store for the dock search bar.
 */
class SearchHistoryStore(
    context: Context,
    prefsName: String = "apex_search_history",
    private val maxEntries: Int = 20
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    fun recentQueries(): List<String> {
        val raw = prefs.getString(KEY_HISTORY, "") ?: return emptyList()
        if (raw.isBlank()) return emptyList()
        return raw.split('').filter { it.isNotBlank() }
    }

    fun recordQuery(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        val next = ArrayList<String>(maxEntries)
        next.add(trimmed)
        for (existing in recentQueries()) {
            if (!existing.equals(trimmed, ignoreCase = true) && next.size < maxEntries) {
                next.add(existing)
            }
        }
        prefs.edit().putString(KEY_HISTORY, next.joinToString("")).apply()
    }

    fun clear() {
        prefs.edit().remove(KEY_HISTORY).apply()
    }

    private companion object {
        const val KEY_HISTORY = "queries"
    }
}

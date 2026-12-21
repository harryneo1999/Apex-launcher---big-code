package com.apex.primehome.drawer

import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * In-memory app drawer engine handling sorting, tabs, hidden-app filtering,
 * and prefix/contains/subsequence search.
 */
class DrawerEngine(
    initialPolicy: DrawerPolicyConfig = DrawerPolicyConfig()
) {
    private val _policy = MutableStateFlow(initialPolicy)
    val policy: StateFlow<DrawerPolicyConfig> = _policy.asStateFlow()

    private val _entries = MutableStateFlow<List<DrawerAppEntry>>(emptyList())
    val entries: StateFlow<List<DrawerAppEntry>> = _entries.asStateFlow()

    private val _tabs = MutableStateFlow(defaultTabs())
    val tabs: StateFlow<List<DrawerTabSpec>> = _tabs.asStateFlow()

    fun setPolicy(config: DrawerPolicyConfig) {
        _policy.value = config
    }

    fun setEntries(newEntries: List<DrawerAppEntry>) {
        _entries.value = newEntries
    }

    fun setTabs(newTabs: List<DrawerTabSpec>) {
        _tabs.value = newTabs.sortedBy { it.orderIndex }
    }

    fun query(
        tabId: String = "all",
        searchQuery: String = "",
        includeHidden: Boolean = false,
        nowMs: Long = System.currentTimeMillis()
    ): List<DrawerAppEntry> {
        val tab = _tabs.value.find { it.id == tabId }
        val q = searchQuery.trim().lowercase(Locale.US)

        val filtered = _entries.value.filter { app ->
            if (!includeHidden && app.hidden) return@filter false
            if (tab != null) {
                if (tab.workOnly && !app.isWorkProfile) return@filter false
                if (tab.categoryFilter != null && app.category != tab.categoryFilter) return@filter false
                if (tab.customTabId != null && app.customTabId != tab.customTabId) return@filter false
                if (tab.recentOnly && (nowMs - app.lastLaunchedMs) > 7L * 24 * 3600 * 1000) return@filter false
            }
            if (q.isNotEmpty()) {
                val labelMatch = app.label.lowercase(Locale.US).contains(q)
                val pkgMatch = app.packageName.lowercase(Locale.US).contains(q)
                val subseqMatch = isSubsequence(app.label.lowercase(Locale.US), q)
                if (!labelMatch && !pkgMatch && !subseqMatch) return@filter false
            }
            true
        }

        return sortEntries(filtered, _policy.value.sortMode, q)
    }

    private fun sortEntries(
        list: List<DrawerAppEntry>,
        sortMode: DrawerSortMode,
        query: String
    ): List<DrawerAppEntry> {
        val comparator = when (sortMode) {
            DrawerSortMode.ALPHABETICAL ->
                compareBy<DrawerAppEntry> { it.label.lowercase(Locale.US) }.thenBy { it.componentKey }
            DrawerSortMode.MOST_USED ->
                compareByDescending<DrawerAppEntry> { it.launchCount }.thenBy { it.label.lowercase(Locale.US) }
            DrawerSortMode.RECENTLY_INSTALLED ->
                compareByDescending<DrawerAppEntry> { it.installedAtMs }.thenBy { it.label.lowercase(Locale.US) }
            DrawerSortMode.RECENTLY_LAUNCHED ->
                compareByDescending<DrawerAppEntry> { it.lastLaunchedMs }.thenBy { it.label.lowercase(Locale.US) }
        }
        if (query.isEmpty()) return list.sortedWith(comparator)
        return list.sortedWith(
            compareByDescending<DrawerAppEntry> { it.label.lowercase(Locale.US).startsWith(query) }
                .then(comparator)
        )
    }

    private fun isSubsequence(candidate: String, query: String): Boolean {
        var i = 0
        var j = 0
        while (i < candidate.length && j < query.length) {
            if (candidate[i] == query[j]) j++
            i++
        }
        return j == query.length
    }

    private fun defaultTabs(): List<DrawerTabSpec> = listOf(
        DrawerTabSpec(id = "all", title = "All", orderIndex = 0),
        DrawerTabSpec(id = "work", title = "Work", workOnly = true, orderIndex = 1),
        DrawerTabSpec(id = "recent", title = "Recent", recentOnly = true, orderIndex = 2)
    )
}

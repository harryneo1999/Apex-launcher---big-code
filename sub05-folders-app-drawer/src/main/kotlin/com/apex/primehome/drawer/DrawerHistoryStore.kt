package com.apex.primehome.drawer

import android.content.Context
import android.content.SharedPreferences

/**
 * Tracks hidden app component keys, custom tabs, and launch telemetry for drawer ranking.
 */
class DrawerHistoryStore(
    context: Context,
    prefsName: String = "apex_drawer_history"
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    fun getHiddenComponents(): Set<String> {
        val raw = prefs.getString(KEY_HIDDEN, "").orEmpty()
        if (raw.isBlank()) return emptySet()
        return raw.split('').filter { it.isNotBlank() }.toSet()
    }

    fun setHidden(componentKey: String, hidden: Boolean) {
        val next = getHiddenComponents().toMutableSet()
        if (hidden) next.add(componentKey) else next.remove(componentKey)
        prefs.edit().putString(KEY_HIDDEN, next.joinToString("")).apply()
    }

    fun pruneHiddenComponents(installedComponentKeys: Set<String>): Int {
        val current = getHiddenComponents()
        val kept = current.filter { it in installedComponentKeys }.toSet()
        val removed = current.size - kept.size
        if (removed > 0) {
            prefs.edit().putString(KEY_HIDDEN, kept.joinToString("")).apply()
        }
        return removed
    }

    fun saveCustomTabs(tabs: List<DrawerTabSpec>) {
        val encoded = tabs.joinToString("\n") { t ->
            listOf(
                escape(t.id),
                escape(t.title),
                t.categoryFilter?.name.orEmpty(),
                t.workOnly.toString(),
                t.recentOnly.toString(),
                escape(t.customTabId.orEmpty()),
                t.orderIndex.toString()
            ).joinToString("|")
        }
        prefs.edit().putString(KEY_CUSTOM_TABS, encoded).apply()
    }

    fun loadCustomTabs(): List<DrawerTabSpec> {
        val raw = prefs.getString(KEY_CUSTOM_TABS, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split('\n').mapNotNull { line ->
            val p = line.split('|')
            if (p.size < 7) return@mapNotNull null
            val cat = p[2].takeIf { it.isNotBlank() }?.let {
                runCatching { AppCategory.valueOf(it) }.getOrNull()
            }
            DrawerTabSpec(
                id = unescape(p[0]),
                title = unescape(p[1]),
                categoryFilter = cat,
                workOnly = p[3].toBooleanStrictOrNull() ?: false,
                recentOnly = p[4].toBooleanStrictOrNull() ?: false,
                customTabId = unescape(p[5]).takeIf { it.isNotBlank() },
                orderIndex = p[6].toIntOrNull() ?: 0
            )
        }
    }

    fun recordLaunch(componentKey: String, nowMs: Long = System.currentTimeMillis()) {
        val countKey = "cnt_$componentKey"
        val timeKey = "ts_$componentKey"
        val nextCount = prefs.getInt(countKey, 0) + 1
        prefs.edit()
            .putInt(countKey, nextCount)
            .putLong(timeKey, nowMs)
            .apply()
    }

    fun launchCount(componentKey: String): Int = prefs.getInt("cnt_$componentKey", 0)
    fun lastLaunchedMs(componentKey: String): Long = prefs.getLong("ts_$componentKey", 0L)

    fun exportBackupMap(): Map<String, String> = mapOf(
        KEY_HIDDEN to prefs.getString(KEY_HIDDEN, "").orEmpty(),
        KEY_CUSTOM_TABS to prefs.getString(KEY_CUSTOM_TABS, "").orEmpty()
    )

    fun importBackupMap(map: Map<String, String>) {
        prefs.edit()
            .putString(KEY_HIDDEN, map[KEY_HIDDEN].orEmpty())
            .putString(KEY_CUSTOM_TABS, map[KEY_CUSTOM_TABS].orEmpty())
            .apply()
    }

    private fun escape(s: String): String =
        s.replace("\\", "\\\\").replace("|", "%7C").replace("\n", "%0A")

    private fun unescape(s: String): String =
        s.replace("%0A", "\n").replace("%7C", "|").replace("\\\\", "\\")

    private companion object {
        const val KEY_HIDDEN = "hidden_apps"
        const val KEY_CUSTOM_TABS = "custom_tabs_v1"
    }
}

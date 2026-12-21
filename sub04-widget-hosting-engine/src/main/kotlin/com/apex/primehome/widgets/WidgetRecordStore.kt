package com.apex.primehome.widgets

import android.content.Context
import android.content.SharedPreferences

/**
 * Persists hosted widget records and the allocated-ID ledger across process restarts.
 */
class WidgetRecordStore(
    context: Context,
    prefsName: String = "apex_widget_records"
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    fun saveRecords(records: List<HostedWidgetRecord>) {
        val serialized = records.joinToString("\n") { r ->
            listOf(
                escape(r.instanceId),
                r.appWidgetId.toString(),
                escape(r.providerComponent),
                escape(r.pageId),
                r.cellX.toString(),
                r.cellY.toString(),
                r.spanX.toString(),
                r.spanY.toString(),
                r.paddingDp.toString(),
                r.resizeMode.name,
                r.locked.toString(),
                r.pendingReconfigure.toString()
            ).joinToString("|")
        }
        prefs.edit().putString(KEY_RECORDS, serialized).apply()
    }

    fun loadRecords(): List<HostedWidgetRecord> {
        val raw = prefs.getString(KEY_RECORDS, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split('\n').mapNotNull { line ->
            val parts = line.split('|')
            if (parts.size < 12) return@mapNotNull null
            val resize = runCatching { WidgetResizeMode.valueOf(parts[9]) }
                .getOrDefault(WidgetResizeMode.BOTH)
            HostedWidgetRecord(
                instanceId = unescape(parts[0]),
                appWidgetId = parts[1].toIntOrNull() ?: return@mapNotNull null,
                providerComponent = unescape(parts[2]),
                pageId = unescape(parts[3]),
                cellX = parts[4].toIntOrNull() ?: 0,
                cellY = parts[5].toIntOrNull() ?: 0,
                spanX = (parts[6].toIntOrNull() ?: 1).coerceAtLeast(1),
                spanY = (parts[7].toIntOrNull() ?: 1).coerceAtLeast(1),
                paddingDp = (parts[8].toFloatOrNull() ?: 0f).coerceIn(0f, 32f),
                resizeMode = resize,
                locked = parts[10].toBooleanStrictOrNull() ?: false,
                pendingReconfigure = parts[11].toBooleanStrictOrNull() ?: false
            )
        }
    }

    fun saveAllocatedLedger(ids: Set<Int>) {
        prefs.edit().putString(KEY_LEDGER, ids.sorted().joinToString(",")).apply()
    }

    fun loadAllocatedLedger(): Set<Int> {
        val raw = prefs.getString(KEY_LEDGER, "").orEmpty()
        if (raw.isBlank()) return emptySet()
        return raw.split(',').mapNotNull { it.trim().toIntOrNull() }.toSet()
    }

    private fun escape(s: String): String =
        s.replace("\\", "\\\\").replace("|", "%7C").replace("\n", "%0A")

    private fun unescape(s: String): String =
        s.replace("%0A", "\n").replace("%7C", "|").replace("\\\\", "\\")

    private companion object {
        const val KEY_RECORDS = "records_v1"
        const val KEY_LEDGER = "ledger_v1"
    }
}

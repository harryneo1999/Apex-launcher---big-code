package com.apex.primehome.widgets

import android.appwidget.AppWidgetHost

/**
 * Safe AppWidget ID allocator and orphan-ID pruner.
 */
class WidgetIdAllocator(
    private val host: AppWidgetHost? = null
) {
    private var fallbackNextId = 10_000

    fun allocateId(existingIds: Set<Int>): Int {
        val allocated = runCatching { host?.allocateAppWidgetId() }.getOrNull()
        if (allocated != null && allocated > 0 && allocated !in existingIds) {
            return allocated
        }
        var candidate = fallbackNextId
        while (candidate <= 0 || candidate in existingIds) {
            candidate++
        }
        fallbackNextId = candidate + 1
        return candidate
    }

    fun findOrphans(allocatedIds: Collection<Int>, activeRecords: Collection<HostedWidgetRecord>): List<Int> {
        val activeIds = activeRecords.map { it.appWidgetId }.toHashSet()
        return allocatedIds.filter { it !in activeIds }.distinct()
    }

    fun deleteIds(ids: Collection<Int>): Int {
        var deleted = 0
        for (id in ids) {
            runCatching { host?.deleteAppWidgetId(id) }
            deleted++
        }
        return deleted
    }
}

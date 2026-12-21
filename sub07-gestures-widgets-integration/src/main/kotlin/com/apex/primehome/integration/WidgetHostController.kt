package com.apex.primehome.integration

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.ceil

fun interface HostEventListener {
    fun onEvent(event: String, widgetId: Int)
}

class WidgetHostController(
    private val context: Context,
    private val hostId: Int = DEFAULT_HOST_ID,
    prefsName: String = "apex_widget_placements",
    private val eventListener: HostEventListener? = null
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    private val appWidgetHost: AppWidgetHost? = runCatching {
        object : AppWidgetHost(context, hostId) {
            override fun onCreateView(
                ctx: Context,
                appWidgetId: Int,
                appWidget: AppWidgetProviderInfo?
            ): AppWidgetHostView = super.onCreateView(ctx, appWidgetId, appWidget)

            override fun onProviderChanged(appWidgetId: Int, appWidget: AppWidgetProviderInfo?) {
                super.onProviderChanged(appWidgetId, appWidget)
                eventListener?.onEvent("provider_changed", appWidgetId)
            }

            override fun onAppWidgetRemoved(appWidgetId: Int) {
                super.onAppWidgetRemoved(appWidgetId)
                removePlacement(appWidgetId)
                eventListener?.onEvent("widget_removed", appWidgetId)
            }
        }
    }.getOrNull()

    private val appWidgetManager: AppWidgetManager? =
        runCatching { AppWidgetManager.getInstance(context) }.getOrNull()

    private val _placements = MutableStateFlow(loadPlacements())
    val placements: StateFlow<List<WidgetPlacement>> = _placements.asStateFlow()

    private var listening = false

    fun startListening() {
        if (listening) return
        runCatching { appWidgetHost?.startListening() }
        listening = true
    }

    fun stopListening() {
        if (!listening) return
        runCatching { appWidgetHost?.stopListening() }
        listening = false
    }

    fun allocateWidgetId(): Int {
        val allocated = runCatching { appWidgetHost?.allocateAppWidgetId() }.getOrNull()
        if (allocated != null && allocated > 0) return allocated
        val existingMax = _placements.value.maxOfOrNull { it.appWidgetId } ?: 1000
        return existingMax + 1
    }

    fun canBindProvider(packageName: String): Boolean {
        val mgr = appWidgetManager ?: return false
        val providers = runCatching { mgr.installedProviders }.getOrDefault(emptyList())
        return providers.any { it.provider?.packageName == packageName }
    }

    fun constraintsForProvider(
        packageName: String,
        cellWidthPx: Int,
        cellHeightPx: Int,
        bounds: GridBounds
    ): WidgetResizeConstraints {
        val mgr = appWidgetManager ?: return WidgetResizeConstraints(maxSpanX = bounds.columns, maxSpanY = bounds.rows)
        val info = runCatching {
            mgr.installedProviders.firstOrNull { it.provider?.packageName == packageName }
        }.getOrNull() ?: return WidgetResizeConstraints(maxSpanX = bounds.columns, maxSpanY = bounds.rows)

        val safeW = cellWidthPx.coerceAtLeast(1)
        val safeH = cellHeightPx.coerceAtLeast(1)
        val minX = ceil(info.minWidth.toFloat() / safeW).toInt().coerceIn(1, bounds.columns)
        val minY = ceil(info.minHeight.toFloat() / safeH).toInt().coerceIn(1, bounds.rows)
        val resizeMode = info.resizeMode
        return WidgetResizeConstraints(
            minSpanX = minX,
            minSpanY = minY,
            maxSpanX = bounds.columns,
            maxSpanY = bounds.rows,
            resizeHorizontal = (resizeMode and AppWidgetProviderInfo.RESIZE_HORIZONTAL) != 0,
            resizeVertical = (resizeMode and AppWidgetProviderInfo.RESIZE_VERTICAL) != 0
        )
    }

    fun updateWidgetSizeDp(appWidgetId: Int, minWidthDp: Int, minHeightDp: Int, maxWidthDp: Int, maxHeightDp: Int) {
        val mgr = appWidgetManager ?: return
        val opts = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, minWidthDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, minHeightDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, maxWidthDp)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, maxHeightDp)
        }
        runCatching { mgr.updateAppWidgetOptions(appWidgetId, opts) }
    }

    fun collides(
        candidate: WidgetPlacement,
        occupiedRects: List<OccupiedRect> = emptyList(),
        ignoreWidgetId: Int? = candidate.appWidgetId
    ): Boolean {
        val otherWidgets = _placements.value.filter { it.appWidgetId != ignoreWidgetId }
        val widgetRects = otherWidgets.map {
            OccupiedRect(it.pageIndex, it.column, it.row, it.spanX, it.spanY)
        }
        return (widgetRects + occupiedRects).any { rect ->
            rect.pageIndex == candidate.pageIndex &&
                rectsOverlap(
                    candidate.column, candidate.row, candidate.spanX, candidate.spanY,
                    rect.column, rect.row, rect.spanX, rect.spanY
                )
        }
    }

    fun upsertPlacement(
        placement: WidgetPlacement,
        bounds: GridBounds,
        resolveCollisions: Boolean = false,
        spillToNextPage: Boolean = false,
        occupiedRects: List<OccupiedRect> = emptyList(),
        constraints: WidgetResizeConstraints? = null
    ): WidgetPlacement {
        val minX = constraints?.minSpanX?.coerceIn(1, bounds.columns) ?: 1
        val minY = constraints?.minSpanY?.coerceIn(1, bounds.rows) ?: 1
        val maxX = constraints?.maxSpanX?.coerceIn(minX, bounds.columns) ?: bounds.columns
        val maxY = constraints?.maxSpanY?.coerceIn(minY, bounds.rows) ?: bounds.rows

        val clampedSpanX = placement.spanX.coerceIn(minX, maxX)
        val clampedSpanY = placement.spanY.coerceIn(minY, maxY)
        var safe = placement.copy(
            pageIndex = placement.pageIndex.coerceAtLeast(0),
            column = placement.column.coerceIn(0, (bounds.columns - clampedSpanX).coerceAtLeast(0)),
            row = placement.row.coerceIn(0, (bounds.rows - clampedSpanY).coerceAtLeast(0)),
            spanX = clampedSpanX,
            spanY = clampedSpanY
        )

        if (resolveCollisions && collides(safe, occupiedRects, ignoreWidgetId = safe.appWidgetId)) {
            val slot = findFirstFreeSlot(safe, bounds, occupiedRects)
            if (slot != null) {
                safe = safe.copy(column = slot.first, row = slot.second)
            } else if (spillToNextPage) {
                var page = safe.pageIndex + 1
                while (page < safe.pageIndex + 16) {
                    val trialPage = safe.copy(pageIndex = page, column = 0, row = 0)
                    val nextSlot = findFirstFreeSlot(trialPage, bounds, occupiedRects)
                    if (nextSlot != null) {
                        safe = trialPage.copy(column = nextSlot.first, row = nextSlot.second)
                        break
                    }
                    page++
                }
            }
        }

        val next = _placements.value.filterNot { it.appWidgetId == safe.appWidgetId } + safe
        savePlacements(next)
        return safe
    }

    fun compactPage(pageIndex: Int, bounds: GridBounds): Int {
        val onPage = _placements.value
            .filter { it.pageIndex == pageIndex }
            .sortedWith(compareBy({ it.row }, { it.column }, { it.appWidgetId }))
        val others = _placements.value.filter { it.pageIndex != pageIndex }.toMutableList()
        val placed = ArrayList<WidgetPlacement>(onPage.size)
        var moved = 0

        for (w in onPage) {
            val slot = findFreeSlotInList(w, bounds, placed) ?: w.column to w.row
            if (slot.first != w.column || slot.second != w.row) moved++
            placed += w.copy(column = slot.first, row = slot.second)
        }
        savePlacements(others + placed)
        return moved
    }

    fun pruneUninstalledProviders(installedPackages: Set<String>): Int {
        val current = _placements.value
        val (kept, removed) = current.partition { it.providerPackage in installedPackages }
        if (removed.isNotEmpty()) {
            savePlacements(kept)
            for (dead in removed) {
                runCatching { appWidgetHost?.deleteAppWidgetId(dead.appWidgetId) }
            }
        }
        return removed.size
    }

    fun removePlacement(appWidgetId: Int): Boolean {
        val before = _placements.value.size
        val next = _placements.value.filterNot { it.appWidgetId == appWidgetId }
        if (next.size == before) return false
        savePlacements(next)
        runCatching { appWidgetHost?.deleteAppWidgetId(appWidgetId) }
        return true
    }

    fun exportBackupMap(): Map<String, String> = mapOf(
        KEY_PLACEMENTS to encode(loadPlacements())
    )

    fun importBackupMap(map: Map<String, String>): List<WidgetPlacement> {
        val restored = decode(map[KEY_PLACEMENTS].orEmpty())
        savePlacements(restored)
        return restored
    }

    private fun findFirstFreeSlot(
        candidate: WidgetPlacement,
        bounds: GridBounds,
        occupiedRects: List<OccupiedRect>
    ): Pair<Int, Int>? {
        val maxCol = (bounds.columns - candidate.spanX).coerceAtLeast(0)
        val maxRow = (bounds.rows - candidate.spanY).coerceAtLeast(0)
        for (r in 0..maxRow) {
            for (c in 0..maxCol) {
                val trial = candidate.copy(column = c, row = r)
                if (!collides(trial, occupiedRects, ignoreWidgetId = candidate.appWidgetId)) {
                    return c to r
                }
            }
        }
        return null
    }

    private fun findFreeSlotInList(
        candidate: WidgetPlacement,
        bounds: GridBounds,
        placed: List<WidgetPlacement>
    ): Pair<Int, Int>? {
        val maxCol = (bounds.columns - candidate.spanX).coerceAtLeast(0)
        val maxRow = (bounds.rows - candidate.spanY).coerceAtLeast(0)
        for (r in 0..maxRow) {
            for (c in 0..maxCol) {
                val overlaps = placed.any { p ->
                    p.pageIndex == candidate.pageIndex &&
                        rectsOverlap(c, r, candidate.spanX, candidate.spanY, p.column, p.row, p.spanX, p.spanY)
                }
                if (!overlaps) return c to r
            }
        }
        return null
    }

    private fun rectsOverlap(
        ax: Int, ay: Int, aw: Int, ah: Int,
        bx: Int, by: Int, bw: Int, bh: Int
    ): Boolean = ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by

    private fun savePlacements(list: List<WidgetPlacement>) {
        prefs.edit().putString(KEY_PLACEMENTS, encode(list)).apply()
        _placements.value = list
    }

    private fun loadPlacements(): List<WidgetPlacement> =
        decode(prefs.getString(KEY_PLACEMENTS, "").orEmpty())

    private fun encode(list: List<WidgetPlacement>): String =
        list.joinToString("\n") { p ->
            listOf(
                p.appWidgetId.toString(),
                escape(p.providerPackage),
                escape(p.providerClass),
                p.pageIndex.toString(),
                p.column.toString(),
                p.row.toString(),
                p.spanX.toString(),
                p.spanY.toString()
            ).joinToString("|")
        }

    private fun decode(raw: String): List<WidgetPlacement> {
        if (raw.isBlank()) return emptyList()
        return raw.lines().mapNotNull { line ->
            val f = line.split('|')
            if (f.size < 8) return@mapNotNull null
            val id = f[0].toIntOrNull() ?: return@mapNotNull null
            if (id <= 0) return@mapNotNull null
            WidgetPlacement(
                appWidgetId = id,
                providerPackage = unescape(f[1]),
                providerClass = unescape(f[2]),
                pageIndex = f[3].toIntOrNull()?.coerceAtLeast(0) ?: 0,
                column = f[4].toIntOrNull()?.coerceAtLeast(0) ?: 0,
                row = f[5].toIntOrNull()?.coerceAtLeast(0) ?: 0,
                spanX = f[6].toIntOrNull()?.coerceAtLeast(1) ?: 1,
                spanY = f[7].toIntOrNull()?.coerceAtLeast(1) ?: 1
            )
        }
    }

    private fun escape(s: String): String = s.replace("\\", "\\\\").replace("|", "%7C").replace("\n", "%0A")
    private fun unescape(s: String): String = s.replace("%0A", "\n").replace("%7C", "|").replace("\\\\", "\\")

    companion object {
        const val DEFAULT_HOST_ID = 0x41505837
        private const val KEY_PLACEMENTS = "widget_placements_v1"
    }
}

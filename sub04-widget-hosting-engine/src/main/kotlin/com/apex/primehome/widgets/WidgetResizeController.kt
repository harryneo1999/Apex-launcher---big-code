package com.apex.primehome.widgets

/**
 * Pure-Kotlin resize controller enforcing grid bounds, minimum 1x1 span,
 * resize-mode axes, widget lock flags, and optional collision checks.
 */
object WidgetResizeController {

    fun computeProposal(
        record: HostedWidgetRecord,
        handle: WidgetResizeHandle,
        deltaSpanX: Int,
        deltaSpanY: Int,
        gridColumns: Int,
        gridRows: Int,
        policy: WidgetPolicyConfig,
        pageRecords: List<HostedWidgetRecord> = emptyList()
    ): WidgetResizeProposal {
        if (policy.lockWidgets || record.locked) {
            return WidgetResizeProposal(
                instanceId = record.instanceId,
                handle = handle,
                cellX = record.cellX,
                cellY = record.cellY,
                spanX = record.spanX,
                spanY = record.spanY,
                valid = false,
                reason = "WIDGET_LOCKED"
            )
        }
        if (record.resizeMode == WidgetResizeMode.NONE) {
            return WidgetResizeProposal(
                instanceId = record.instanceId,
                handle = handle,
                cellX = record.cellX,
                cellY = record.cellY,
                spanX = record.spanX,
                spanY = record.spanY,
                valid = false,
                reason = "RESIZE_DISABLED"
            )
        }

        val allowX = record.resizeMode == WidgetResizeMode.HORIZONTAL || record.resizeMode == WidgetResizeMode.BOTH
        val allowY = record.resizeMode == WidgetResizeMode.VERTICAL || record.resizeMode == WidgetResizeMode.BOTH
        val dx = if (allowX) deltaSpanX else 0
        val dy = if (allowY) deltaSpanY else 0

        var x = record.cellX
        var y = record.cellY
        var sx = record.spanX
        var sy = record.spanY

        when (handle) {
            WidgetResizeHandle.RIGHT, WidgetResizeHandle.TOP_RIGHT, WidgetResizeHandle.BOTTOM_RIGHT ->
                sx = (sx + dx).coerceIn(1, gridColumns - x)
            WidgetResizeHandle.LEFT, WidgetResizeHandle.TOP_LEFT, WidgetResizeHandle.BOTTOM_LEFT -> {
                val shift = dx.coerceIn(-x, sx - 1)
                x += shift
                sx -= shift
            }
            WidgetResizeHandle.TOP, WidgetResizeHandle.BOTTOM -> Unit
        }

        when (handle) {
            WidgetResizeHandle.BOTTOM, WidgetResizeHandle.BOTTOM_LEFT, WidgetResizeHandle.BOTTOM_RIGHT ->
                sy = (sy + dy).coerceIn(1, gridRows - y)
            WidgetResizeHandle.TOP, WidgetResizeHandle.TOP_LEFT, WidgetResizeHandle.TOP_RIGHT -> {
                val shift = dy.coerceIn(-y, sy - 1)
                y += shift
                sy -= shift
            }
            WidgetResizeHandle.LEFT, WidgetResizeHandle.RIGHT -> Unit
        }

        val overlaps = !policy.allowOverlap && pageRecords.any { other ->
            other.instanceId != record.instanceId &&
                other.pageId == record.pageId &&
                rectsOverlap(x, y, sx, sy, other.cellX, other.cellY, other.spanX, other.spanY)
        }

        return if (overlaps) {
            WidgetResizeProposal(
                instanceId = record.instanceId,
                handle = handle,
                cellX = x,
                cellY = y,
                spanX = sx,
                spanY = sy,
                valid = false,
                reason = "COLLISION"
            )
        } else {
            WidgetResizeProposal(
                instanceId = record.instanceId,
                handle = handle,
                cellX = x,
                cellY = y,
                spanX = sx,
                spanY = sy,
                valid = true
            )
        }
    }

    fun computeSizeMetrics(
        spanX: Int,
        spanY: Int,
        cellWidthDp: Int,
        cellHeightDp: Int,
        paddingDp: Float
    ): WidgetSizeMetrics {
        val pad = (paddingDp * 2f).toInt().coerceAtLeast(0)
        val minW = (spanX * cellWidthDp - pad).coerceAtLeast(40)
        val minH = (spanY * cellHeightDp - pad).coerceAtLeast(40)
        return WidgetSizeMetrics(
            minWidthDp = minW,
            minHeightDp = minH,
            maxWidthDp = minW + cellWidthDp / 2,
            maxHeightDp = minH + cellHeightDp / 2
        )
    }

    private fun rectsOverlap(
        ax: Int, ay: Int, aw: Int, ah: Int,
        bx: Int, by: Int, bw: Int, bh: Int
    ): Boolean = ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by
}

package com.apex.primehome.desktop

/**
 * Computes clamped, collision-checked resize spans for widgets and resizable desktop items.
 */
object ResizeSnapHelper {

    fun computeResizedCell(
        item: DesktopItem,
        handle: ResizeHandle,
        deltaSpanX: Int,
        deltaSpanY: Int,
        config: GridConfig,
        pageItems: List<DesktopItem>,
        minSpanX: Int = 1,
        minSpanY: Int = 1
    ): CellSpec? {
        if (config.lockDesktop || item.locked) return null
        val current = item.cell
        var x = current.cellX
        var y = current.cellY
        var sx = current.spanX
        var sy = current.spanY

        when (handle) {
            ResizeHandle.RIGHT, ResizeHandle.TOP_RIGHT, ResizeHandle.BOTTOM_RIGHT ->
                sx = (sx + deltaSpanX).coerceIn(minSpanX, config.columns - x)
            ResizeHandle.LEFT, ResizeHandle.TOP_LEFT, ResizeHandle.BOTTOM_LEFT -> {
                val shift = deltaSpanX.coerceIn(-x, sx - minSpanX)
                x += shift
                sx -= shift
            }
            ResizeHandle.TOP, ResizeHandle.BOTTOM -> Unit
        }

        when (handle) {
            ResizeHandle.BOTTOM, ResizeHandle.BOTTOM_LEFT, ResizeHandle.BOTTOM_RIGHT ->
                sy = (sy + deltaSpanY).coerceIn(minSpanY, config.rows - y)
            ResizeHandle.TOP, ResizeHandle.TOP_LEFT, ResizeHandle.TOP_RIGHT -> {
                val shift = deltaSpanY.coerceIn(-y, sy - minSpanY)
                y += shift
                sy -= shift
            }
            ResizeHandle.LEFT, ResizeHandle.RIGHT -> Unit
        }

        val candidate = CellSpec(
            cellX = x,
            cellY = y,
            spanX = sx,
            spanY = sy,
            subgridHalfX = if (x + sx >= config.columns) false else current.subgridHalfX,
            subgridHalfY = if (y + sy >= config.rows) false else current.subgridHalfY
        )

        val grid = OccupancyGrid(
            columns = config.columns,
            rows = config.rows,
            subgridEnabled = config.subgridEnabled,
            allowWidgetOverlap = config.allowWidgetOverlap
        )
        return if (grid.canPlace(item.type, candidate, pageItems, ignoreItemId = item.id)) candidate else null
    }
}

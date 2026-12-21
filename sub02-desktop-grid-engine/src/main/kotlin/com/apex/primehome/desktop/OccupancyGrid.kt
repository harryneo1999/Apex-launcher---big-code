package com.apex.primehome.desktop

import kotlin.math.abs

class OccupancyGrid(
    val columns: Int,
    val rows: Int,
    val subgridEnabled: Boolean,
    val allowWidgetOverlap: Boolean
) {
    private val unitCols = columns * 2
    private val unitRows = rows * 2

    fun isInBounds(cell: CellSpec): Boolean {
        if (!subgridEnabled && (cell.subgridHalfX || cell.subgridHalfY)) return false
        if (cell.spanX < 1 || cell.spanY < 1) return false
        return cell.unitX >= 0 &&
            cell.unitY >= 0 &&
            cell.unitX + cell.unitSpanX <= unitCols &&
            cell.unitY + cell.unitSpanY <= unitRows
    }

    fun clampToBounds(cell: CellSpec): CellSpec {
        val halfX = subgridEnabled && cell.subgridHalfX
        val halfY = subgridEnabled && cell.subgridHalfY
        val spanX = cell.spanX.coerceIn(1, columns)
        val spanY = cell.spanY.coerceIn(1, rows)
        val maxUnitX = unitCols - spanX * 2
        val maxUnitY = unitRows - spanY * 2
        val rawUnitX = (cell.cellX * 2 + if (halfX) 1 else 0).coerceIn(0, maxUnitX)
        val rawUnitY = (cell.cellY * 2 + if (halfY) 1 else 0).coerceIn(0, maxUnitY)
        return CellSpec(
            cellX = rawUnitX / 2,
            cellY = rawUnitY / 2,
            spanX = spanX,
            spanY = spanY,
            subgridHalfX = subgridEnabled && (rawUnitX % 2 == 1),
            subgridHalfY = subgridEnabled && (rawUnitY % 2 == 1)
        )
    }

    fun findCollisions(
        target: CellSpec,
        pageItems: List<DesktopItem>,
        ignoreItemId: String? = null
    ): List<DesktopItem> = pageItems.filter { item ->
        item.id != ignoreItemId && item.cell.intersects(target)
    }

    fun canPlace(
        itemType: DesktopItemType,
        target: CellSpec,
        pageItems: List<DesktopItem>,
        ignoreItemId: String? = null
    ): Boolean {
        if (!isInBounds(target)) return false
        val collisions = findCollisions(target, pageItems, ignoreItemId)
        if (collisions.isEmpty()) return true
        if (!allowWidgetOverlap) return false
        return itemType == DesktopItemType.WIDGET ||
            collisions.all { it.type == DesktopItemType.WIDGET }
    }

    fun findFolderMergeTarget(
        draggedType: DesktopItemType,
        target: CellSpec,
        pageItems: List<DesktopItem>,
        ignoreItemId: String? = null
    ): DesktopItem? {
        if (draggedType != DesktopItemType.APP && draggedType != DesktopItemType.SHORTCUT) return null
        if (target.spanX != 1 || target.spanY != 1) return null
        val collisions = findCollisions(target, pageItems, ignoreItemId)
        if (collisions.size != 1) return null
        val candidate = collisions.first()
        return when (candidate.type) {
            DesktopItemType.APP, DesktopItemType.SHORTCUT, DesktopItemType.FOLDER -> candidate
            DesktopItemType.WIDGET -> null
        }
    }

    fun findNearestVacantCell(
        itemType: DesktopItemType,
        preferredX: Int,
        preferredY: Int,
        spanX: Int,
        spanY: Int,
        pageItems: List<DesktopItem>,
        ignoreItemId: String? = null
    ): CellSpec? {
        val candidates = ArrayList<CellSpec>(columns * rows)
        for (y in 0..(rows - spanY)) {
            for (x in 0..(columns - spanX)) {
                val spec = CellSpec(x, y, spanX, spanY)
                if (canPlace(itemType, spec, pageItems, ignoreItemId)) {
                    candidates.add(spec)
                }
            }
        }
        return candidates.minByOrNull { spec ->
            val dx = abs(spec.cellX - preferredX)
            val dy = abs(spec.cellY - preferredY)
            dx * dx + dy * dy
        }
    }

    fun computePushReorder(
        dragged: DesktopItem,
        target: CellSpec,
        pageItems: List<DesktopItem>
    ): Map<String, CellSpec>? {
        if (!isInBounds(target)) return null
        val collisions = findCollisions(target, pageItems, ignoreItemId = dragged.id)
        if (collisions.isEmpty()) return emptyMap()
        if (collisions.any { it.locked || it.type == DesktopItemType.WIDGET }) return null

        val simulated = pageItems.filterNot { it.id == dragged.id }.toMutableList()
        simulated.add(dragged.copy(cell = target))

        val moved = LinkedHashMap<String, CellSpec>()
        for (collided in collisions) {
            simulated.removeAll { it.id == collided.id }
            val nextCell = findNearestVacantCell(
                itemType = collided.type,
                preferredX = collided.cell.cellX,
                preferredY = collided.cell.cellY,
                spanX = collided.cell.spanX,
                spanY = collided.cell.spanY,
                pageItems = simulated,
                ignoreItemId = collided.id
            ) ?: return null
            moved[collided.id] = nextCell
            simulated.add(collided.copy(cell = nextCell))
        }
        return moved
    }
}

package com.apex.primehome.dock

/**
 * Pure-Kotlin multi-page dock slot & overflow manager.
 */
object DockManager {

    fun clampPage(page: Int, pageCount: Int): Int =
        page.coerceIn(0, (pageCount - 1).coerceAtLeast(0))

    fun itemsForPage(snapshot: DockSnapshot, pageIndex: Int): List<DockItem> {
        val p = clampPage(pageIndex, snapshot.config.pageCount)
        return snapshot.items
            .filter { it.pageIndex == p && it.slotIndex in 0 until snapshot.config.columns }
            .sortedBy { it.slotIndex }
    }

    fun firstVacantSlot(snapshot: DockSnapshot, pageIndex: Int): Int? {
        val p = clampPage(pageIndex, snapshot.config.pageCount)
        val used = snapshot.items.filter { it.pageIndex == p }.map { it.slotIndex }.toHashSet()
        for (slot in 0 until snapshot.config.columns) {
            if (slot !in used) return slot
        }
        return null
    }

    fun placeOrSwap(
        snapshot: DockSnapshot,
        item: DockItem,
        targetPage: Int,
        targetSlot: Int
    ): DockSnapshot {
        if (snapshot.config.lockDock) return snapshot
        val p = clampPage(targetPage, snapshot.config.pageCount)
        val s = targetSlot.coerceIn(0, snapshot.config.columns - 1)

        val existingAtTarget = snapshot.items.find { it.id != item.id && it.pageIndex == p && it.slotIndex == s }
        val originItem = snapshot.items.find { it.id == item.id }

        val updated = snapshot.items.filterNot { it.id == item.id || it.id == existingAtTarget?.id }.toMutableList()
        updated.add(item.copy(pageIndex = p, slotIndex = s))

        if (existingAtTarget != null && originItem != null) {
            updated.add(
                existingAtTarget.copy(
                    pageIndex = originItem.pageIndex,
                    slotIndex = originItem.slotIndex
                )
            )
        }
        return snapshot.copy(items = updated)
    }

    fun removeItem(snapshot: DockSnapshot, itemId: String): DockSnapshot {
        if (snapshot.config.lockDock) return snapshot
        return snapshot.copy(items = snapshot.items.filterNot { it.id == itemId })
    }

    fun resizeColumns(snapshot: DockSnapshot, newColumns: Int): DockSnapshot {
        val cols = newColumns.coerceIn(3, 9)
        val cfg = snapshot.config.copy(columns = cols)
        val kept = ArrayList<DockItem>(snapshot.items.size)
        val overflow = ArrayList<DockItem>()

        for (item in snapshot.items) {
            if (item.slotIndex < cols && item.pageIndex < cfg.pageCount) {
                kept.add(item)
            } else {
                overflow.add(item)
            }
        }

        var working = snapshot.copy(config = cfg, items = kept)
        for (item in overflow) {
            val page = clampPage(item.pageIndex, cfg.pageCount)
            val slot = firstVacantSlot(working, page)
            if (slot != null) {
                working = placeOrSwap(working, item, page, slot)
            }
        }
        return working
    }
}

package com.apex.primehome.desktop

import java.util.UUID

object PageManager {

    const val INFINITE_SCROLL_VIRTUAL_COUNT = 10_000

    fun addPage(pages: List<DesktopPage>, id: String = "page_${UUID.randomUUID().toString().take(8)}"): List<DesktopPage> {
        val normalized = normalizeOrder(pages)
        val next = DesktopPage(
            id = id,
            orderIndex = normalized.size,
            isHome = normalized.isEmpty()
        )
        return normalized + next
    }

    fun removePage(
        pages: List<DesktopPage>,
        items: List<DesktopItem>,
        pageId: String,
        allowNonEmpty: Boolean = false
    ): Pair<List<DesktopPage>, List<DesktopItem>>? {
        if (pages.size <= 1) return null
        val target = pages.find { it.id == pageId } ?: return null
        val hasItems = items.any { it.pageId == pageId }
        if (hasItems && !allowNonEmpty) return null

        val remainingPages = normalizeOrder(pages.filterNot { it.id == pageId }).let { list ->
            if (target.isHome && list.none { it.isHome }) {
                list.mapIndexed { idx, p -> p.copy(isHome = idx == 0) }
            } else list
        }
        val remainingItems = items.filterNot { it.pageId == pageId }
        return remainingPages to remainingItems
    }

    fun reorderPage(pages: List<DesktopPage>, fromIndex: Int, toIndex: Int): List<DesktopPage> {
        val sorted = normalizeOrder(pages).toMutableList()
        if (fromIndex !in sorted.indices || toIndex !in sorted.indices || fromIndex == toIndex) {
            return sorted
        }
        val moved = sorted.removeAt(fromIndex)
        sorted.add(toIndex, moved)
        return normalizeOrder(sorted)
    }

    fun setHomePage(pages: List<DesktopPage>, pageId: String): List<DesktopPage> {
        if (pages.none { it.id == pageId }) return pages
        return normalizeOrder(pages).map { it.copy(isHome = it.id == pageId) }
    }

    fun homePageIndex(pages: List<DesktopPage>): Int {
        val sorted = normalizeOrder(pages)
        return sorted.indexOfFirst { it.isHome }.takeIf { it >= 0 } ?: 0
    }

    fun virtualToRealIndex(virtualIndex: Int, realPageCount: Int, infiniteScroll: Boolean): Int {
        if (realPageCount <= 1) return 0
        if (!infiniteScroll) return virtualIndex.coerceIn(0, realPageCount - 1)
        val mod = virtualIndex % realPageCount
        return if (mod < 0) mod + realPageCount else mod
    }

    fun initialVirtualIndex(realHomeIndex: Int, realPageCount: Int, infiniteScroll: Boolean): Int {
        if (!infiniteScroll || realPageCount <= 1) return realHomeIndex.coerceIn(0, (realPageCount - 1).coerceAtLeast(0))
        val center = (INFINITE_SCROLL_VIRTUAL_COUNT / 2)
        val aligned = center - (center % realPageCount)
        return aligned + realHomeIndex.coerceIn(0, realPageCount - 1)
    }

    private fun normalizeOrder(pages: List<DesktopPage>): List<DesktopPage> =
        pages.sortedBy { it.orderIndex }.mapIndexed { idx, p -> p.copy(orderIndex = idx) }
}

package com.apex.primehome.desktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PageManagerTest {

    @Test
    fun `prevents deleting last remaining page or non-empty page when disallowed`() {
        val single = listOf(DesktopPage("p0", 0, isHome = true))
        assertNull(PageManager.removePage(single, emptyList(), "p0"))

        val two = PageManager.addPage(single, "p1")
        val item = DesktopItem("i1", DesktopItemType.APP, "p1", CellSpec(0, 0))
        assertNull(PageManager.removePage(two, listOf(item), "p1", allowNonEmpty = false))
    }

    @Test
    fun `infinite scroll wraps negative and large virtual indices cleanly`() {
        assertEquals(2, PageManager.virtualToRealIndex(-1, realPageCount = 3, infiniteScroll = true))
        assertEquals(0, PageManager.virtualToRealIndex(3, realPageCount = 3, infiniteScroll = true))
        assertEquals(1, PageManager.virtualToRealIndex(4, realPageCount = 3, infiniteScroll = true))
    }

    @Test
    fun `reordering preserves home page identity`() {
        val pages = listOf(
            DesktopPage("p0", 0, isHome = false),
            DesktopPage("p1", 1, isHome = true),
            DesktopPage("p2", 2, isHome = false)
        )
        val reordered = PageManager.reorderPage(pages, fromIndex = 1, toIndex = 2)
        assertEquals("p1", reordered[2].id)
        assertTrue(reordered[2].isHome)
    }
}

package com.apex.primehome.desktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class ResizeSnapHelperTest {

    @Test
    fun `resizes widget within bounds when unobstructed`() {
        val widget = DesktopItem("w1", DesktopItemType.WIDGET, "p0", CellSpec(0, 0, 2, 2))
        val resized = ResizeSnapHelper.computeResizedCell(
            item = widget,
            handle = ResizeHandle.BOTTOM_RIGHT,
            deltaSpanX = 2,
            deltaSpanY = 1,
            config = GridConfig(columns = 5, rows = 6),
            pageItems = listOf(widget)
        )
        assertNotNull(resized)
        assertEquals(CellSpec(0, 0, 4, 3), resized)
    }

    @Test
    fun `blocks resize when colliding with another item`() {
        val widget = DesktopItem("w1", DesktopItemType.WIDGET, "p0", CellSpec(0, 0, 2, 2))
        val blocker = DesktopItem("a1", DesktopItemType.APP, "p0", CellSpec(2, 0, 1, 1))
        val resized = ResizeSnapHelper.computeResizedCell(
            item = widget,
            handle = ResizeHandle.RIGHT,
            deltaSpanX = 1,
            deltaSpanY = 0,
            config = GridConfig(columns = 5, rows = 6),
            pageItems = listOf(widget, blocker)
        )
        assertNull(resized)
    }
}

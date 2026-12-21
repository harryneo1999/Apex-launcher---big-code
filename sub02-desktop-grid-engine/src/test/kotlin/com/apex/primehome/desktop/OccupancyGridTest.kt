package com.apex.primehome.desktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OccupancyGridTest {

    @Test
    fun `half-cell subgrid detects overlap accurately`() {
        val grid = OccupancyGrid(columns = 5, rows = 6, subgridEnabled = true, allowWidgetOverlap = false)
        val existing = listOf(DesktopItem("a", DesktopItemType.APP, "p0", CellSpec(1, 1, 1, 1)))
        assertFalse(grid.canPlace(DesktopItemType.APP, CellSpec(1, 1, 1, 1, subgridHalfX = true), existing))
        assertTrue(grid.canPlace(DesktopItemType.APP, CellSpec(2, 1, 1, 1), existing))
    }

    @Test
    fun `widget overlap allows placing app over widget when enabled`() {
        val grid = OccupancyGrid(columns = 5, rows = 6, subgridEnabled = true, allowWidgetOverlap = true)
        val widget = DesktopItem("w1", DesktopItemType.WIDGET, "p0", CellSpec(0, 0, 4, 2))
        assertTrue(grid.canPlace(DesktopItemType.APP, CellSpec(1, 0, 1, 1), listOf(widget)))
    }

    @Test
    fun `folder merge targets single app or folder but never widget`() {
        val grid = OccupancyGrid(columns = 5, rows = 6, subgridEnabled = true, allowWidgetOverlap = false)
        val app = DesktopItem("a1", DesktopItemType.APP, "p0", CellSpec(2, 2))
        val widget = DesktopItem("w1", DesktopItemType.WIDGET, "p0", CellSpec(0, 0, 2, 2))
        assertEquals("a1", grid.findFolderMergeTarget(DesktopItemType.APP, CellSpec(2, 2), listOf(app, widget))?.id)
        assertNull(grid.findFolderMergeTarget(DesktopItemType.APP, CellSpec(0, 0), listOf(app, widget)))
    }

    @Test
    fun `push reorder moves colliding 1x1 item to nearest vacant cell`() {
        val grid = OccupancyGrid(columns = 4, rows = 4, subgridEnabled = false, allowWidgetOverlap = false)
        val dragged = DesktopItem("d", DesktopItemType.APP, "p0", CellSpec(0, 0))
        val blocker = DesktopItem("b", DesktopItemType.APP, "p0", CellSpec(1, 1))
        val pushed = grid.computePushReorder(dragged, CellSpec(1, 1), listOf(dragged, blocker))
        assertNotNull(pushed)
        assertTrue(pushed!!.containsKey("b"))
        assertFalse(pushed.getValue("b") == CellSpec(1, 1))
    }
}

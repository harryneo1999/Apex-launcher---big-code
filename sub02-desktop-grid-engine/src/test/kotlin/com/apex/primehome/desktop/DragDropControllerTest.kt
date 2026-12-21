package com.apex.primehome.desktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DragDropControllerTest {

    @Test
    fun `blocks drag when desktop is locked`() {
        val snap = DesktopSnapshot(
            config = GridConfig(lockDesktop = true),
            items = listOf(DesktopItem("a1", DesktopItemType.APP, "page_0", CellSpec(0, 0)))
        )
        val controller = DragDropController()
        assertEquals(DragActionResult.IgnoredLocked, controller.beginDrag(snap, "a1"))
    }

    @Test
    fun `commits move and supports undo and redo`() {
        val item = DesktopItem("a1", DesktopItemType.APP, "page_0", CellSpec(0, 0))
        val snap = DesktopSnapshot(items = listOf(item))
        val controller = DragDropController()

        controller.beginDrag(snap, "a1")
        controller.updateDragHover(snap, "page_0", CellSpec(2, 3))
        val result = controller.commitDrop(snap)
        assertTrue(result is DragActionResult.CommittedMove)
        val movedSnap = (result as DragActionResult.CommittedMove).snapshot
        assertEquals(CellSpec(2, 3), movedSnap.items.first().cell)

        val undone = controller.undo(movedSnap)!!
        assertEquals(CellSpec(0, 0), undone.items.first().cell)

        val redone = controller.redo(undone)!!
        assertEquals(CellSpec(2, 3), redone.items.first().cell)
    }

    @Test
    fun `triggers edge scroll only after dwell threshold`() {
        val item = DesktopItem("a1", DesktopItemType.APP, "page_0", CellSpec(0, 0))
        val snap = DesktopSnapshot(items = listOf(item))
        val controller = DragDropController(edgeScrollDwellMs = 500L)
        controller.beginDrag(snap, "a1")

        assertEquals(EdgeScrollDirection.NONE, controller.evaluateEdgeScroll(0.95f, nowMs = 1000L))
        assertEquals(EdgeScrollDirection.NONE, controller.evaluateEdgeScroll(0.95f, nowMs = 1400L))
        assertEquals(EdgeScrollDirection.RIGHT, controller.evaluateEdgeScroll(0.95f, nowMs = 1500L))
    }
}

package com.apex.primehome.dock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DockControllerTest {

    @Test
    fun `supports undo and redo across dock mutations`() {
        val controller = DockController(
            DockSnapshot(items = listOf(DockItem("a", 0, 0, "Phone")))
        )
        assertTrue(controller.placeOrSwap(DockItem("a", 0, 0, "Phone"), 0, 2))
        assertEquals(2, controller.snapshot.value.items.first().slotIndex)
        assertTrue(controller.undo())
        assertEquals(0, controller.snapshot.value.items.first().slotIndex)
        assertTrue(controller.redo())
        assertEquals(2, controller.snapshot.value.items.first().slotIndex)
    }

    @Test
    fun `blocks mutations when dock is locked`() {
        val controller = DockController(
            DockSnapshot(config = DockConfig(lockDock = true), items = listOf(DockItem("a", 0, 0, "Phone")))
        )
        assertFalse(controller.removeItem("a"))
    }
}

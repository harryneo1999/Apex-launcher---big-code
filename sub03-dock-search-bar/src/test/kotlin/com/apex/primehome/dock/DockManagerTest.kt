package com.apex.primehome.dock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class DockManagerTest {

    @Test
    fun `places and swaps dock items across pages`() {
        val a = DockItem("a", 0, 0, "Phone")
        val b = DockItem("b", 0, 1, "Messages")
        val snap = DockSnapshot(items = listOf(a, b))

        val swapped = DockManager.placeOrSwap(snap, a, targetPage = 0, targetSlot = 1)
        assertEquals(1, swapped.items.first { it.id == "a" }.slotIndex)
        assertEquals(0, swapped.items.first { it.id == "b" }.slotIndex)
    }

    @Test
    fun `respects locked dock`() {
        val a = DockItem("a", 0, 0, "Phone")
        val snap = DockSnapshot(config = DockConfig(lockDock = true), items = listOf(a))
        val result = DockManager.removeItem(snap, "a")
        assertEquals(1, result.items.size)
    }

    @Test
    fun `resizes columns and reseats overflow items`() {
        val items = (0 until 5).map { DockItem("i$it", 0, it, "App$it") }
        val snap = DockSnapshot(config = DockConfig(columns = 5), items = items)
        val resized = DockManager.resizeColumns(snap, 3)
        assertEquals(3, resized.config.columns)
        assertNotNull(DockManager.firstVacantSlot(resized, 0))
    }
}

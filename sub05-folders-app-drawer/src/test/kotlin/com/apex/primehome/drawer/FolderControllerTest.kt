package com.apex.primehome.drawer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderControllerTest {

    @Test
    fun `creates folder, enforces lock, reorders, moves across folders, and prunes`() {
        val ctrl = FolderController()
        val apps = (1..14).map {
            DrawerAppEntry("com.app$it", "Main", "App $it", category = AppCategory.PRODUCTIVITY)
        }
        val f1 = ctrl.createFolderFromEntries("f1", apps)
        assertEquals("Productivity", f1.title)
        assertEquals(2, f1.pageCount)

        assertTrue(ctrl.reorderItem("f1", 0, 2))
        assertEquals("com.app3/Main", ctrl.folders.value.first { it.folderId == "f1" }.items[0].componentKey)

        ctrl.createFolderFromEntries("f2", emptyList(), customTitle = "Archive")
        assertTrue(ctrl.moveItemBetweenFolders("f1", "f2", "com.app3/Main"))
        assertEquals(1, ctrl.folders.value.first { it.folderId == "f2" }.items.size)

        assertTrue(ctrl.setLocked("f1", true))
        assertFalse(ctrl.addItem("f1", FolderItem("x", "Extra", "com.extra/Main")))
        assertTrue(ctrl.setLocked("f1", false))
        assertTrue(ctrl.addItem("f1", FolderItem("x", "Extra", "com.extra/Main")))

        val pruned = ctrl.pruneInstalledComponents(setOf("com.app1/Main", "com.app3/Main"))
        assertTrue(pruned > 0)
    }
}

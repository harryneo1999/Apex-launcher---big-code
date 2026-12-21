package com.apex.primehome.drawer

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DrawerSmokeAndroidTest {

    @Test
    fun policyFolderAndHistoryStoresPersistAndExportBackup() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val policyStore = DrawerPolicyStore(ctx, prefsName = "test_drawer_policy")
        val cfg = DrawerPolicyConfig(columns = 5, sortMode = DrawerSortMode.RECENTLY_LAUNCHED)
        policyStore.save(cfg)
        assertEquals(cfg, policyStore.load())
        assertEquals("5", policyStore.exportBackupMap()["columns"])

        val folderStore = FolderStore(ctx, prefsName = "test_folders_store")
        val folders = listOf(
            FolderRecord(
                folderId = "f_social",
                title = "Social",
                items = listOf(FolderItem("i1", "Chat", "com.chat/Main"))
            )
        )
        folderStore.saveFolders(folders)
        assertEquals(folders, folderStore.loadFolders())
        assertEquals(folders, folderStore.importBackupMap(folderStore.exportBackupMap()))

        val historyStore = DrawerHistoryStore(ctx, prefsName = "test_drawer_history")
        val customTabs = listOf(DrawerTabSpec("t1", "Finance", categoryFilter = AppCategory.FINANCE, orderIndex = 5))
        historyStore.saveCustomTabs(customTabs)
        assertEquals(customTabs, historyStore.loadCustomTabs())
    }
}

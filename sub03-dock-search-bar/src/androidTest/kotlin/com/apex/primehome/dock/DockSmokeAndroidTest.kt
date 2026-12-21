package com.apex.primehome.dock

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DockSmokeAndroidTest {

    @Test
    fun policyStorePersistsAndExportsBackup() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val store = DockPolicyStore(ctx, prefsName = "test_dock_policy")
        val cfg = DockConfig(columns = 6, showLabels = true)
        store.save(cfg)
        assertEquals(cfg, store.load())
        assertEquals("6", store.exportBackupMap()["columns"])
    }
}

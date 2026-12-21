package com.apex.primehome.widgets

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WidgetSmokeAndroidTest {

    @Test
    fun policyAndRecordStoresPersistAndExportBackup() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val store = WidgetPolicyStore(ctx, prefsName = "test_widget_policy")
        val cfg = WidgetPolicyConfig(defaultPaddingDp = 8f, maxWidgetsPerPage = 6)
        store.save(cfg)
        assertEquals(cfg, store.load())
        assertEquals("6", store.exportBackupMap()["maxWidgetsPerPage"])

        val recStore = WidgetRecordStore(ctx, prefsName = "test_widget_records")
        val records = listOf(
            HostedWidgetRecord("w1", 77, "com.example/.Clock", "p0", 0, 0, 4, 2)
        )
        recStore.saveRecords(records)
        recStore.saveAllocatedLedger(setOf(77, 88))
        assertEquals(records, recStore.loadRecords())
        assertEquals(setOf(77, 88), recStore.loadAllocatedLedger())
    }
}

package com.apex.primehome.widgets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetHostControllerTest {

    @Test
    fun `enforces per-page widget cap and supports removal and orphan pruning`() {
        val ctrl = WidgetHostController(initialPolicy = WidgetPolicyConfig(maxWidgetsPerPage = 1))
        val first = ctrl.registerWidget("w1", "pkg/.W1", "p0", 0, 0, 2, 2, explicitAppWidgetId = 55)
        assertNotNull(first)
        assertNull(ctrl.registerWidget("w2", "pkg/.W2", "p0", 2, 0, 2, 2, explicitAppWidgetId = 56))

        val pruned = ctrl.pruneOrphans(listOf(55, 999))
        assertEquals(1, pruned)
        assertTrue(ctrl.allocatedLedger.contains(55))
        assertTrue(ctrl.removeWidget("w1", deleteHostId = true))
        assertEquals(0, ctrl.records.value.size)
    }
}

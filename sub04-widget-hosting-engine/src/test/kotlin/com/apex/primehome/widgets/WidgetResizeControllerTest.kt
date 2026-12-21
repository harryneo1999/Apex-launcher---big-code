package com.apex.primehome.widgets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetResizeControllerTest {

    @Test
    fun `clamps resize to grid bounds and rejects collisions`() {
        val w1 = HostedWidgetRecord("w1", 1, "pkg/.W1", "p0", 0, 0, 2, 2)
        val w2 = HostedWidgetRecord("w2", 2, "pkg/.W2", "p0", 2, 0, 2, 2)
        val policy = WidgetPolicyConfig(allowOverlap = false)

        val blocked = WidgetResizeController.computeProposal(
            record = w1,
            handle = WidgetResizeHandle.RIGHT,
            deltaSpanX = 1,
            deltaSpanY = 0,
            gridColumns = 5,
            gridRows = 6,
            policy = policy,
            pageRecords = listOf(w1, w2)
        )
        assertFalse(blocked.valid)
        assertEquals("COLLISION", blocked.reason)

        val valid = WidgetResizeController.computeProposal(
            record = w1,
            handle = WidgetResizeHandle.BOTTOM,
            deltaSpanX = 0,
            deltaSpanY = 2,
            gridColumns = 5,
            gridRows = 6,
            policy = policy,
            pageRecords = listOf(w1, w2)
        )
        assertTrue(valid.valid)
        assertEquals(4, valid.spanY)
    }
}

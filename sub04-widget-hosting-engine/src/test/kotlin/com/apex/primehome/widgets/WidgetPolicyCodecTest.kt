package com.apex.primehome.widgets

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetPolicyCodecTest {

    @Test
    fun `round-trips WidgetPolicyConfig cleanly`() {
        val original = WidgetPolicyConfig(
            defaultPaddingDp = 6f,
            allowOverlap = true,
            pauseUpdatesWhenOffscreen = false,
            autoPruneOrphanIds = false,
            maxWidgetsPerPage = 12,
            lockWidgets = true
        )
        assertEquals(original, WidgetPolicyCodec.fromMap(WidgetPolicyCodec.toMap(original)))
    }
}

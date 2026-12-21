package com.apex.primehome.desktop

import org.junit.Assert.assertEquals
import org.junit.Test

class DesktopPolicyCodecTest {

    @Test
    fun `round-trips GridConfig cleanly`() {
        val original = GridConfig(
            columns = 7,
            rows = 9,
            subgridEnabled = false,
            horizontalPaddingDp = 12f,
            verticalPaddingDp = 16f,
            cellGapDp = 6f,
            allowWidgetOverlap = true,
            lockDesktop = true,
            infiniteScroll = false,
            scrollEffect = ScrollEffect.CUBE_OUT,
            pageIndicatorStyle = PageIndicatorStyle.PILL,
            homePageIndex = 2
        )
        assertEquals(original, DesktopPolicyCodec.fromMap(DesktopPolicyCodec.toMap(original)))
    }
}

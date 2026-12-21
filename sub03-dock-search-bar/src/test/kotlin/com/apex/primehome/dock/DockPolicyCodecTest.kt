package com.apex.primehome.dock

import org.junit.Assert.assertEquals
import org.junit.Test

class DockPolicyCodecTest {

    @Test
    fun `round-trips DockConfig cleanly`() {
        val original = DockConfig(
            columns = 7,
            pageCount = 3,
            showLabels = true,
            backgroundShape = DockBackgroundShape.ROUNDED_RECT,
            backgroundAlpha = 0.55f,
            blurRadiusDp = 24f,
            searchBarPlacement = SearchBarPlacement.BELOW_DOCK,
            showVoiceButton = false,
            showLensButton = true,
            lockDock = true
        )
        assertEquals(original, DockPolicyCodec.fromMap(DockPolicyCodec.toMap(original)))
    }
}

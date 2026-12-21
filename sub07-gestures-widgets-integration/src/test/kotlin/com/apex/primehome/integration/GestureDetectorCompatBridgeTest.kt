package com.apex.primehome.integration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GestureDetectorCompatBridgeTest {

    @Test
    fun `classifies swipes, dock swipes, double taps, pinches, and resets tap state`() {
        val bridge = GestureDetectorCompatBridge(swipeThresholdPx = 50f, pinchThresholdPx = 40f)
        assertEquals(GestureTrigger.DOCK_SWIPE_UP, bridge.classifySwipe(0f, -120f, fromDock = true))
        assertEquals(GestureTrigger.TWO_FINGER_SWIPE_DOWN, bridge.classifySwipe(0f, 120f, pointerCount = 2))
        assertEquals(GestureTrigger.PINCH_OUT, bridge.classifyPinch(100f, 160f))

        assertNull(bridge.classifySingleTap(1000L))
        bridge.resetTapState()
        assertNull(bridge.classifySingleTap(1150L))
        assertEquals(GestureTrigger.DOUBLE_TAP, bridge.classifySingleTap(1300L))
    }
}

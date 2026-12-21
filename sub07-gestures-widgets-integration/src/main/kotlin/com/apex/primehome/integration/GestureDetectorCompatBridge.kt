package com.apex.primehome.integration

import android.view.MotionEvent
import kotlin.math.abs
import kotlin.math.hypot

class GestureDetectorCompatBridge(
    private val swipeThresholdPx: Float = 96f,
    private val pinchThresholdPx: Float = 72f,
    private val doubleTapWindowMs: Long = 320L
) {
    private var lastTapMs: Long = 0L

    fun resetTapState() {
        lastTapMs = 0L
    }

    fun classifySingleTap(nowMs: Long): GestureTrigger? {
        val delta = nowMs - lastTapMs
        lastTapMs = nowMs
        return if (delta in 1L..doubleTapWindowMs) {
            lastTapMs = 0L
            GestureTrigger.DOUBLE_TAP
        } else null
    }

    fun classifySwipe(
        dx: Float,
        dy: Float,
        pointerCount: Int = 1,
        fromDock: Boolean = false
    ): GestureTrigger? {
        val absX = abs(dx)
        val absY = abs(dy)
        if (maxOf(absX, absY) < swipeThresholdPx) return null

        if (pointerCount >= 2) {
            if (absY >= absX) {
                return if (dy < 0f) GestureTrigger.TWO_FINGER_SWIPE_UP else GestureTrigger.TWO_FINGER_SWIPE_DOWN
            }
            return null
        }

        if (absY >= absX) {
            if (dy < 0f) {
                return if (fromDock) GestureTrigger.DOCK_SWIPE_UP else GestureTrigger.SWIPE_UP
            }
            return GestureTrigger.SWIPE_DOWN
        }
        return if (dx < 0f) GestureTrigger.SWIPE_LEFT else GestureTrigger.SWIPE_RIGHT
    }

    fun classifyPinch(initialSpanPx: Float, currentSpanPx: Float): GestureTrigger? {
        if (initialSpanPx <= 0f) return null
        val delta = currentSpanPx - initialSpanPx
        if (abs(delta) < pinchThresholdPx) return null
        return if (delta < 0f) GestureTrigger.PINCH_IN else GestureTrigger.PINCH_OUT
    }

    fun distanceBetweenPointers(event: MotionEvent): Float {
        if (event.pointerCount < 2) return 0f
        return hypot(event.getX(1) - event.getX(0), event.getY(1) - event.getY(0))
    }
}

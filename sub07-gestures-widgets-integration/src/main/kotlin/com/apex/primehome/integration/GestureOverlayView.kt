package com.apex.primehome.integration

import android.content.Context
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration

class GestureOverlayView(
    context: Context,
    private val router: GestureRouter,
    private val actionHandler: GestureActionHandler,
    var edgeInsets: EdgeExclusionInsets = EdgeExclusionInsets()
) : View(context) {

    private val bridge = GestureDetectorCompatBridge(
        swipeThresholdPx = ViewConfiguration.get(context).scaledTouchSlop * 3f
    )

    private var downX = 0f
    private var downY = 0f
    private var initialPinchSpan = 0f
    private var maxPointers = 1
    private var gestureActive = false

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                if (edgeInsets.isExcluded(event.x, event.y, width, height)) {
                    gestureActive = false
                    return false
                }
                downX = event.x
                downY = event.y
                maxPointers = 1
                initialPinchSpan = 0f
                gestureActive = true
                return true
            }
            MotionEvent.ACTION_POINTER_DOWN -> {
                if (!gestureActive) return false
                maxPointers = maxOf(maxPointers, event.pointerCount)
                if (event.pointerCount >= 2) {
                    initialPinchSpan = bridge.distanceBetweenPointers(event)
                }
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!gestureActive) return false
                if (event.pointerCount >= 2 && initialPinchSpan > 0f) {
                    val span = bridge.distanceBetweenPointers(event)
                    bridge.classifyPinch(initialPinchSpan, span)?.let { trigger ->
                        initialPinchSpan = span
                        bridge.resetTapState()
                        router.dispatch(trigger, actionHandler)
                    }
                }
                return true
            }
            MotionEvent.ACTION_POINTER_UP -> {
                if (gestureActive && event.pointerCount >= 2) {
                    initialPinchSpan = 0f
                }
                return true
            }
            MotionEvent.ACTION_UP -> {
                if (!gestureActive) return false
                gestureActive = false
                val dx = event.x - downX
                val dy = event.y - downY
                val fromDock = height > 0 && downY > height * 0.82f
                val trigger = bridge.classifySwipe(dx, dy, pointerCount = maxPointers, fromDock = fromDock)
                    ?: bridge.classifySingleTap(event.eventTime)
                if (trigger != null) {
                    return router.dispatch(trigger, actionHandler)
                }
                return false
            }
            MotionEvent.ACTION_CANCEL -> {
                gestureActive = false
                initialPinchSpan = 0f
                bridge.resetTapState()
                return false
            }
        }
        return super.onTouchEvent(event)
    }
}

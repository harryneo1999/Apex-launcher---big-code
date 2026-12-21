package com.apex.primehome.widgets

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.TypedValue
import android.view.MotionEvent
import android.view.View
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * Interactive overlay resize frame rendering border & handles and converting
 * touch drags into quantized cell-span deltas.
 */
class WidgetResizeFrameView(context: Context) : View(context) {

    interface Listener {
        fun onResizeDelta(handle: WidgetResizeHandle, deltaSpanX: Int, deltaSpanY: Int)
        fun onResizeFinished()
    }

    var listener: Listener? = null

    var cellWidthPx: Float = 120f
        set(value) { field = value.coerceAtLeast(24f) }

    var cellHeightPx: Float = 120f
        set(value) { field = value.coerceAtLeast(24f) }

    var resizeMode: WidgetResizeMode = WidgetResizeMode.BOTH
        set(value) {
            field = value
            visibility = if (value == WidgetResizeMode.NONE) GONE else VISIBLE
            invalidate()
        }

    private var activeHandle: WidgetResizeHandle? = null
    private var downX = 0f
    private var downY = 0f
    private var lastEmittedDx = 0
    private var lastEmittedDy = 0

    private val frameRect = RectF()
    private val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(2f)
        color = Color.parseColor("#FF67A3FF")
    }
    private val handlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.WHITE
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (resizeMode == WidgetResizeMode.NONE) return
        val inset = dp(6f)
        frameRect.set(inset, inset, width - inset, height - inset)
        canvas.drawRoundRect(frameRect, dp(12f), dp(12f), framePaint)

        val r = dp(6f)
        for ((_, cx, cy) in handlePoints()) {
            canvas.drawCircle(cx, cy, r, handlePaint)
        }
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (resizeMode == WidgetResizeMode.NONE) return false
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                val hit = hitTestHandle(event.x, event.y) ?: return false
                activeHandle = hit
                downX = event.x
                downY = event.y
                lastEmittedDx = 0
                lastEmittedDy = 0
                parent?.requestDisallowInterceptTouchEvent(true)
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val handle = activeHandle ?: return false
                val dxCells = ((event.x - downX) / cellWidthPx).roundToInt()
                val dyCells = ((event.y - downY) / cellHeightPx).roundToInt()
                if (dxCells != lastEmittedDx || dyCells != lastEmittedDy) {
                    lastEmittedDx = dxCells
                    lastEmittedDy = dyCells
                    listener?.onResizeDelta(handle, dxCells, dyCells)
                }
                return true
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                activeHandle = null
                listener?.onResizeFinished()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    fun hitTestHandle(x: Float, y: Float): WidgetResizeHandle? {
        val touchRadius = dp(24f)
        return handlePoints()
            .filter { (handle, _, _) -> isHandleEnabled(handle) }
            .minByOrNull { (_, hx, hy) -> hypot(x - hx, y - hy) }
            ?.takeIf { (_, hx, hy) -> hypot(x - hx, y - hy) <= touchRadius }
            ?.first
    }

    private fun isHandleEnabled(handle: WidgetResizeHandle): Boolean = when (resizeMode) {
        WidgetResizeMode.NONE -> false
        WidgetResizeMode.HORIZONTAL -> handle in setOf(WidgetResizeHandle.LEFT, WidgetResizeHandle.RIGHT)
        WidgetResizeMode.VERTICAL -> handle in setOf(WidgetResizeHandle.TOP, WidgetResizeHandle.BOTTOM)
        WidgetResizeMode.BOTH -> true
    }

    private fun handlePoints(): List<Triple<WidgetResizeHandle, Float, Float>> {
        val inset = dp(6f)
        val left = inset
        val right = (width - inset).coerceAtLeast(left)
        val top = inset
        val bottom = (height - inset).coerceAtLeast(top)
        val midX = (left + right) * 0.5f
        val midY = (top + bottom) * 0.5f
        return listOf(
            Triple(WidgetResizeHandle.TOP_LEFT, left, top),
            Triple(WidgetResizeHandle.TOP, midX, top),
            Triple(WidgetResizeHandle.TOP_RIGHT, right, top),
            Triple(WidgetResizeHandle.RIGHT, right, midY),
            Triple(WidgetResizeHandle.BOTTOM_RIGHT, right, bottom),
            Triple(WidgetResizeHandle.BOTTOM, midX, bottom),
            Triple(WidgetResizeHandle.BOTTOM_LEFT, left, bottom),
            Triple(WidgetResizeHandle.LEFT, left, midY)
        )
    }

    private fun dp(v: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics)
}

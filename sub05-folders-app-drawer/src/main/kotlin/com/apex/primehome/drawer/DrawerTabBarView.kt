package com.apex.primehome.drawer

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.TypedValue
import android.view.View

/**
 * Lightweight category/work tab indicator bar for the app drawer.
 */
class DrawerTabBarView(context: Context) : View(context) {

    var tabCount: Int = 3
        set(value) {
            field = value.coerceAtLeast(1)
            invalidate()
        }

    private var selectedIndex = 0
    private var offset = 0f

    private val indicatorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#FF67A3FF")
    }
    private val rect = RectF()

    fun setSelection(index: Int, positionOffset: Float = 0f) {
        selectedIndex = index.coerceIn(0, (tabCount - 1).coerceAtLeast(0))
        offset = positionOffset.coerceIn(0f, 1f)
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), dp(4f).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val segW = width.toFloat() / tabCount.toFloat()
        val left = (selectedIndex + offset) * segW + dp(12f)
        val right = (left + segW - dp(24f)).coerceAtMost(width.toFloat())
        rect.set(left, 0f, right, height.toFloat())
        canvas.drawRoundRect(rect, dp(2f), dp(2f), indicatorPaint)
    }

    private fun dp(v: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics)
}

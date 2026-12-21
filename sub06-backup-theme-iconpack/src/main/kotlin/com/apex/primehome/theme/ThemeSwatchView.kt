package com.apex.primehome.theme

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.TypedValue
import android.view.View

/**
 * Circular color swatch view with optional selection ring for launcher theme pickers.
 */
class ThemeSwatchView(context: Context) : View(context) {

    var swatchColor: Int = Color.parseColor("#FF67A3FF")
        set(value) {
            field = value
            fillPaint.color = value
            invalidate()
        }

    var isSelectedSwatch: Boolean = false
        set(value) {
            field = value
            invalidate()
        }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = swatchColor
        style = Paint.Style.FILL
    }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = dp(2.5f)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width * 0.5f
        val cy = height * 0.5f
        val r = (minOf(width, height) * 0.5f) - dp(4f)
        if (r <= 0f) return
        canvas.drawCircle(cx, cy, r, fillPaint)
        if (isSelectedSwatch) {
            canvas.drawCircle(cx, cy, r + dp(2f), ringPaint)
        }
    }

    private fun dp(v: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics)
}

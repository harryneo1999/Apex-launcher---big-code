package com.apex.primehome.dock

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.TypedValue
import android.view.View

/**
 * Zero-allocation dock backdrop renderer supporting NONE, ROUNDED_RECT, PILL, and FULL_WIDTH_BAR.
 */
class DockBackdropView(context: Context) : View(context) {

    var config: DockConfig = DockConfig()
        set(value) {
            field = value
            fillPaint.color = Color.argb(
                (value.backgroundAlpha.coerceIn(0f, 1f) * 255f).toInt(),
                24,
                27,
                34
            )
            invalidate()
        }

    private val rect = RectF()
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(184, 24, 27, 34)
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(1f)
        color = Color.argb(48, 255, 255, 255)
    }

    init {
        isClickable = false
        isFocusable = false
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (config.backgroundShape == DockBackgroundShape.NONE || config.backgroundAlpha <= 0.01f) return

        val padX = dp(config.horizontalPaddingDp)
        val padY = dp(config.verticalPaddingDp)
        when (config.backgroundShape) {
            DockBackgroundShape.FULL_WIDTH_BAR -> {
                rect.set(0f, padY, width.toFloat(), height.toFloat() - padY)
                val r = dp(config.cornerRadiusDp)
                canvas.drawRoundRect(rect, r, r, fillPaint)
            }
            DockBackgroundShape.ROUNDED_RECT -> {
                rect.set(padX, padY, width - padX, height - padY)
                val r = dp(config.cornerRadiusDp)
                canvas.drawRoundRect(rect, r, r, fillPaint)
                canvas.drawRoundRect(rect, r, r, strokePaint)
            }
            DockBackgroundShape.PILL -> {
                rect.set(padX, padY, width - padX, height - padY)
                val r = (rect.height() * 0.5f).coerceAtLeast(1f)
                canvas.drawRoundRect(rect, r, r, fillPaint)
                canvas.drawRoundRect(rect, r, r, strokePaint)
            }
            DockBackgroundShape.NONE -> Unit
        }
    }

    private fun dp(v: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics)
}

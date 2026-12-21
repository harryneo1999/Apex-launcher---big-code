package com.apex.primehome.desktop

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.TypedValue
import android.view.View

class PageIndicatorView(context: Context) : View(context) {

    var style: PageIndicatorStyle = PageIndicatorStyle.DOTS
        set(value) {
            field = value
            visibility = if (value == PageIndicatorStyle.NONE) GONE else VISIBLE
            invalidate()
        }

    var pageCount: Int = 1
        set(value) {
            field = value.coerceAtLeast(1)
            invalidate()
        }

    private var currentPosition = 0
    private var positionOffset = 0f

    private val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val inactivePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(105, 255, 255, 255) }
    private val tempRect = RectF()

    fun setColors(activeArgb: Int, inactiveArgb: Int) {
        activePaint.color = activeArgb
        inactivePaint.color = inactiveArgb
        invalidate()
    }

    fun onPageScrolled(position: Int, offset: Float) {
        currentPosition = position.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        positionOffset = offset.coerceIn(0f, 1f)
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val h = dp(16f).toInt()
        val w = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(w, h)
    }

    override fun onDraw(canvas: Canvas) {
        if (style == PageIndicatorStyle.NONE || pageCount <= 1) return
        val cy = height * 0.5f
        when (style) {
            PageIndicatorStyle.DOTS -> drawDots(canvas, cy)
            PageIndicatorStyle.PILL -> drawPill(canvas, cy)
            PageIndicatorStyle.LINE -> drawLine(canvas, cy)
            PageIndicatorStyle.NONE -> Unit
        }
    }

    private fun drawDots(canvas: Canvas, cy: Float) {
        val radius = dp(3.5f)
        val spacing = dp(12f)
        val totalW = (pageCount - 1) * spacing
        val startX = (width - totalW) * 0.5f

        for (i in 0 until pageCount) {
            canvas.drawCircle(startX + i * spacing, cy, radius, inactivePaint)
        }
        val activeX = startX + (currentPosition + positionOffset) * spacing
        canvas.drawCircle(activeX, cy, radius * 1.15f, activePaint)
    }

    private fun drawPill(canvas: Canvas, cy: Float) {
        val dotW = dp(6f)
        val activeW = dp(18f)
        val gap = dp(6f)
        val totalW = (pageCount - 1) * dotW + activeW + (pageCount - 1) * gap
        var x = (width - totalW) * 0.5f
        val r = dp(3f)

        for (i in 0 until pageCount) {
            val isActive = i == currentPosition
            val w = if (isActive) activeW else dotW
            tempRect.set(x, cy - r, x + w, cy + r)
            canvas.drawRoundRect(tempRect, r, r, if (isActive) activePaint else inactivePaint)
            x += w + gap
        }
    }

    private fun drawLine(canvas: Canvas, cy: Float) {
        val trackW = (width * 0.45f).coerceAtLeast(dp(64f))
        val startX = (width - trackW) * 0.5f
        val halfH = dp(1.5f)
        tempRect.set(startX, cy - halfH, startX + trackW, cy + halfH)
        canvas.drawRoundRect(tempRect, halfH, halfH, inactivePaint)

        val segW = trackW / pageCount.toFloat()
        val left = startX + (currentPosition + positionOffset) * segW
        tempRect.set(left, cy - halfH, (left + segW).coerceAtMost(startX + trackW), cy + halfH)
        canvas.drawRoundRect(tempRect, halfH, halfH, activePaint)
    }

    private fun dp(v: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics)
}

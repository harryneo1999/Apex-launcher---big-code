package com.apex.primehome.drawer

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.TypedValue
import android.view.View

/**
 * Custom folder icon preview rendering circular/rounded container and mini slot cells.
 */
class FolderPreviewView(context: Context) : View(context) {

    var coverStyle: FolderCoverStyle = FolderCoverStyle.GRID_2X2
        set(value) {
            field = value
            invalidate()
        }

    var itemCount: Int = 0
        set(value) {
            field = value.coerceAtLeast(0)
            invalidate()
        }

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(204, 29, 35, 48)
    }
    private val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(220, 103, 163, 255)
    }
    private val rect = RectF()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        when (coverStyle) {
            FolderCoverStyle.RING -> {
                val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = dp(2.5f)
                    color = Color.argb(200, 103, 163, 255)
                }
                canvas.drawCircle(w * 0.5f, h * 0.5f, (minOf(w, h) * 0.5f) - dp(3f), p)
            }
            else -> {
                rect.set(dp(2f), dp(2f), w - dp(2f), h - dp(2f))
                canvas.drawRoundRect(rect, dp(16f), dp(16f), bgPaint)
            }
        }

        val gridN = if (coverStyle == FolderCoverStyle.GRID_3X3) 3 else 2
        val maxCells = (gridN * gridN).coerceAtMost(itemCount)
        val inset = dp(10f)
        val gap = dp(4f)
        val cellSize = ((minOf(w, h) - inset * 2f - gap * (gridN - 1)) / gridN).coerceAtLeast(4f)

        for (i in 0 until maxCells) {
            val r = i / gridN
            val c = i % gridN
            val left = inset + c * (cellSize + gap)
            val top = inset + r * (cellSize + gap)
            rect.set(left, top, left + cellSize, top + cellSize)
            canvas.drawRoundRect(rect, dp(3f), dp(3f), cellPaint)
        }
    }

    private fun dp(v: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics)
}

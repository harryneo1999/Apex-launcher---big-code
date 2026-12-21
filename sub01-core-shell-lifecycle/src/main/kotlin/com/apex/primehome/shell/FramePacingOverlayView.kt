package com.apex.primehome.shell

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.TypedValue
import android.view.View
import java.util.Locale

/**
 * Zero-allocation debug HUD rendering live refresh rate, avg/p99 frame time,
 * jank percentage, thermal status, and a rolling 60-sample frame-time bar graph.
 */
class FramePacingOverlayView(context: Context) : View(context) {

    private val barCount = 60
    private val frameBars = FloatArray(barCount)
    private var barSamples = 0
    private var report: FramePacingReport = FramePacingReport()
    private var coldStartMs: Long? = null

    private val bgRect = RectF()
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(185, 16, 18, 24)
    }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textSize = dp(10.5f)
        typeface = android.graphics.Typeface.MONOSPACE
    }
    private val greenBar = Paint().apply { color = Color.parseColor("#4CAF50") }
    private val amberBar = Paint().apply { color = Color.parseColor("#FFC107") }
    private val redBar = Paint().apply { color = Color.parseColor("#F44336") }
    private val linePaint = Paint().apply {
        color = Color.argb(140, 255, 255, 255)
        strokeWidth = dp(1f)
    }

    private var headerLine = "60Hz | avg 16.6ms | p99 16.6ms"
    private var subLine = "jank 0.0% | thermal NONE"

    init {
        isClickable = false
        isFocusable = false
    }

    fun updateTelemetry(newReport: FramePacingReport, buffer: FrameTimeRingBuffer, coldMs: Long?) {
        report = newReport
        coldStartMs = coldMs
        barSamples = buffer.copyChronological(frameBars)
        headerLine = String.format(
            Locale.US,
            "%.0fHz | avg %.1fms | p99 %.1fms",
            newReport.activeRefreshRateHz,
            newReport.avgFrameTimeMs,
            newReport.p99FrameTimeMs
        )
        val coldTag = coldMs?.let { " | cold ${it}ms" } ?: ""
        subLine = String.format(
            Locale.US,
            "jank %.1f%% | %s%s",
            newReport.jankPercent,
            newReport.thermalState.name,
            coldTag
        )
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(dp(236f).toInt(), dp(76f).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        val r = dp(8f)
        bgRect.set(0f, 0f, width.toFloat(), height.toFloat())
        canvas.drawRoundRect(bgRect, r, r, bgPaint)

        val pad = dp(8f)
        canvas.drawText(headerLine, pad, dp(16f), textPaint)
        canvas.drawText(subLine, pad, dp(30f), textPaint)

        val graphTop = dp(38f)
        val graphBottom = height - dp(6f)
        val graphHeight = (graphBottom - graphTop).coerceAtLeast(1f)
        val graphWidth = (width - pad * 2).coerceAtLeast(1f)

        val budgetMs = (1000f / report.activeRefreshRateHz.coerceAtLeast(1f))
        val maxScaleMs = budgetMs * 2.5f
        val budgetY = graphBottom - (budgetMs / maxScaleMs) * graphHeight
        canvas.drawLine(pad, budgetY, width - pad, budgetY, linePaint)

        if (barSamples <= 0) return
        val step = graphWidth / barCount.toFloat()
        val barW = (step - dp(0.75f)).coerceAtLeast(1f)
        val startOffset = barCount - barSamples

        for (i in 0 until barSamples) {
            val ms = frameBars[i]
            val ratio = (ms / maxScaleMs).coerceIn(0.05f, 1f)
            val left = pad + (startOffset + i) * step
            val top = graphBottom - ratio * graphHeight
            val paint = when {
                ms <= budgetMs * 1.15f -> greenBar
                ms <= budgetMs * 1.65f -> amberBar
                else -> redBar
            }
            canvas.drawRect(left, top, left + barW, graphBottom, paint)
        }
    }

    private fun dp(v: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics)
}

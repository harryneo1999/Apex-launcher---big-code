package com.apex.primehome.desktop

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.TypedValue
import android.view.ViewGroup
import kotlin.math.floor

class CellLayoutView(context: Context) : ViewGroup(context) {

    class LayoutParams(
        var cell: CellSpec
    ) : ViewGroup.LayoutParams(MATCH_PARENT, MATCH_PARENT)

    var gridConfig: GridConfig = GridConfig()
        set(value) {
            field = value
            requestLayout()
            invalidate()
        }

    var dropPreview: DropPreview? = null
        set(value) {
            field = value
            invalidate()
        }

    private val previewRect = RectF()
    private val previewFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val previewStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = dp(2f)
    }

    private var cellWidthPx = 1f
    private var cellHeightPx = 1f
    private var padXPx = 0f
    private var padYPx = 0f
    private var gapPx = 0f

    init {
        setWillNotDraw(false)
    }

    fun pointToCell(x: Float, y: Float, spanX: Int = 1, spanY: Int = 1): CellSpec {
        val relX = (x - padXPx).coerceAtLeast(0f)
        val relY = (y - padYPx).coerceAtLeast(0f)
        val stepX = (cellWidthPx + gapPx).coerceAtLeast(1f)
        val stepY = (cellHeightPx + gapPx).coerceAtLeast(1f)

        return if (gridConfig.subgridEnabled) {
            val halfUnitX = floor((relX / (stepX * 0.5f))).toInt()
                .coerceIn(0, gridConfig.columns * 2 - spanX * 2)
            val halfUnitY = floor((relY / (stepY * 0.5f))).toInt()
                .coerceIn(0, gridConfig.rows * 2 - spanY * 2)
            CellSpec(
                cellX = halfUnitX / 2,
                cellY = halfUnitY / 2,
                spanX = spanX,
                spanY = spanY,
                subgridHalfX = halfUnitX % 2 == 1,
                subgridHalfY = halfUnitY % 2 == 1
            )
        } else {
            val cx = floor(relX / stepX).toInt().coerceIn(0, gridConfig.columns - spanX)
            val cy = floor(relY / stepY).toInt().coerceIn(0, gridConfig.rows - spanY)
            CellSpec(cx, cy, spanX, spanY)
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = MeasureSpec.getSize(heightMeasureSpec)
        setMeasuredDimension(w, h)

        padXPx = dp(gridConfig.horizontalPaddingDp)
        padYPx = dp(gridConfig.verticalPaddingDp)
        gapPx = dp(gridConfig.cellGapDp)

        val availW = (w - padXPx * 2f - gapPx * (gridConfig.columns - 1)).coerceAtLeast(1f)
        val availH = (h - padYPx * 2f - gapPx * (gridConfig.rows - 1)).coerceAtLeast(1f)
        cellWidthPx = availW / gridConfig.columns.toFloat()
        cellHeightPx = availH / gridConfig.rows.toFloat()

        for (i in 0 until childCount) {
            val child = getChildAt(i)
            val lp = child.layoutParams as? LayoutParams ?: continue
            val cw = (lp.cell.spanX * cellWidthPx + (lp.cell.spanX - 1) * gapPx).toInt().coerceAtLeast(1)
            val ch = (lp.cell.spanY * cellHeightPx + (lp.cell.spanY - 1) * gapPx).toInt().coerceAtLeast(1)
            child.measure(
                MeasureSpec.makeMeasureSpec(cw, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(ch, MeasureSpec.EXACTLY)
            )
        }
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            val lp = child.layoutParams as? LayoutParams ?: continue
            computeRectForCell(lp.cell, previewRect)
            child.layout(
                previewRect.left.toInt(),
                previewRect.top.toInt(),
                previewRect.right.toInt(),
                previewRect.bottom.toInt()
            )
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val preview = dropPreview ?: return
        computeRectForCell(preview.targetCell, previewRect)
        val (fill, stroke) = when (preview.status) {
            DropPreviewStatus.VALID -> Color.argb(65, 76, 175, 80) to Color.argb(210, 76, 175, 80)
            DropPreviewStatus.FOLDER_MERGE -> Color.argb(75, 255, 193, 7) to Color.argb(220, 255, 193, 7)
            DropPreviewStatus.PUSH_REORDER -> Color.argb(65, 33, 150, 243) to Color.argb(210, 33, 150, 243)
            DropPreviewStatus.BLOCKED -> Color.argb(75, 244, 67, 54) to Color.argb(220, 244, 67, 54)
        }
        previewFillPaint.color = fill
        previewStrokePaint.color = stroke
        val radius = dp(12f)
        canvas.drawRoundRect(previewRect, radius, radius, previewFillPaint)
        canvas.drawRoundRect(previewRect, radius, radius, previewStrokePaint)
    }

    private fun computeRectForCell(cell: CellSpec, out: RectF) {
        val stepX = cellWidthPx + gapPx
        val stepY = cellHeightPx + gapPx
        val fx = cell.cellX + if (gridConfig.subgridEnabled && cell.subgridHalfX) 0.5f else 0f
        val fy = cell.cellY + if (gridConfig.subgridEnabled && cell.subgridHalfY) 0.5f else 0f
        val left = padXPx + fx * stepX
        val top = padYPx + fy * stepY
        val w = cell.spanX * cellWidthPx + (cell.spanX - 1) * gapPx
        val h = cell.spanY * cellHeightPx + (cell.spanY - 1) * gapPx
        out.set(left, top, left + w, top + h)
    }

    private fun dp(v: Float): Float =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics)
}

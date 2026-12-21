package com.apex.primehome.theme

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.drawable.Drawable
import androidx.core.graphics.PathParser
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

object IconCompositor {

    fun compose(
        source: Drawable,
        sizePx: Int,
        scaleFactor: Float = 1.0f,
        shapePolicy: IconShapePolicy = IconShapePolicy.SYSTEM_DEFAULT,
        maskBitmap: Bitmap? = null,
        uponDrawable: Drawable? = null
    ): Bitmap = composeStyled(
        source = source,
        sizePx = sizePx,
        spec = IconCustomizationSpec(shape = shapePolicy, scale = scaleFactor),
        maskBitmap = maskBitmap,
        uponDrawable = uponDrawable
    )

    fun composeStyled(
        source: Drawable,
        sizePx: Int,
        spec: IconCustomizationSpec,
        maskBitmap: Bitmap? = null,
        uponDrawable: Drawable? = null,
        badgeCount: Int? = null
    ): Bitmap {
        val safeSize = sizePx.coerceAtLeast(24)
        val out = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)

        val clampedScale = spec.scale.coerceIn(0.5f, 1.5f)
        val inset = (safeSize * (1f - clampedScale)) * 0.5f
        val dx = spec.offsetXDp * (safeSize / 48f)
        val dy = spec.offsetYDp * (safeSize / 48f)

        val srcBitmap = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
        val srcCanvas = Canvas(srcBitmap)
        if (spec.rotationDeg != 0f) {
            srcCanvas.rotate(spec.rotationDeg, safeSize * 0.5f, safeSize * 0.5f)
        }
        source.setBounds(
            (inset + dx).toInt(),
            (inset + dy).toInt(),
            (safeSize - inset + dx).toInt(),
            (safeSize - inset + dy).toInt()
        )
        source.draw(srcCanvas)

        if (spec.monochrome) {
            val monoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
            }
            val monoBitmap = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
            Canvas(monoBitmap).drawBitmap(srcBitmap, 0f, 0f, monoPaint)
            srcBitmap.recycle()
            return finishComposition(out, canvas, monoBitmap, safeSize, spec, maskBitmap, uponDrawable, badgeCount)
        }

        return finishComposition(out, canvas, srcBitmap, safeSize, spec, maskBitmap, uponDrawable, badgeCount)
    }

    private fun finishComposition(
        out: Bitmap,
        canvas: Canvas,
        srcBitmap: Bitmap,
        safeSize: Int,
        spec: IconCustomizationSpec,
        maskBitmap: Bitmap?,
        uponDrawable: Drawable?,
        badgeCount: Int?
    ): Bitmap {
        val srcCanvas = Canvas(srcBitmap)

        if (maskBitmap != null) {
            val scaledMask = Bitmap.createScaledBitmap(maskBitmap, safeSize, safeSize, true)
            val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            }
            srcCanvas.drawBitmap(scaledMask, 0f, 0f, maskPaint)
            scaledMask.recycle()
        } else if (spec.shape != IconShapePolicy.SYSTEM_DEFAULT) {
            val path = buildShapePath(spec.shape, safeSize.toFloat(), spec.customSvgPath)
            val clipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
            }
            val maskLayer = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ALPHA_8)
            Canvas(maskLayer).drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG))
            srcCanvas.drawBitmap(maskLayer, 0f, 0f, clipPaint)
            maskLayer.recycle()
        }

        val tintColor = spec.tintHex?.let(::parseColorOrNull)
        if (tintColor != null && spec.tintStrength > 0f) {
            val alpha = (spec.tintStrength.coerceIn(0f, 1f) * 255).toInt()
            val tintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
                color = Color.argb(alpha, Color.red(tintColor), Color.green(tintColor), Color.blue(tintColor))
            }
            srcCanvas.drawRect(0f, 0f, safeSize.toFloat(), safeSize.toFloat(), tintPaint)
        }

        if (spec.shadow.elevationDp > 0f) {
            val shadowColor = spec.shadow.spotColorHex?.let(::parseColorOrNull) ?: Color.argb(96, 0, 0, 0)
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = shadowColor
                maskFilter = android.graphics.BlurMaskFilter(
                    (spec.shadow.elevationDp * 1.5f).coerceAtLeast(1f),
                    android.graphics.BlurMaskFilter.Blur.NORMAL
                )
            }
            val alphaMask = srcBitmap.extractAlpha()
            canvas.drawBitmap(alphaMask, 0f, spec.shadow.elevationDp * 0.6f, shadowPaint)
            alphaMask.recycle()
        }

        canvas.drawBitmap(srcBitmap, 0f, 0f, null)
        srcBitmap.recycle()

        val borderColor = spec.border.colorHex?.let(::parseColorOrNull)
        if (spec.border.widthDp > 0f && borderColor != null && spec.shape != IconShapePolicy.SYSTEM_DEFAULT) {
            val strokePx = spec.border.widthDp * (safeSize / 48f)
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokePx
                color = borderColor
            }
            canvas.drawPath(buildShapePath(spec.shape, safeSize.toFloat(), spec.customSvgPath), borderPaint)
        }

        if (uponDrawable != null) {
            uponDrawable.setBounds(0, 0, safeSize, safeSize)
            uponDrawable.draw(canvas)
        }

        drawBadgeIfNeeded(canvas, safeSize, spec.badge, badgeCount)
        return out
    }

    private fun drawBadgeIfNeeded(
        canvas: Canvas,
        size: Int,
        badge: BadgeCustomizationSpec,
        badgeCount: Int?
    ) {
        val effectiveStyle = when (badge.style) {
            BadgeStyle.NONE -> return
            BadgeStyle.AUTO -> if ((badgeCount ?: 0) > 0) BadgeStyle.COUNT else return
            else -> badge.style
        }
        val radius = (size * 0.14f * badge.scale.coerceIn(0.6f, 1.5f)).coerceAtLeast(5f)
        val pad = radius + (size * 0.04f)
        val ox = badge.offsetXDp * (size / 48f)
        val oy = badge.offsetYDp * (size / 48f)

        val (cx, cy) = when (badge.anchor) {
            BadgeAnchor.TOP_END -> (size - pad + ox) to (pad + oy)
            BadgeAnchor.TOP_START -> (pad + ox) to (pad + oy)
            BadgeAnchor.BOTTOM_END -> (size - pad + ox) to (size - pad + oy)
            BadgeAnchor.BOTTOM_START -> (pad + ox) to (size - pad + oy)
        }

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = badge.colorHex?.let(::parseColorOrNull) ?: Color.parseColor("#FFFF3B30")
        }
        canvas.drawCircle(cx, cy, radius, bgPaint)

        if (effectiveStyle == BadgeStyle.COUNT && badgeCount != null && badgeCount > 0) {
            val text = if (badgeCount > 99) "99+" else badgeCount.toString()
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = badge.textColorHex?.let(::parseColorOrNull) ?: Color.WHITE
                textSize = radius * 1.15f
                textAlign = Paint.Align.CENTER
            }
            val textY = cy - (textPaint.descent() + textPaint.ascent()) * 0.5f
            canvas.drawText(text, cx, textY, textPaint)
        }
    }

    private fun buildShapePath(policy: IconShapePolicy, size: Float, customSvgPath: String?): Path {
        if (policy == IconShapePolicy.CUSTOM_PATH && !customSvgPath.isNullOrBlank()) {
            val parsed = runCatching { PathParser.createPathFromPathData(customSvgPath) }.getOrNull()
            if (parsed != null) {
                val bounds = RectF()
                parsed.computeBounds(bounds, true)
                val maxDim = maxOf(bounds.width(), bounds.height()).coerceAtLeast(1f)
                val scale = size / maxDim
                val matrix = android.graphics.Matrix().apply {
                    setScale(scale, scale)
                    postTranslate(-bounds.left * scale, -bounds.top * scale)
                }
                parsed.transform(matrix)
                return parsed
            }
        }

        val rect = RectF(0f, 0f, size, size)
        return Path().apply {
            when (policy) {
                IconShapePolicy.SYSTEM_DEFAULT -> addRect(rect, Path.Direction.CW)
                IconShapePolicy.CIRCLE -> addOval(rect, Path.Direction.CW)
                IconShapePolicy.ROUNDED_SQUARE -> addRoundRect(rect, size * 0.22f, size * 0.22f, Path.Direction.CW)
                IconShapePolicy.SQUIRCLE -> addRoundRect(rect, size * 0.34f, size * 0.34f, Path.Direction.CW)
                IconShapePolicy.TEARDROP -> {
                    val radii = floatArrayOf(
                        size * 0.5f, size * 0.5f,
                        size * 0.5f, size * 0.5f,
                        size * 0.12f, size * 0.12f,
                        size * 0.5f, size * 0.5f
                    )
                    addRoundRect(rect, radii, Path.Direction.CW)
                }
                IconShapePolicy.HEXAGON -> addPolygon(size, 6)
                IconShapePolicy.OCTAGON -> addPolygon(size, 8)
                IconShapePolicy.PEBBLE -> {
                    val radii = floatArrayOf(
                        size * 0.45f, size * 0.45f,
                        size * 0.25f, size * 0.25f,
                        size * 0.45f, size * 0.45f,
                        size * 0.45f, size * 0.45f
                    )
                    addRoundRect(rect, radii, Path.Direction.CW)
                }
                IconShapePolicy.CUSTOM_PATH -> addRect(rect, Path.Direction.CW)
            }
        }
    }

    private fun Path.addPolygon(size: Float, sides: Int) {
        val cx = size * 0.5f
        val cy = size * 0.5f
        val r = min(cx, cy)
        for (i in 0 until sides) {
            val angle = Math.toRadians((360.0 / sides) * i - 90.0)
            val x = (cx + r * cos(angle)).toFloat()
            val y = (cy + r * sin(angle)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    private fun parseColorOrNull(hex: String): Int? =
        runCatching { Color.parseColor(hex) }.getOrNull()
}
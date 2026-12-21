package com.apex.primehome.shell

import kotlin.math.abs

/**
 * Pure Kotlin math helpers for wallpaper parallax, step calculation, zoom-out, and settling.
 */
object WallpaperMath {

    const val SETTLE_EPSILON = 0.0005f

    fun computeTargetOffsetX(
        pageIndex: Int,
        pageOffset: Float,
        pageCount: Int,
        strength: Float
    ): Float {
        val clampedPages = pageCount.coerceAtLeast(1)
        if (clampedPages == 1) return 0.5f
        val denom = (clampedPages - 1).toFloat()
        val rawFraction = ((pageIndex + pageOffset) / denom).coerceIn(0f, 1f)
        val centered = 0.5f + (rawFraction - 0.5f) * strength.coerceIn(0f, 2f)
        return centered.coerceIn(0f, 1f)
    }

    fun computeStepX(pageCount: Int): Float {
        val pages = pageCount.coerceAtLeast(1)
        return if (pages <= 1) 1f else 1f / (pages - 1).toFloat()
    }

    fun stepToward(current: Float, target: Float, alpha: Float): Float {
        val a = alpha.coerceIn(0.05f, 1f)
        val next = current + (target - current) * a
        return if (abs(target - next) < SETTLE_EPSILON) target else next
    }

    fun isSettled(current: Float, target: Float): Boolean =
        abs(target - current) < SETTLE_EPSILON

    fun clampZoom(zoom: Float): Float = zoom.coerceIn(0f, 1f)
}

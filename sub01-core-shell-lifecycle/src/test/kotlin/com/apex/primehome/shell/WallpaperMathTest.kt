package com.apex.primehome.shell

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WallpaperMathTest {

    @Test
    fun `centers single-page workspace at 0_5`() {
        assertEquals(0.5f, WallpaperMath.computeTargetOffsetX(0, 0f, 1, 1f), 0.0001f)
    }

    @Test
    fun `clamps parallax offset between 0 and 1 even with strong parallax`() {
        val left = WallpaperMath.computeTargetOffsetX(0, 0f, 3, 2.0f)
        val right = WallpaperMath.computeTargetOffsetX(2, 0f, 3, 2.0f)
        assertEquals(0f, left, 0.0001f)
        assertEquals(1f, right, 0.0001f)
    }

    @Test
    fun `smoothing converges to exact target within finite steps`() {
        var cur = 0.0f
        val target = 1.0f
        repeat(60) {
            cur = WallpaperMath.stepToward(cur, target, 0.25f)
        }
        assertTrue(WallpaperMath.isSettled(cur, target))
        assertEquals(target, cur, 0.0001f)
    }
}

package com.apex.primehome.shell

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FrameTimeRingBufferTest {

    @Test
    fun `computes accurate percentiles and jank count at 120Hz`() {
        val buf = FrameTimeRingBuffer(capacity = 100)
        repeat(95) { buf.record(8.0) }
        repeat(4) { buf.record(10.0) }
        buf.record(25.0) // janky at 120Hz (budget ~11.25ms)

        val stats = buf.computeStats(120f)
        assertEquals(100, stats.sampleCount)
        assertEquals(1, stats.jankyFrames)
        assertEquals(25.0, stats.worstMs, 0.001)
        assertTrue(stats.p95Ms >= 8.0)
        assertEquals(25.0, stats.p99Ms, 0.001)
    }

    @Test
    fun `wraps chronologically without losing ordering`() {
        val buf = FrameTimeRingBuffer(capacity = 16)
        for (i in 1..20) {
            buf.record(i.toDouble())
        }
        assertEquals(16, buf.size())

        val out = FloatArray(5)
        val n = buf.copyChronological(out)
        assertEquals(5, n)
        assertEquals(16f, out[0], 0.001f)
        assertEquals(20f, out[4], 0.001f)
    }

    @Test
    fun `ignores NaN and non-positive values`() {
        val buf = FrameTimeRingBuffer(capacity = 16)
        buf.record(Double.NaN)
        buf.record(-5.0)
        buf.record(0.0)
        buf.record(8.3)
        assertEquals(1, buf.size())
    }
}

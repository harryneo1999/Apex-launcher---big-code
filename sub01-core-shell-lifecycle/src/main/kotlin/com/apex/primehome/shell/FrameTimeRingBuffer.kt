package com.apex.primehome.shell

import java.util.Arrays

/**
 * Fixed-capacity, zero-allocation circular buffer for 120fps+ frame-time sampling.
 * Uses a pre-allocated scratch array for percentile computation so hot-path sampling
 * never allocates objects on the Choreographer frame thread.
 */
class FrameTimeRingBuffer(val capacity: Int = 240) {
    init {
        require(capacity >= 16) { "Ring buffer capacity must be >= 16" }
    }

    private val samples = DoubleArray(capacity)
    private val scratch = DoubleArray(capacity)
    private var writeIndex = 0
    private var count = 0

    fun record(deltaMs: Double) {
        if (!deltaMs.isFinite() || deltaMs <= 0.0) return
        samples[writeIndex] = deltaMs
        writeIndex = (writeIndex + 1) % capacity
        if (count < capacity) count++
    }

    fun clear() {
        writeIndex = 0
        count = 0
    }

    fun size(): Int = count

    /**
     * Copies chronological samples (oldest -> newest) into [dest] without allocation.
     * Returns the number of samples written.
     */
    fun copyChronological(dest: FloatArray): Int {
        val n = minOf(count, dest.size)
        val start = if (count < capacity) 0 else writeIndex
        val skip = count - n
        for (i in 0 until n) {
            val idx = (start + skip + i) % capacity
            dest[i] = samples[idx].toFloat()
        }
        return n
    }

    data class Stats(
        val avgMs: Double,
        val p95Ms: Double,
        val p99Ms: Double,
        val worstMs: Double,
        val jankyFrames: Int,
        val sampleCount: Int
    )

    fun computeStats(targetRefreshRateHz: Float): Stats {
        if (count == 0) {
            val nominal = 1000.0 / targetRefreshRateHz.coerceAtLeast(1f)
            return Stats(nominal, nominal, nominal, nominal, 0, 0)
        }

        var sum = 0.0
        val budgetMs = (1000.0 / targetRefreshRateHz.coerceAtLeast(1f)) * 1.35
        var jank = 0

        for (i in 0 until count) {
            val v = samples[i]
            scratch[i] = v
            sum += v
            if (v > budgetMs) jank++
        }

        Arrays.sort(scratch, 0, count)
        val p95Idx = ((count - 1) * 0.95).toInt().coerceIn(0, count - 1)
        val p99Idx = ((count - 1) * 0.99).toInt().coerceIn(0, count - 1)

        return Stats(
            avgMs = sum / count,
            p95Ms = scratch[p95Idx],
            p99Ms = scratch[p99Idx],
            worstMs = scratch[count - 1],
            jankyFrames = jank,
            sampleCount = count
        )
    }
}

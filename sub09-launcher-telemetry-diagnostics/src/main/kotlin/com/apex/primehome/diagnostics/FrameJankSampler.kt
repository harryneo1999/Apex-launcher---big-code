package com.apex.primehome.diagnostics

import android.view.Choreographer

data class FrameMetricsSummary(
    val sampledFrames: Long,
    val jankyFrames: Long,
    val jankThresholdMs: Double
)

/**
 * Samples frame intervals via Choreographer to detect jank spikes in the home shell.
 */
class FrameJankSampler(
    private val jankThresholdMs: Double = 16.67,
    private val ringBuffer: DiagnosticRingBuffer? = null
) : Choreographer.FrameCallback {

    private var active = false
    private var lastFrameTimeNanos: Long = 0L
    private var sampled: Long = 0L
    private var janky: Long = 0L

    fun start() {
        if (active) return
        active = true
        lastFrameTimeNanos = 0L
        Choreographer.getInstance().postFrameCallback(this)
    }

    fun stop() {
        if (!active) return
        active = false
        Choreographer.getInstance().removeFrameCallback(this)
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!active) return
        if (lastFrameTimeNanos != 0L) {
            val deltaMs = (frameTimeNanos - lastFrameTimeNanos) / 1_000_000.0
            sampled++
            if (deltaMs > jankThresholdMs) {
                janky++
                ringBuffer?.record(
                    timestampMs = frameTimeNanos / 1_000_000L,
                    severity = DiagnosticSeverity.WARN,
                    tag = "FrameJank",
                    message = "frame_delta_ms=${"%.2f".format(deltaMs)}"
                )
            }
        }
        lastFrameTimeNanos = frameTimeNanos
        Choreographer.getInstance().postFrameCallback(this)
    }

    @Synchronized
    fun summary(): FrameMetricsSummary = FrameMetricsSummary(sampled, janky, jankThresholdMs)
}

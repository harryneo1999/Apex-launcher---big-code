package com.apex.primehome.shell

import android.app.Activity
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.view.Choreographer
import android.view.Surface
import android.view.Window
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class RefreshRateCoordinator(
    private val context: Context,
    private val windowProvider: () -> Window?,
    private val activityProvider: () -> Activity?,
    private val reportIntervalFrames: Int = 30
) : Choreographer.FrameCallback {

    val ringBuffer = FrameTimeRingBuffer(capacity = 240)

    private val displayManager =
        context.getSystemService(Context.DISPLAY_SERVICE) as DisplayManager
    private val powerManager =
        context.getSystemService(Context.POWER_SERVICE) as PowerManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var lastFrameNanos: Long = 0L
    private var framesSinceReport: Int = 0
    private var running = false
    private var activePolicy: ShellPolicy = ShellPolicy()
    private var currentThermal: ThermalState = ThermalState.NONE

    private val _report = MutableStateFlow(FramePacingReport())
    val report: StateFlow<FramePacingReport> = _report.asStateFlow()

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = reevaluate()
        override fun onDisplayRemoved(displayId: Int) = reevaluate()
        override fun onDisplayChanged(displayId: Int) = reevaluate()
    }

    private val thermalListener: PowerManager.OnThermalStatusChangedListener? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        PowerManager.OnThermalStatusChangedListener { status ->
            currentThermal = mapThermalStatus(status)
            reevaluate()
        }
        } else null

    fun registerSystemListeners() {
        displayManager.registerDisplayListener(displayListener, mainHandler)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && thermalListener is PowerManager.OnThermalStatusChangedListener) {
            currentThermal = mapThermalStatus(powerManager.currentThermalStatus)
            runCatching { powerManager.addThermalStatusListener(thermalListener) }
        }
    }

    fun unregisterSystemListeners() {
        displayManager.unregisterDisplayListener(displayListener)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && thermalListener is PowerManager.OnThermalStatusChangedListener) {
            runCatching { powerManager.removeThermalStatusListener(thermalListener) }
        }
    }

    fun applyPolicy(activity: Activity, policy: ShellPolicy) {
        activePolicy = policy
        val supported = querySupportedRefreshRates(activity)
        val chosen = RefreshRateSelector.select(
            supportedHz = supported,
            targetHz = policy.targetRefreshRateHz,
            preferHighest = policy.preferHighestRefreshRate,
            thermalAdaptive = policy.thermalAdaptiveRefreshRate,
            thermalState = currentThermal
        )

        val win = windowProvider() ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val compat = if (policy.preferHighestRefreshRate) {
                Surface.FRAME_RATE_COMPATIBILITY_FIXED_SOURCE
            } else {
                Surface.FRAME_RATE_COMPATIBILITY_DEFAULT
            }
            runCatching { win.setFrameRate(chosen, compat) }
        } else {
            val attrs = win.attributes
            attrs.preferredRefreshRate = chosen
            win.attributes = attrs
        }

        _report.value = _report.value.copy(
            activeRefreshRateHz = chosen,
            supportedRefreshRatesHz = supported,
            thermalState = currentThermal
        )
    }

    fun startTelemetry() {
        if (running) return
        running = true
        lastFrameNanos = 0L
        framesSinceReport = 0
        Choreographer.getInstance().postFrameCallback(this)
    }

    fun stopTelemetry() {
        running = false
        Choreographer.getInstance().removeFrameCallback(this)
    }

    override fun doFrame(frameTimeNanos: Long) {
        if (!running) return
        if (lastFrameNanos != 0L) {
            val deltaMs = (frameTimeNanos - lastFrameNanos) / 1_000_000.0
            if (deltaMs in 1.0..500.0) {
                ringBuffer.record(deltaMs)
                framesSinceReport++
                if (framesSinceReport >= reportIntervalFrames) {
                    framesSinceReport = 0
                    publishStats()
                }
            }
        }
        lastFrameNanos = frameTimeNanos
        Choreographer.getInstance().postFrameCallback(this)
    }

    private fun publishStats() {
        val current = _report.value
        val stats = ringBuffer.computeStats(current.activeRefreshRateHz)
        _report.value = current.copy(
            avgFrameTimeMs = stats.avgMs,
            p95FrameTimeMs = stats.p95Ms,
            p99FrameTimeMs = stats.p99Ms,
            worstFrameTimeMs = stats.worstMs,
            jankyFrames = stats.jankyFrames,
            totalSamples = stats.sampleCount
        )
    }

    private fun reevaluate() {
        val act = activityProvider() ?: return
        applyPolicy(act, activePolicy)
    }

    private fun querySupportedRefreshRates(activity: Activity): List<Float> {
        val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            activity.display
        } else {
            @Suppress("DEPRECATION")
            activity.windowManager.defaultDisplay
        } ?: return listOf(60f)

        val rates = display.supportedModes.map { it.refreshRate }.filter { it > 0f }.distinct().sorted()
        return if (rates.isEmpty()) listOf(display.refreshRate.coerceAtLeast(60f)) else rates
    }

    private fun mapThermalStatus(status: Int): ThermalState = when (status) {
        PowerManager.THERMAL_STATUS_NONE -> ThermalState.NONE
        PowerManager.THERMAL_STATUS_LIGHT -> ThermalState.LIGHT
        PowerManager.THERMAL_STATUS_MODERATE -> ThermalState.MODERATE
        PowerManager.THERMAL_STATUS_SEVERE -> ThermalState.SEVERE
        PowerManager.THERMAL_STATUS_CRITICAL -> ThermalState.CRITICAL
        PowerManager.THERMAL_STATUS_EMERGENCY -> ThermalState.EMERGENCY
        PowerManager.THERMAL_STATUS_SHUTDOWN -> ThermalState.SHUTDOWN
        else -> ThermalState.NONE
    }
}

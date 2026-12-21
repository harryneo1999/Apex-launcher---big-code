package com.apex.primehome.shell

import android.app.Activity
import android.app.ActivityManager
import android.content.ComponentCallbacks2
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.view.MotionEvent
import android.view.Window
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface ShellEvent {
    data object HomeIntentReentered : ShellEvent
    data object QuickStartRequested : ShellEvent
    data class MultiWindowChanged(val isInMultiWindow: Boolean) : ShellEvent
    data class ConfigurationUpdated(val configuration: Configuration) : ShellEvent
    data class MemoryTrimmed(val snapshot: MemoryPressureSnapshot) : ShellEvent
}

class ShellLifecycleCoordinator(
    private val context: Context,
    val policyStore: ShellPolicyStore = ShellPolicyStore(context)
) {
    private val systemBars = SystemBarsController()
    private val wallpaperBridge = WallpaperBridge(context)
    private var activeActivity: Activity? = null
    private var activeWindow: Window? = null

    val refreshRate = RefreshRateCoordinator(
        context = context,
        windowProvider = { activeWindow },
        activityProvider = { activeActivity }
    )

    private var scope: CoroutineScope? = null
    private var colorSyncJob: Job? = null
    private val coldStartNano: Long = System.nanoTime()
    private var coldStartMs: Long? = null
    private var lastMemorySnapshot: MemoryPressureSnapshot? = null
    private var inMultiWindow = false

    val policy: StateFlow<ShellPolicy> = policyStore.policy
    val insets: StateFlow<ShellInsets> = systemBars.insets
    val frameReport: StateFlow<FramePacingReport> = refreshRate.report
    val wallpaperOffsets: StateFlow<Pair<Float, Float>> = wallpaperBridge.offsets
    val wallpaperHints: StateFlow<WallpaperThemeHints> = wallpaperBridge.themeHints

    private val _events = MutableSharedFlow<ShellEvent>(extraBufferCapacity = 32)
    val events: SharedFlow<ShellEvent> = _events.asSharedFlow()

    private val memoryCallbacks = object : ComponentCallbacks2 {
        override fun onConfigurationChanged(newConfig: Configuration) {
            _events.tryEmit(ShellEvent.ConfigurationUpdated(newConfig))
        }

        override fun onLowMemory() {
            publishMemorySnapshot(ComponentCallbacks2.TRIM_MEMORY_COMPLETE, "LOW_MEMORY")
        }

        override fun onTrimMemory(level: Int) {
            val name = when (level) {
                ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE -> "RUNNING_MODERATE"
                ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> "RUNNING_LOW"
                ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL -> "RUNNING_CRITICAL"
                ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN -> "UI_HIDDEN"
                ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> "BACKGROUND"
                ComponentCallbacks2.TRIM_MEMORY_MODERATE -> "MODERATE"
                ComponentCallbacks2.TRIM_MEMORY_COMPLETE -> "COMPLETE"
                else -> "LEVEL_$level"
            }
            publishMemorySnapshot(level, name)
        }
    }

    fun onCreate(activity: Activity) {
        activeActivity = activity
        activeWindow = activity.window
        inMultiWindow = activity.isInMultiWindowMode

        val currentPolicy = policy.value
        activity.requestedOrientation = currentPolicy.orientationLock.toActivityInfoOrientation()
        systemBars.attachInsetListener(activity.window.decorView)
        systemBars.applyBarsPolicy(activity, currentPolicy, wallpaperHints.value)
        refreshRate.registerSystemListeners()
        refreshRate.applyPolicy(activity, currentPolicy)
        wallpaperBridge.startObservingColors()
        context.registerComponentCallbacks(memoryCallbacks)

        val s = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope = s
        colorSyncJob = s.launch {
            wallpaperHints.collect { hints ->
                val act = activeActivity ?: return@collect
                systemBars.applyBarsPolicy(act, policy.value, hints)
            }
        }
    }

    fun onStart() {
        refreshRate.startTelemetry()
    }

    fun onWindowFocusChanged(hasFocus: Boolean) {
        if (hasFocus) {
            val act = activeActivity ?: return
            systemBars.applyBarsPolicy(act, policy.value, wallpaperHints.value)
        }
    }

    fun onStop() {
        refreshRate.stopTelemetry()
    }

    fun onDestroy() {
        colorSyncJob?.cancel()
        scope?.cancel()
        scope = null
        wallpaperBridge.stopObservingColors()
        refreshRate.unregisterSystemListeners()
        runCatching { context.unregisterComponentCallbacks(memoryCallbacks) }
        activeActivity = null
        activeWindow = null
    }

    fun onNewIntent(intent: Intent?) {
        if (intent?.hasCategory(Intent.CATEGORY_HOME) == true) {
            _events.tryEmit(ShellEvent.HomeIntentReentered)
        }
    }

    fun onMultiWindowModeChanged(isInMultiWindowMode: Boolean) {
        inMultiWindow = isInMultiWindowMode
        _events.tryEmit(ShellEvent.MultiWindowChanged(isInMultiWindowMode))
    }

    fun updatePolicy(transform: (ShellPolicy) -> ShellPolicy): ShellPolicy {
        val next = policyStore.update(transform)
        val act = activeActivity
        if (act != null) {
            act.requestedOrientation = next.orientationLock.toActivityInfoOrientation()
            systemBars.applyBarsPolicy(act, next, wallpaperHints.value)
            refreshRate.applyPolicy(act, next)
        }
        return next
    }

    fun recordFirstFrameDrawn(): Long {
        val existing = coldStartMs
        if (existing != null) return existing
        val elapsed = (System.nanoTime() - coldStartNano) / 1_000_000L
        coldStartMs = elapsed
        return elapsed
    }

    fun onWorkspaceScrolled(pageIndex: Int, pageOffset: Float, pageCount: Int) {
        val p = policy.value
        wallpaperBridge.setWorkspaceScroll(
            windowToken = activeWindow?.decorView?.windowToken,
            pageIndex = pageIndex,
            pageOffset = pageOffset,
            pageCount = pageCount,
            strength = p.wallpaperParallaxStrength,
            smoothing = p.wallpaperOffsetSmoothing
        )
    }

    fun onOverlayZoomChanged(zoomFraction: Float) {
        wallpaperBridge.setOverlayZoom(
            windowToken = activeWindow?.decorView?.windowToken,
            zoomFraction = zoomFraction,
            enabled = policy.value.wallpaperZoomOnOverlay
        )
    }

    fun onWallpaperTouch(event: MotionEvent) {
        wallpaperBridge.forwardTouchEvent(
            windowToken = activeWindow?.decorView?.windowToken,
            event = event,
            enabled = policy.value.forwardWallpaperTouches
        )
    }

    fun triggerQuickStartReset() {
        val defaults = policyStore.reset()
        val act = activeActivity
        if (act != null) {
            act.requestedOrientation = defaults.orientationLock.toActivityInfoOrientation()
            systemBars.applyBarsPolicy(act, defaults, wallpaperHints.value)
            refreshRate.applyPolicy(act, defaults)
        }
        _events.tryEmit(ShellEvent.QuickStartRequested)
    }

    fun buildDiagnostics(): ShellDiagnosticsReport = ShellDiagnosticsReport(
        coldStartMs = coldStartMs,
        isDefaultHome = DefaultHomeHelper.isDefaultHome(context),
        isMultiWindow = inMultiWindow,
        policy = policy.value,
        insets = insets.value,
        frameReport = frameReport.value,
        wallpaperHints = wallpaperHints.value,
        lastMemorySnapshot = lastMemorySnapshot
    )

    private fun publishMemorySnapshot(level: Int, name: String) {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val snap = MemoryPressureSnapshot(
            level = level,
            levelName = name,
            availMemMb = info.availMem / (1024L * 1024L),
            totalMemMb = info.totalMem / (1024L * 1024L),
            lowMemory = info.lowMemory
        )
        lastMemorySnapshot = snap
        _events.tryEmit(ShellEvent.MemoryTrimmed(snap))
    }
}

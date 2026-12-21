package com.apex.primehome.shell

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.content.Context
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Choreographer
import android.view.MotionEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class WallpaperBridge(private val context: Context) {

    private val wallpaperManager: WallpaperManager? =
        runCatching { WallpaperManager.getInstance(context) }.getOrNull()
    private val mainHandler = Handler(Looper.getMainLooper())

    private var activeToken: IBinder? = null
    private var currentX = 0.5f
    private var targetX = 0.5f
    private var currentY = 0.5f
    private var targetY = 0.5f
    private var currentZoom = 0f
    private var targetZoom = 0f
    private var smoothingAlpha = 0.22f
    private var lastPageCount = -1
    private var choreographerActive = false

    private val _offsets = MutableStateFlow(0.5f to 0.5f)
    val offsets: StateFlow<Pair<Float, Float>> = _offsets.asStateFlow()

    private val _themeHints = MutableStateFlow(readCurrentColors())
    val themeHints: StateFlow<WallpaperThemeHints> = _themeHints.asStateFlow()

    private val colorsListener = WallpaperManager.OnColorsChangedListener { colors, which ->
        if (which and WallpaperManager.FLAG_SYSTEM != 0 && colors != null) {
            _themeHints.value = mapColors(colors)
        }
    }

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            choreographerActive = false
            currentX = WallpaperMath.stepToward(currentX, targetX, smoothingAlpha)
            currentY = WallpaperMath.stepToward(currentY, targetY, smoothingAlpha)
            currentZoom = WallpaperMath.stepToward(currentZoom, targetZoom, smoothingAlpha)
            pushState()

            val settled = WallpaperMath.isSettled(currentX, targetX) &&
                WallpaperMath.isSettled(currentY, targetY) &&
                WallpaperMath.isSettled(currentZoom, targetZoom)

            if (!settled) {
                scheduleNextFrame()
            }
        }
    }

    fun startObservingColors() {
        _themeHints.value = readCurrentColors()
        runCatching { wallpaperManager?.addOnColorsChangedListener(colorsListener, mainHandler) }
    }

    fun stopObservingColors() {
        runCatching { wallpaperManager?.removeOnColorsChangedListener(colorsListener) }
        stopSmoothing()
    }

    fun setWorkspaceScroll(
        windowToken: IBinder?,
        pageIndex: Int,
        pageOffset: Float,
        pageCount: Int,
        strength: Float,
        smoothing: Float
    ) {
        activeToken = windowToken
        smoothingAlpha = smoothing.coerceIn(0.05f, 1f)
        if (pageCount != lastPageCount) {
            lastPageCount = pageCount
            runCatching {
                wallpaperManager?.setWallpaperOffsetSteps(WallpaperMath.computeStepX(pageCount), 1f)
            }
        }
        targetX = WallpaperMath.computeTargetOffsetX(pageIndex, pageOffset, pageCount, strength)
        if (smoothingAlpha >= 0.99f) {
            currentX = targetX
            pushState()
        } else {
            scheduleNextFrame()
        }
    }

    fun setOverlayZoom(windowToken: IBinder?, zoomFraction: Float, enabled: Boolean) {
        if (!enabled) return
        activeToken = windowToken
        targetZoom = WallpaperMath.clampZoom(zoomFraction)
        scheduleNextFrame()
    }

    fun forwardTouchEvent(windowToken: IBinder?, event: MotionEvent, enabled: Boolean) {
        if (!enabled || windowToken == null) return
        val wm = wallpaperManager ?: return
        val command = when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> WallpaperManager.COMMAND_TAP
            MotionEvent.ACTION_UP -> WallpaperManager.COMMAND_DROP
            else -> return
        }
        runCatching {
            wm.sendWallpaperCommand(windowToken, command, event.x.toInt(), event.y.toInt(), 0, null)
        }
    }

    private fun scheduleNextFrame() {
        if (choreographerActive) return
        choreographerActive = true
        Choreographer.getInstance().postFrameCallback(frameCallback)
    }

    private fun stopSmoothing() {
        if (choreographerActive) {
            Choreographer.getInstance().removeFrameCallback(frameCallback)
            choreographerActive = false
        }
    }

    private fun pushState() {
        _offsets.value = currentX to currentY
        val token = activeToken ?: return
        val wm = wallpaperManager ?: return
        runCatching { wm.setWallpaperOffsets(token, currentX, currentY) }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching { wm.setWallpaperZoomOut(token, currentZoom) }
        }
    }

    private fun readCurrentColors(): WallpaperThemeHints {
        val colors = runCatching {
            wallpaperManager?.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
        }.getOrNull() ?: return WallpaperThemeHints()
        return mapColors(colors)
    }

    private fun mapColors(colors: WallpaperColors): WallpaperThemeHints {
        val hints = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) colors.colorHints else 0
        val darkText = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (hints and WallpaperColors.HINT_SUPPORTS_DARK_TEXT) != 0
        } else false
        val darkTheme = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            (hints and WallpaperColors.HINT_SUPPORTS_DARK_THEME) != 0
        } else true

        return WallpaperThemeHints(
            primaryColorArgb = colors.primaryColor.toArgb(),
            secondaryColorArgb = colors.secondaryColor?.toArgb(),
            tertiaryColorArgb = colors.tertiaryColor?.toArgb(),
            supportsDarkText = darkText,
            supportsDarkTheme = darkTheme
        )
    }
}

package com.apex.primehome.shell

import android.content.pm.ActivityInfo

enum class OrientationLockMode {
    SENSOR,
    PORTRAIT,
    LANDSCAPE,
    REVERSE_PORTRAIT,
    SYSTEM_DEFAULT;

    fun toActivityInfoOrientation(): Int = when (this) {
        SENSOR -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
        PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        REVERSE_PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT
        SYSTEM_DEFAULT -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
    }
}

enum class StatusBarMode {
    AUTO_WALLPAPER_CONTRAST,
    TRANSPARENT_VISIBLE,
    IMMERSIVE_HIDDEN,
    LIGHT_ICONS,
    DARK_ICONS
}

enum class NavigationBarMode {
    AUTO_WALLPAPER_CONTRAST,
    GESTURE_TRANSPARENT,
    HIDDEN_STICKY,
    TRANSLUCENT
}

enum class CutoutPolicy {
    SHORT_EDGES,
    ALWAYS_EXTEND,
    NEVER_EXTEND
}

enum class ThermalState {
    NONE,
    LIGHT,
    MODERATE,
    SEVERE,
    CRITICAL,
    EMERGENCY,
    SHUTDOWN
}

data class ShellInsets(
    val left: Int = 0,
    val top: Int = 0,
    val right: Int = 0,
    val bottom: Int = 0,
    val cutoutTop: Int = 0,
    val cutoutBottom: Int = 0,
    val cutoutLeft: Int = 0,
    val cutoutRight: Int = 0,
    val imeBottom: Int = 0,
    val isImeVisible: Boolean = false,
    val gestureLeft: Int = 0,
    val gestureRight: Int = 0
)

data class WallpaperThemeHints(
    val primaryColorArgb: Int = 0xFF1E1E1E.toInt(),
    val secondaryColorArgb: Int? = null,
    val tertiaryColorArgb: Int? = null,
    val supportsDarkText: Boolean = false,
    val supportsDarkTheme: Boolean = true
)

data class ShellPolicy(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val orientationLock: OrientationLockMode = OrientationLockMode.SYSTEM_DEFAULT,
    val statusBarMode: StatusBarMode = StatusBarMode.AUTO_WALLPAPER_CONTRAST,
    val navigationBarMode: NavigationBarMode = NavigationBarMode.AUTO_WALLPAPER_CONTRAST,
    val cutoutPolicy: CutoutPolicy = CutoutPolicy.SHORT_EDGES,
    val targetRefreshRateHz: Float = 120f,
    val preferHighestRefreshRate: Boolean = true,
    val thermalAdaptiveRefreshRate: Boolean = true,
    val wallpaperParallaxStrength: Float = 1.0f,
    val wallpaperOffsetSmoothing: Float = 0.22f,
    val wallpaperZoomOnOverlay: Boolean = true,
    val forwardWallpaperTouches: Boolean = true,
    val showFramePacingHud: Boolean = false,
    val blockBackOnHome: Boolean = true
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 2
    }
}

data class FramePacingReport(
    val activeRefreshRateHz: Float = 60f,
    val supportedRefreshRatesHz: List<Float> = listOf(60f),
    val thermalState: ThermalState = ThermalState.NONE,
    val avgFrameTimeMs: Double = 16.6,
    val p95FrameTimeMs: Double = 16.6,
    val p99FrameTimeMs: Double = 16.6,
    val worstFrameTimeMs: Double = 16.6,
    val jankyFrames: Int = 0,
    val totalSamples: Int = 0
) {
    val jankPercent: Double
        get() = if (totalSamples == 0) 0.0 else (jankyFrames.toDouble() / totalSamples.toDouble()) * 100.0
}

data class MemoryPressureSnapshot(
    val level: Int,
    val levelName: String,
    val availMemMb: Long,
    val totalMemMb: Long,
    val lowMemory: Boolean,
    val timestampMs: Long = System.currentTimeMillis()
)

data class ShellDiagnosticsReport(
    val coldStartMs: Long?,
    val isDefaultHome: Boolean,
    val isMultiWindow: Boolean,
    val policy: ShellPolicy,
    val insets: ShellInsets,
    val frameReport: FramePacingReport,
    val wallpaperHints: WallpaperThemeHints,
    val lastMemorySnapshot: MemoryPressureSnapshot?
)

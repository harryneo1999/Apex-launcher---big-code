package com.apex.primehome.shell

import org.junit.Assert.assertEquals
import org.junit.Test

class ShellPolicyCodecTest {

    @Test
    fun `round-trips full ShellPolicy cleanly`() {
        val original = ShellPolicy(
            orientationLock = OrientationLockMode.PORTRAIT,
            statusBarMode = StatusBarMode.DARK_ICONS,
            navigationBarMode = NavigationBarMode.HIDDEN_STICKY,
            cutoutPolicy = CutoutPolicy.ALWAYS_EXTEND,
            targetRefreshRateHz = 144f,
            preferHighestRefreshRate = false,
            thermalAdaptiveRefreshRate = false,
            wallpaperParallaxStrength = 1.4f,
            wallpaperOffsetSmoothing = 0.35f,
            wallpaperZoomOnOverlay = false,
            forwardWallpaperTouches = false,
            showFramePacingHud = true,
            blockBackOnHome = false
        )
        val decoded = ShellPolicyCodec.fromMap(ShellPolicyCodec.toMap(original))
        assertEquals(original, decoded)
    }

    @Test
    fun `recovers gracefully from corrupted or unknown enum values`() {
        val corrupted = mapOf(
            "orientationLock" to "INVALID_ENUM",
            "targetRefreshRateHz" to "9999",
            "wallpaperParallaxStrength" to "-50",
            "showFramePacingHud" to "not_a_bool"
        )
        val decoded = ShellPolicyCodec.fromMap(corrupted)
        assertEquals(OrientationLockMode.SYSTEM_DEFAULT, decoded.orientationLock)
        assertEquals(240f, decoded.targetRefreshRateHz, 0.01f)
        assertEquals(0f, decoded.wallpaperParallaxStrength, 0.01f)
        assertEquals(false, decoded.showFramePacingHud)
    }
}

package com.apex.primehome.shell

import android.app.Activity
import android.os.Build
import android.view.View
import android.view.WindowManager
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SystemBarsController {

    private val _insets = MutableStateFlow(ShellInsets())
    val insets: StateFlow<ShellInsets> = _insets.asStateFlow()

    fun attachInsetListener(rootView: View) {
        ViewCompat.setOnApplyWindowInsetsListener(rootView) { _, windowInsets ->
            val sysBars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime())
            val gestures = windowInsets.getInsets(WindowInsetsCompat.Type.mandatorySystemGestures())
            val cutout = windowInsets.displayCutout
            _insets.value = ShellInsets(
                left = sysBars.left,
                top = sysBars.top,
                right = sysBars.right,
                bottom = sysBars.bottom,
                cutoutTop = cutout?.safeInsetTop ?: 0,
                cutoutBottom = cutout?.safeInsetBottom ?: 0,
                cutoutLeft = cutout?.safeInsetLeft ?: 0,
                cutoutRight = cutout?.safeInsetRight ?: 0,
                imeBottom = ime.bottom,
                isImeVisible = windowInsets.isVisible(WindowInsetsCompat.Type.ime()),
                gestureLeft = gestures.left,
                gestureRight = gestures.right
            )
            windowInsets
        }
        ViewCompat.requestApplyInsets(rootView)
    }

    fun applyBarsPolicy(activity: Activity, policy: ShellPolicy, wallpaperHints: WallpaperThemeHints) {
        val window = activity.window
        WindowCompat.setDecorFitsSystemWindows(window, false)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode = when (policy.cutoutPolicy) {
                CutoutPolicy.SHORT_EDGES -> WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                CutoutPolicy.ALWAYS_EXTEND -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                } else {
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
                CutoutPolicy.NEVER_EXTEND -> WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER
            }
        }

        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        when (policy.statusBarMode) {
            StatusBarMode.AUTO_WALLPAPER_CONTRAST -> {
                controller.show(WindowInsetsCompat.Type.statusBars())
                controller.isAppearanceLightStatusBars = wallpaperHints.supportsDarkText
            }
            StatusBarMode.TRANSPARENT_VISIBLE -> {
                controller.show(WindowInsetsCompat.Type.statusBars())
            }
            StatusBarMode.IMMERSIVE_HIDDEN -> {
                controller.hide(WindowInsetsCompat.Type.statusBars())
            }
            StatusBarMode.LIGHT_ICONS -> {
                controller.show(WindowInsetsCompat.Type.statusBars())
                controller.isAppearanceLightStatusBars = false
            }
            StatusBarMode.DARK_ICONS -> {
                controller.show(WindowInsetsCompat.Type.statusBars())
                controller.isAppearanceLightStatusBars = true
            }
        }

        when (policy.navigationBarMode) {
            NavigationBarMode.AUTO_WALLPAPER_CONTRAST -> {
                controller.show(WindowInsetsCompat.Type.navigationBars())
                controller.isAppearanceLightNavigationBars = wallpaperHints.supportsDarkText
                controller.isNavigationBarContrastEnforced = false
            }
            NavigationBarMode.GESTURE_TRANSPARENT -> {
                controller.show(WindowInsetsCompat.Type.navigationBars())
                controller.isNavigationBarContrastEnforced = false
            }
            NavigationBarMode.HIDDEN_STICKY -> {
                controller.hide(WindowInsetsCompat.Type.navigationBars())
            }
            NavigationBarMode.TRANSLUCENT -> {
                controller.show(WindowInsetsCompat.Type.navigationBars())
                controller.isNavigationBarContrastEnforced = true
            }
        }
    }
}

package com.apex.primehome.integration

enum class GestureTrigger {
    SWIPE_UP,
    SWIPE_DOWN,
    SWIPE_LEFT,
    SWIPE_RIGHT,
    DOUBLE_TAP,
    TWO_FINGER_SWIPE_UP,
    TWO_FINGER_SWIPE_DOWN,
    PINCH_IN,
    PINCH_OUT,
    DOCK_SWIPE_UP
}

sealed interface GestureAction {
    data object None : GestureAction
    data object OpenDrawer : GestureAction
    data object OpenSearch : GestureAction
    data object ExpandNotifications : GestureAction
    data object ExpandQuickSettings : GestureAction
    data object LockScreen : GestureAction
    data class LaunchComponent(val componentKey: String) : GestureAction
    data class OpenFolder(val folderId: String) : GestureAction
    data class TriggerShortcut(val packageName: String, val shortcutId: String) : GestureAction
}

data class GestureBinding(
    val trigger: GestureTrigger,
    val action: GestureAction,
    val enabled: Boolean = true
)

data class EdgeExclusionInsets(
    val leftPx: Int = 0,
    val rightPx: Int = 0,
    val topPx: Int = 0,
    val bottomPx: Int = 0
) {
    fun isExcluded(x: Float, y: Float, width: Int, height: Int): Boolean {
        if (x < leftPx || (width > 0 && x > width - rightPx)) return true
        if (y < topPx || (height > 0 && y > height - bottomPx)) return true
        return false
    }
}

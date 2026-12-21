package com.apex.primehome.widgets

enum class WidgetResizeMode {
    NONE,
    HORIZONTAL,
    VERTICAL,
    BOTH
}

enum class WidgetHostLifecycleState {
    IDLE,
    LISTENING,
    PAUSED,
    STOPPED
}

enum class WidgetResizeHandle {
    LEFT,
    RIGHT,
    TOP,
    BOTTOM,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT
}

enum class WidgetBindOutcome {
    ALREADY_BOUND,
    BOUND_DIRECTLY,
    NEEDS_PERMISSION_INTENT,
    NEEDS_CONFIGURE_INTENT,
    FAILED
}

data class WidgetPolicyConfig(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val defaultPaddingDp: Float = 0f,
    val allowOverlap: Boolean = false,
    val pauseUpdatesWhenOffscreen: Boolean = true,
    val autoPruneOrphanIds: Boolean = true,
    val maxWidgetsPerPage: Int = 8,
    val lockWidgets: Boolean = false
) {
    init {
        require(maxWidgetsPerPage in 1..24) { "maxWidgetsPerPage must be in 1..24" }
    }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

data class WidgetProviderMeta(
    val providerComponent: String,
    val label: String,
    val packageName: String = providerComponent.substringBefore('/'),
    val minWidthDp: Int,
    val minHeightDp: Int,
    val targetCellWidth: Int = 1,
    val targetCellHeight: Int = 1,
    val resizeMode: WidgetResizeMode = WidgetResizeMode.BOTH,
    val supportsReconfigure: Boolean = false,
    val configureActivityComponent: String? = null
)

data class HostedWidgetRecord(
    val instanceId: String,
    val appWidgetId: Int,
    val providerComponent: String,
    val pageId: String,
    val cellX: Int,
    val cellY: Int,
    val spanX: Int,
    val spanY: Int,
    val paddingDp: Float = 0f,
    val resizeMode: WidgetResizeMode = WidgetResizeMode.BOTH,
    val locked: Boolean = false,
    val pendingReconfigure: Boolean = false
)

data class WidgetResizeProposal(
    val instanceId: String,
    val handle: WidgetResizeHandle,
    val cellX: Int,
    val cellY: Int,
    val spanX: Int,
    val spanY: Int,
    val valid: Boolean,
    val reason: String? = null
)

data class WidgetSizeMetrics(
    val minWidthDp: Int,
    val minHeightDp: Int,
    val maxWidthDp: Int,
    val maxHeightDp: Int
)

data class WidgetBindPlan(
    val outcome: WidgetBindOutcome,
    val appWidgetId: Int,
    val providerComponent: String,
    val configureActivityComponent: String? = null
)

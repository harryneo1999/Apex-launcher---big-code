package com.apex.primehome.integration

data class WidgetPlacement(
    val appWidgetId: Int,
    val providerPackage: String,
    val providerClass: String,
    val pageIndex: Int,
    val column: Int,
    val row: Int,
    val spanX: Int,
    val spanY: Int
) {
    init {
        require(appWidgetId > 0) { "appWidgetId must be positive" }
        require(spanX >= 1 && spanY >= 1) { "spans must be >= 1" }
    }
}

data class GridBounds(
    val columns: Int,
    val rows: Int
) {
    init {
        require(columns in 2..12 && rows in 2..12) { "grid bounds out of range" }
    }
}

data class OccupiedRect(
    val pageIndex: Int,
    val column: Int,
    val row: Int,
    val spanX: Int,
    val spanY: Int
)

data class WidgetResizeConstraints(
    val minSpanX: Int = 1,
    val minSpanY: Int = 1,
    val maxSpanX: Int = 12,
    val maxSpanY: Int = 12,
    val resizeHorizontal: Boolean = true,
    val resizeVertical: Boolean = true
)

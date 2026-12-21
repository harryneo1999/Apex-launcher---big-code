package com.apex.primehome.desktop

enum class ScrollEffect {
    SIMPLE,
    CUBE_IN,
    CUBE_OUT,
    CARD_STACK,
    ACCORDION,
    REVOLVE,
    ZOOM_OUT,
    DEPTH
}

enum class PageIndicatorStyle {
    DOTS,
    LINE,
    PILL,
    NONE
}

enum class DesktopItemType {
    APP,
    SHORTCUT,
    FOLDER,
    WIDGET
}

enum class ResizeHandle {
    LEFT,
    RIGHT,
    TOP,
    BOTTOM,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT
}

data class GridConfig(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val columns: Int = 5,
    val rows: Int = 6,
    val subgridEnabled: Boolean = true,
    val horizontalPaddingDp: Float = 8f,
    val verticalPaddingDp: Float = 8f,
    val cellGapDp: Float = 4f,
    val allowWidgetOverlap: Boolean = false,
    val lockDesktop: Boolean = false,
    val infiniteScroll: Boolean = true,
    val scrollEffect: ScrollEffect = ScrollEffect.SIMPLE,
    val pageIndicatorStyle: PageIndicatorStyle = PageIndicatorStyle.DOTS,
    val homePageIndex: Int = 0
) {
    init {
        require(columns in 2..12) { "columns must be in 2..12" }
        require(rows in 2..16) { "rows must be in 2..16" }
    }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

data class CellSpec(
    val cellX: Int,
    val cellY: Int,
    val spanX: Int = 1,
    val spanY: Int = 1,
    val subgridHalfX: Boolean = false,
    val subgridHalfY: Boolean = false
) {
    val unitX: Int get() = cellX * 2 + if (subgridHalfX) 1 else 0
    val unitY: Int get() = cellY * 2 + if (subgridHalfY) 1 else 0
    val unitSpanX: Int get() = spanX.coerceAtLeast(1) * 2
    val unitSpanY: Int get() = spanY.coerceAtLeast(1) * 2

    fun intersects(other: CellSpec): Boolean {
        val ax1 = unitX
        val ay1 = unitY
        val ax2 = ax1 + unitSpanX
        val ay2 = ay1 + unitSpanY

        val bx1 = other.unitX
        val by1 = other.unitY
        val bx2 = bx1 + other.unitSpanX
        val by2 = by1 + other.unitSpanY

        return ax1 < bx2 && ax2 > bx1 && ay1 < by2 && ay2 > by1
    }
}

data class DesktopItem(
    val id: String,
    val type: DesktopItemType,
    val pageId: String,
    val cell: CellSpec,
    val zOrder: Int = 0,
    val label: String = "",
    val componentName: String? = null,
    val appWidgetId: Int = -1,
    val folderId: String? = null,
    val locked: Boolean = false
)

data class DesktopPage(
    val id: String,
    val orderIndex: Int,
    val isHome: Boolean = false
)

data class DesktopSnapshot(
    val config: GridConfig = GridConfig(),
    val pages: List<DesktopPage> = listOf(DesktopPage(id = "page_0", orderIndex = 0, isHome = true)),
    val items: List<DesktopItem> = emptyList()
)

enum class DropPreviewStatus {
    VALID,
    FOLDER_MERGE,
    PUSH_REORDER,
    BLOCKED
}

data class DropPreview(
    val pageId: String,
    val targetCell: CellSpec,
    val status: DropPreviewStatus,
    val mergeTargetItemId: String? = null
)

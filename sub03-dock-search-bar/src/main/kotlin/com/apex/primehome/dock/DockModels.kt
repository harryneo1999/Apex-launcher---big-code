package com.apex.primehome.dock

enum class DockBackgroundShape {
    NONE,
    ROUNDED_RECT,
    PILL,
    FULL_WIDTH_BAR
}

enum class SearchBarPlacement {
    HIDDEN,
    ABOVE_DOCK,
    BELOW_DOCK,
    TOP_OVERLAY
}

enum class SearchProviderType {
    APP,
    CONTACT,
    SHORTCUT,
    MICRO_MATH,
    MICRO_CONVERSION,
    WEB_SUGGESTION
}

data class DockConfig(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val columns: Int = 5,
    val pageCount: Int = 1,
    val showLabels: Boolean = false,
    val backgroundShape: DockBackgroundShape = DockBackgroundShape.PILL,
    val backgroundAlpha: Float = 0.72f,
    val blurRadiusDp: Float = 16f,
    val horizontalPaddingDp: Float = 12f,
    val verticalPaddingDp: Float = 8f,
    val cornerRadiusDp: Float = 28f,
    val searchBarPlacement: SearchBarPlacement = SearchBarPlacement.ABOVE_DOCK,
    val searchCornerRadiusDp: Float = 24f,
    val showMicroResults: Boolean = true,
    val showVoiceButton: Boolean = true,
    val showLensButton: Boolean = false,
    val lockDock: Boolean = false
) {
    init {
        require(columns in 3..9) { "columns must be in 3..9" }
        require(pageCount in 1..5) { "pageCount must be in 1..5" }
    }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

data class DockItem(
    val id: String,
    val pageIndex: Int,
    val slotIndex: Int,
    val label: String,
    val componentName: String? = null,
    val uri: String? = null,
    val isFolder: Boolean = false,
    val folderId: String? = null,
    val locked: Boolean = false
)

data class DockSnapshot(
    val config: DockConfig = DockConfig(),
    val activePage: Int = 0,
    val items: List<DockItem> = emptyList()
)

data class SearchIndexEntry(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val keywords: List<String> = emptyList(),
    val providerType: SearchProviderType = SearchProviderType.APP,
    val targetUri: String = "",
    val componentName: String? = null,
    val launchCount: Int = 0,
    val lastLaunchedMs: Long = 0L,
    val pinned: Boolean = false
)

data class SearchResult(
    val entry: SearchIndexEntry,
    val score: Double,
    val inlineAnswer: String? = null
)

package com.apex.primehome.drawer

enum class DrawerSortMode {
    ALPHABETICAL,
    MOST_USED,
    RECENTLY_INSTALLED,
    RECENTLY_LAUNCHED
}

enum class DrawerBackgroundStyle {
    SOLID_DARK,
    BLUR_SCRIM,
    TRANSLUCENT_CARD
}

enum class AppCategory {
    COMMUNICATION,
    MEDIA,
    PRODUCTIVITY,
    FINANCE,
    NAVIGATION,
    GAMES,
    SYSTEM,
    OTHER
}

data class DrawerPolicyConfig(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val columns: Int = 4,
    val sortMode: DrawerSortMode = DrawerSortMode.ALPHABETICAL,
    val backgroundStyle: DrawerBackgroundStyle = DrawerBackgroundStyle.BLUR_SCRIM,
    val backgroundAlpha: Float = 0.90f,
    val showSearchBar: Boolean = true,
    val showCategoryTabs: Boolean = true,
    val showWorkTab: Boolean = true,
    val showLabels: Boolean = true,
    val lockDrawerLayout: Boolean = false
) {
    init {
        require(columns in 3..8) { "columns must be in 3..8" }
    }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

data class DrawerAppEntry(
    val packageName: String,
    val className: String,
    val label: String,
    val category: AppCategory = AppCategory.OTHER,
    val isWorkProfile: Boolean = false,
    val hidden: Boolean = false,
    val launchCount: Int = 0,
    val lastLaunchedMs: Long = 0L,
    val installedAtMs: Long = 0L,
    val customTabId: String? = null
) {
    val componentKey: String get() = "$packageName/$className"
}

data class DrawerTabSpec(
    val id: String,
    val title: String,
    val categoryFilter: AppCategory? = null,
    val workOnly: Boolean = false,
    val recentOnly: Boolean = false,
    val customTabId: String? = null,
    val orderIndex: Int = 0
)

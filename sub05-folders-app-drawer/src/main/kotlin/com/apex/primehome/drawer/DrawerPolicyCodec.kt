package com.apex.primehome.drawer

object DrawerPolicyCodec {

    fun toMap(config: DrawerPolicyConfig): Map<String, String> = linkedMapOf(
        "schemaVersion" to config.schemaVersion.toString(),
        "columns" to config.columns.toString(),
        "sortMode" to config.sortMode.name,
        "backgroundStyle" to config.backgroundStyle.name,
        "backgroundAlpha" to config.backgroundAlpha.toString(),
        "showSearchBar" to config.showSearchBar.toString(),
        "showCategoryTabs" to config.showCategoryTabs.toString(),
        "showWorkTab" to config.showWorkTab.toString(),
        "showLabels" to config.showLabels.toString(),
        "lockDrawerLayout" to config.lockDrawerLayout.toString()
    )

    fun fromMap(map: Map<String, String>): DrawerPolicyConfig {
        val d = DrawerPolicyConfig()
        return DrawerPolicyConfig(
            schemaVersion = DrawerPolicyConfig.CURRENT_SCHEMA_VERSION,
            columns = map["columns"]?.toIntOrNull()?.coerceIn(3, 8) ?: d.columns,
            sortMode = parseEnum(map["sortMode"], d.sortMode),
            backgroundStyle = parseEnum(map["backgroundStyle"], d.backgroundStyle),
            backgroundAlpha = map["backgroundAlpha"]?.toFloatOrNull()?.coerceIn(0f, 1f) ?: d.backgroundAlpha,
            showSearchBar = map["showSearchBar"]?.toBooleanStrictOrNull() ?: d.showSearchBar,
            showCategoryTabs = map["showCategoryTabs"]?.toBooleanStrictOrNull() ?: d.showCategoryTabs,
            showWorkTab = map["showWorkTab"]?.toBooleanStrictOrNull() ?: d.showWorkTab,
            showLabels = map["showLabels"]?.toBooleanStrictOrNull() ?: d.showLabels,
            lockDrawerLayout = map["lockDrawerLayout"]?.toBooleanStrictOrNull() ?: d.lockDrawerLayout
        )
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T =
        raw?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: fallback
}

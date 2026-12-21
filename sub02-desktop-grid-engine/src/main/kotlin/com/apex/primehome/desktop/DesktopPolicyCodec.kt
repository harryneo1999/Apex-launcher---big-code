package com.apex.primehome.desktop

object DesktopPolicyCodec {

    fun toMap(config: GridConfig): Map<String, String> = linkedMapOf(
        "schemaVersion" to config.schemaVersion.toString(),
        "columns" to config.columns.toString(),
        "rows" to config.rows.toString(),
        "subgridEnabled" to config.subgridEnabled.toString(),
        "horizontalPaddingDp" to config.horizontalPaddingDp.toString(),
        "verticalPaddingDp" to config.verticalPaddingDp.toString(),
        "cellGapDp" to config.cellGapDp.toString(),
        "allowWidgetOverlap" to config.allowWidgetOverlap.toString(),
        "lockDesktop" to config.lockDesktop.toString(),
        "infiniteScroll" to config.infiniteScroll.toString(),
        "scrollEffect" to config.scrollEffect.name,
        "pageIndicatorStyle" to config.pageIndicatorStyle.name,
        "homePageIndex" to config.homePageIndex.toString()
    )

    fun fromMap(map: Map<String, String>): GridConfig {
        val d = GridConfig()
        return GridConfig(
            schemaVersion = GridConfig.CURRENT_SCHEMA_VERSION,
            columns = map["columns"]?.toIntOrNull()?.coerceIn(2, 12) ?: d.columns,
            rows = map["rows"]?.toIntOrNull()?.coerceIn(2, 16) ?: d.rows,
            subgridEnabled = map["subgridEnabled"]?.toBooleanStrictOrNull() ?: d.subgridEnabled,
            horizontalPaddingDp = map["horizontalPaddingDp"]?.toFloatOrNull()?.coerceIn(0f, 48f) ?: d.horizontalPaddingDp,
            verticalPaddingDp = map["verticalPaddingDp"]?.toFloatOrNull()?.coerceIn(0f, 48f) ?: d.verticalPaddingDp,
            cellGapDp = map["cellGapDp"]?.toFloatOrNull()?.coerceIn(0f, 24f) ?: d.cellGapDp,
            allowWidgetOverlap = map["allowWidgetOverlap"]?.toBooleanStrictOrNull() ?: d.allowWidgetOverlap,
            lockDesktop = map["lockDesktop"]?.toBooleanStrictOrNull() ?: d.lockDesktop,
            infiniteScroll = map["infiniteScroll"]?.toBooleanStrictOrNull() ?: d.infiniteScroll,
            scrollEffect = parseEnum(map["scrollEffect"], d.scrollEffect),
            pageIndicatorStyle = parseEnum(map["pageIndicatorStyle"], d.pageIndicatorStyle),
            homePageIndex = map["homePageIndex"]?.toIntOrNull()?.coerceAtLeast(0) ?: d.homePageIndex
        )
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T =
        raw?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: fallback
}

package com.apex.primehome.dock

object DockPolicyCodec {

    fun toMap(config: DockConfig): Map<String, String> = linkedMapOf(
        "schemaVersion" to config.schemaVersion.toString(),
        "columns" to config.columns.toString(),
        "pageCount" to config.pageCount.toString(),
        "showLabels" to config.showLabels.toString(),
        "backgroundShape" to config.backgroundShape.name,
        "backgroundAlpha" to config.backgroundAlpha.toString(),
        "blurRadiusDp" to config.blurRadiusDp.toString(),
        "horizontalPaddingDp" to config.horizontalPaddingDp.toString(),
        "verticalPaddingDp" to config.verticalPaddingDp.toString(),
        "cornerRadiusDp" to config.cornerRadiusDp.toString(),
        "searchBarPlacement" to config.searchBarPlacement.name,
        "searchCornerRadiusDp" to config.searchCornerRadiusDp.toString(),
        "showMicroResults" to config.showMicroResults.toString(),
        "showVoiceButton" to config.showVoiceButton.toString(),
        "showLensButton" to config.showLensButton.toString(),
        "lockDock" to config.lockDock.toString()
    )

    fun fromMap(map: Map<String, String>): DockConfig {
        val d = DockConfig()
        return DockConfig(
            schemaVersion = DockConfig.CURRENT_SCHEMA_VERSION,
            columns = map["columns"]?.toIntOrNull()?.coerceIn(3, 9) ?: d.columns,
            pageCount = map["pageCount"]?.toIntOrNull()?.coerceIn(1, 5) ?: d.pageCount,
            showLabels = map["showLabels"]?.toBooleanStrictOrNull() ?: d.showLabels,
            backgroundShape = parseEnum(map["backgroundShape"], d.backgroundShape),
            backgroundAlpha = map["backgroundAlpha"]?.toFloatOrNull()?.coerceIn(0f, 1f) ?: d.backgroundAlpha,
            blurRadiusDp = map["blurRadiusDp"]?.toFloatOrNull()?.coerceIn(0f, 64f) ?: d.blurRadiusDp,
            horizontalPaddingDp = map["horizontalPaddingDp"]?.toFloatOrNull()?.coerceIn(0f, 48f) ?: d.horizontalPaddingDp,
            verticalPaddingDp = map["verticalPaddingDp"]?.toFloatOrNull()?.coerceIn(0f, 48f) ?: d.verticalPaddingDp,
            cornerRadiusDp = map["cornerRadiusDp"]?.toFloatOrNull()?.coerceIn(0f, 64f) ?: d.cornerRadiusDp,
            searchBarPlacement = parseEnum(map["searchBarPlacement"], d.searchBarPlacement),
            searchCornerRadiusDp = map["searchCornerRadiusDp"]?.toFloatOrNull()?.coerceIn(0f, 48f) ?: d.searchCornerRadiusDp,
            showMicroResults = map["showMicroResults"]?.toBooleanStrictOrNull() ?: d.showMicroResults,
            showVoiceButton = map["showVoiceButton"]?.toBooleanStrictOrNull() ?: d.showVoiceButton,
            showLensButton = map["showLensButton"]?.toBooleanStrictOrNull() ?: d.showLensButton,
            lockDock = map["lockDock"]?.toBooleanStrictOrNull() ?: d.lockDock
        )
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T =
        raw?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: fallback
}

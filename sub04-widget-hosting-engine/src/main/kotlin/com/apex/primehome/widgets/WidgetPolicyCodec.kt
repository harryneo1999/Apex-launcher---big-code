package com.apex.primehome.widgets

object WidgetPolicyCodec {

    fun toMap(config: WidgetPolicyConfig): Map<String, String> = linkedMapOf(
        "schemaVersion" to config.schemaVersion.toString(),
        "defaultPaddingDp" to config.defaultPaddingDp.toString(),
        "allowOverlap" to config.allowOverlap.toString(),
        "pauseUpdatesWhenOffscreen" to config.pauseUpdatesWhenOffscreen.toString(),
        "autoPruneOrphanIds" to config.autoPruneOrphanIds.toString(),
        "maxWidgetsPerPage" to config.maxWidgetsPerPage.toString(),
        "lockWidgets" to config.lockWidgets.toString()
    )

    fun fromMap(map: Map<String, String>): WidgetPolicyConfig {
        val d = WidgetPolicyConfig()
        return WidgetPolicyConfig(
            schemaVersion = WidgetPolicyConfig.CURRENT_SCHEMA_VERSION,
            defaultPaddingDp = map["defaultPaddingDp"]?.toFloatOrNull()?.coerceIn(0f, 32f) ?: d.defaultPaddingDp,
            allowOverlap = map["allowOverlap"]?.toBooleanStrictOrNull() ?: d.allowOverlap,
            pauseUpdatesWhenOffscreen = map["pauseUpdatesWhenOffscreen"]?.toBooleanStrictOrNull()
                ?: d.pauseUpdatesWhenOffscreen,
            autoPruneOrphanIds = map["autoPruneOrphanIds"]?.toBooleanStrictOrNull() ?: d.autoPruneOrphanIds,
            maxWidgetsPerPage = map["maxWidgetsPerPage"]?.toIntOrNull()?.coerceIn(1, 24) ?: d.maxWidgetsPerPage,
            lockWidgets = map["lockWidgets"]?.toBooleanStrictOrNull() ?: d.lockWidgets
        )
    }
}

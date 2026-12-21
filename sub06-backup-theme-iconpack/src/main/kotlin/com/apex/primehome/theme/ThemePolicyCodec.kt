package com.apex.primehome.theme

object ThemePolicyCodec {

    fun toMap(config: ThemePolicyConfig): Map<String, String> = linkedMapOf(
        "schemaVersion" to config.schemaVersion.toString(),
        "themeMode" to config.themeMode.name,
        "followMaterialYou" to config.followMaterialYou.toString(),
        "accentHex" to config.accentHex,
        "iconPackPackage" to config.iconPackPackage.orEmpty(),
        "iconShape" to config.iconShape.name,
        "reshapeLegacyIcons" to config.reshapeLegacyIcons.toString(),
        "uniformIconScale" to config.uniformIconScale.toString()
    )

    fun fromMap(map: Map<String, String>): ThemePolicyConfig {
        val d = ThemePolicyConfig()
        val rawPack = map["iconPackPackage"].orEmpty().trim()
        return ThemePolicyConfig(
            schemaVersion = ThemePolicyConfig.CURRENT_SCHEMA_VERSION,
            themeMode = parseEnum(map["themeMode"], d.themeMode),
            followMaterialYou = map["followMaterialYou"]?.toBooleanStrictOrNull() ?: d.followMaterialYou,
            accentHex = map["accentHex"]?.takeIf { it.matches(Regex("#[0-9A-Fa-f]{6,8}")) } ?: d.accentHex,
            iconPackPackage = rawPack.ifEmpty { null },
            iconShape = parseEnum(map["iconShape"], d.iconShape),
            reshapeLegacyIcons = map["reshapeLegacyIcons"]?.toBooleanStrictOrNull() ?: d.reshapeLegacyIcons,
            uniformIconScale = map["uniformIconScale"]?.toFloatOrNull()?.coerceIn(0.6f, 1.35f) ?: d.uniformIconScale
        )
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T =
        raw?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: fallback
}

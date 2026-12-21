package com.apex.primehome.shell

/**
 * Pure Kotlin serializer/deserializer for [ShellPolicy] with schema versioning
 * and safe fallback parsing for backup/restore archives and SharedPreferences.
 */
object ShellPolicyCodec {

    fun toMap(policy: ShellPolicy): Map<String, String> = linkedMapOf(
        "schemaVersion" to policy.schemaVersion.toString(),
        "orientationLock" to policy.orientationLock.name,
        "statusBarMode" to policy.statusBarMode.name,
        "navigationBarMode" to policy.navigationBarMode.name,
        "cutoutPolicy" to policy.cutoutPolicy.name,
        "targetRefreshRateHz" to policy.targetRefreshRateHz.toString(),
        "preferHighestRefreshRate" to policy.preferHighestRefreshRate.toString(),
        "thermalAdaptiveRefreshRate" to policy.thermalAdaptiveRefreshRate.toString(),
        "wallpaperParallaxStrength" to policy.wallpaperParallaxStrength.toString(),
        "wallpaperOffsetSmoothing" to policy.wallpaperOffsetSmoothing.toString(),
        "wallpaperZoomOnOverlay" to policy.wallpaperZoomOnOverlay.toString(),
        "forwardWallpaperTouches" to policy.forwardWallpaperTouches.toString(),
        "showFramePacingHud" to policy.showFramePacingHud.toString(),
        "blockBackOnHome" to policy.blockBackOnHome.toString()
    )

    fun fromMap(map: Map<String, String>): ShellPolicy {
        val defaults = ShellPolicy()
        return ShellPolicy(
            schemaVersion = ShellPolicy.CURRENT_SCHEMA_VERSION,
            orientationLock = parseEnum(map["orientationLock"], defaults.orientationLock),
            statusBarMode = parseEnum(map["statusBarMode"], defaults.statusBarMode),
            navigationBarMode = parseEnum(map["navigationBarMode"], defaults.navigationBarMode),
            cutoutPolicy = parseEnum(map["cutoutPolicy"], defaults.cutoutPolicy),
            targetRefreshRateHz = map["targetRefreshRateHz"]?.toFloatOrNull()?.coerceIn(30f, 240f)
                ?: defaults.targetRefreshRateHz,
            preferHighestRefreshRate = map["preferHighestRefreshRate"]?.toBooleanStrictOrNull()
                ?: defaults.preferHighestRefreshRate,
            thermalAdaptiveRefreshRate = map["thermalAdaptiveRefreshRate"]?.toBooleanStrictOrNull()
                ?: defaults.thermalAdaptiveRefreshRate,
            wallpaperParallaxStrength = map["wallpaperParallaxStrength"]?.toFloatOrNull()?.coerceIn(0f, 2f)
                ?: defaults.wallpaperParallaxStrength,
            wallpaperOffsetSmoothing = map["wallpaperOffsetSmoothing"]?.toFloatOrNull()?.coerceIn(0.05f, 1f)
                ?: defaults.wallpaperOffsetSmoothing,
            wallpaperZoomOnOverlay = map["wallpaperZoomOnOverlay"]?.toBooleanStrictOrNull()
                ?: defaults.wallpaperZoomOnOverlay,
            forwardWallpaperTouches = map["forwardWallpaperTouches"]?.toBooleanStrictOrNull()
                ?: defaults.forwardWallpaperTouches,
            showFramePacingHud = map["showFramePacingHud"]?.toBooleanStrictOrNull()
                ?: defaults.showFramePacingHud,
            blockBackOnHome = map["blockBackOnHome"]?.toBooleanStrictOrNull()
                ?: defaults.blockBackOnHome
        )
    }

    private inline fun <reified T : Enum<T>> parseEnum(raw: String?, fallback: T): T =
        raw?.let { runCatching { enumValueOf<T>(it) }.getOrNull() } ?: fallback
}

package com.apex.primehome.theme

enum class ThemeMode {
    FOLLOW_SYSTEM,
    LIGHT,
    DARK,
    AMOLED
}

enum class IconShapePolicy {
    SYSTEM_DEFAULT,
    CIRCLE,
    SQUIRCLE,
    ROUNDED_SQUARE,
    TEARDROP,
    HEXAGON,
    OCTAGON,
    PEBBLE,
    CUSTOM_PATH
}

enum class BadgeStyle {
    NONE,
    DOT,
    COUNT,
    ICON,
    AUTO
}

enum class BadgeAnchor {
    TOP_END,
    TOP_START,
    BOTTOM_END,
    BOTTOM_START
}

enum class SurfaceTarget {
    LAUNCHER_ROOT,
    STATUS_BAR,
    DOCK,
    SEARCH_BAR,
    DRAWER_SHEET,
    FOLDER_WINDOW,
    WIDGET_HOST,
    RESIZE_OVERLAY
}

enum class MotionProfile {
    INSTANT,
    SNAPPY,
    SPRING_DEFAULT,
    FLUID_DECEL,
    BOUNCY
}

data class CornerRadiiDp(
    val topLeft: Float = 16f,
    val topRight: Float = 16f,
    val bottomRight: Float = 16f,
    val bottomLeft: Float = 16f
) {
    fun uniform(): Float? =
        if (topLeft == topRight && topRight == bottomRight && bottomRight == bottomLeft) topLeft else null
}

data class ShadowSpec(
    val elevationDp: Float = 0f,
    val ambientColorHex: String? = null,
    val spotColorHex: String? = null,
    val spreadDp: Float = 0f
)

data class BorderSpec(
    val widthDp: Float = 0f,
    val colorHex: String? = null,
    val gradientHex: List<String> = emptyList(),
    val glowRadiusDp: Float = 0f
)

data class WindowCustomizationSpec(
    val target: SurfaceTarget = SurfaceTarget.LAUNCHER_ROOT,
    val radii: CornerRadiiDp = CornerRadiiDp(0f, 0f, 0f, 0f),
    val backgroundHex: String? = null,
    val gradientHex: List<String> = emptyList(),
    val scrimAlpha: Float = 0f,
    val blurRadiusDp: Float = 0f,
    val border: BorderSpec = BorderSpec(),
    val shadow: ShadowSpec = ShadowSpec(),
    val paddingHorizontalDp: Float = 0f,
    val paddingVerticalDp: Float = 0f,
    val respectImeInsets: Boolean = true,
    val respectSystemBarInsets: Boolean = true,
    val maxRefreshRateHz: Float? = null,
    val motion: MotionProfile = MotionProfile.SPRING_DEFAULT,
    val visible: Boolean = true
)

data class TileCustomizationSpec(
    val radii: CornerRadiiDp = CornerRadiiDp(18f, 18f, 18f, 18f),
    val backgroundHex: String? = null,
    val gradientHex: List<String> = emptyList(),
    val wallpaperCropAlpha: Float = 0f,
    val border: BorderSpec = BorderSpec(),
    val shadow: ShadowSpec = ShadowSpec(),
    val paddingHorizontalDp: Float = 4f,
    val paddingVerticalDp: Float = 4f,
    val contentScale: Float = 1.0f,
    val locked: Boolean = false,
    val showResizeHandles: Boolean = true,
    val tapActionId: String? = null,
    val doubleTapActionId: String? = null,
    val swipeUpActionId: String? = null
)

data class LabelCustomizationSpec(
    val visible: Boolean = true,
    val maxLines: Int = 1,
    val textSizeSp: Float = 12f,
    val letterSpacingEm: Float = 0f,
    val textColorHex: String? = null,
    val pillBackgroundHex: String? = null,
    val shadowColorHex: String? = "#99000000"
)

data class BadgeCustomizationSpec(
    val style: BadgeStyle = BadgeStyle.AUTO,
    val anchor: BadgeAnchor = BadgeAnchor.TOP_END,
    val offsetXDp: Float = 0f,
    val offsetYDp: Float = 0f,
    val colorHex: String? = null,
    val textColorHex: String? = "#FFFFFFFF",
    val scale: Float = 1.0f
)

data class IconCustomizationSpec(
    val shape: IconShapePolicy = IconShapePolicy.SYSTEM_DEFAULT,
    val customSvgPath: String? = null,
    val scale: Float = 1.0f,
    val offsetXDp: Float = 0f,
    val offsetYDp: Float = 0f,
    val rotationDeg: Float = 0f,
    val monochrome: Boolean = false,
    val tintHex: String? = null,
    val tintStrength: Float = 0f,
    val border: BorderSpec = BorderSpec(),
    val shadow: ShadowSpec = ShadowSpec(),
    val label: LabelCustomizationSpec = LabelCustomizationSpec(),
    val badge: BadgeCustomizationSpec = BadgeCustomizationSpec()
)

data class ItemCustomizationOverride(
    val key: String, // ComponentName, appWidgetId, or folderId
    val tile: TileCustomizationSpec? = null,
    val icon: IconCustomizationSpec? = null,
    val window: WindowCustomizationSpec? = null
)

data class ThemePolicyConfig(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val themeMode: ThemeMode = ThemeMode.FOLLOW_SYSTEM,
    val followMaterialYou: Boolean = true,
    val accentHex: String = "#FF67A3FF",
    val iconPackPackage: String? = null,
    val iconShape: IconShapePolicy = IconShapePolicy.SYSTEM_DEFAULT,
    val reshapeLegacyIcons: Boolean = true,
    val uniformIconScale: Float = 1.0f,
    val defaultWindow: WindowCustomizationSpec = WindowCustomizationSpec(),
    val windowOverrides: Map<SurfaceTarget, WindowCustomizationSpec> = emptyMap(),
    val defaultTile: TileCustomizationSpec = TileCustomizationSpec(),
    val defaultIcon: IconCustomizationSpec = IconCustomizationSpec(),
    val itemOverrides: Map<String, ItemCustomizationOverride> = emptyMap(),
    val extraFlags: Map<String, String> = emptyMap()
) {
    init {
        require(uniformIconScale in 0.6f..1.35f) { "uniformIconScale must be in 0.6..1.35" }
    }

    fun windowSpecFor(target: SurfaceTarget): WindowCustomizationSpec =
        windowOverrides[target] ?: defaultWindow.copy(target = target)

    fun iconSpecFor(itemKey: String?): IconCustomizationSpec {
        val base = defaultIcon.copy(
            shape = if (iconShape != IconShapePolicy.SYSTEM_DEFAULT) iconShape else defaultIcon.shape,
            scale = uniformIconScale
        )
        val override = itemKey?.let { itemOverrides[it]?.icon } ?: return base
        return base.copy(
            shape = override.shape,
            customSvgPath = override.customSvgPath ?: base.customSvgPath,
            scale = override.scale,
            offsetXDp = override.offsetXDp,
            offsetYDp = override.offsetYDp,
            rotationDeg = override.rotationDeg,
            monochrome = override.monochrome,
            tintHex = override.tintHex ?: base.tintHex,
            tintStrength = override.tintStrength,
            border = override.border,
            shadow = override.shadow,
            label = override.label,
            badge = override.badge
        )
    }

    fun tileSpecFor(itemKey: String?): TileCustomizationSpec =
        itemKey?.let { itemOverrides[it]?.tile } ?: defaultTile

    companion object {
        const val CURRENT_SCHEMA_VERSION = 2
    }
}
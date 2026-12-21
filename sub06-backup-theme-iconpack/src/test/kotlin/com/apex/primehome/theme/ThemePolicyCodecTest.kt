package com.apex.primehome.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemePolicyCodecTest {

    @Test
    fun `round-trips ThemePolicyConfig cleanly`() {
        val original = ThemePolicyConfig(
            themeMode = ThemeMode.AMOLED,
            followMaterialYou = false,
            accentHex = "#FF10B981",
            iconPackPackage = "com.example.pack",
            iconShape = IconShapePolicy.SQUIRCLE,
            reshapeLegacyIcons = false,
            uniformIconScale = 0.92f
        )
        assertEquals(original, ThemePolicyCodec.fromMap(ThemePolicyCodec.toMap(original)))
    }
}

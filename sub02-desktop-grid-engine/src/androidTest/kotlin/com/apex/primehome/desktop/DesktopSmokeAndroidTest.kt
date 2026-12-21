package com.apex.primehome.desktop

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.apex.primehome.theme.IconCustomizationSpec
import com.apex.primehome.theme.IconShapePolicy
import com.apex.primehome.theme.ItemCustomizationOverride
import com.apex.primehome.theme.SurfaceTarget
import com.apex.primehome.theme.ThemePolicyConfig
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DesktopSmokeAndroidTest {

    @Test
    fun policyStorePersistsAndExportsBackup() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val store = DesktopPolicyStore(ctx, prefsName = "test_desktop_policy")
        val cfg = GridConfig(columns = 6, rows = 7)
        store.save(cfg)
        assertEquals(cfg, store.load())
        assertEquals("6", store.exportBackupMap()["columns"])
    }

    @Test
    fun themePolicyResolvesPerSurfaceAndItemOverrides() {
        val key = "com.example.app/.MainActivity"
        val policy = ThemePolicyConfig(
            iconShape = IconShapePolicy.SQUIRCLE,
            uniformIconScale = 1.05f,
            itemOverrides = mapOf(
                key to ItemCustomizationOverride(
                    key = key,
                    icon = IconCustomizationSpec(
                        shape = IconShapePolicy.HEXAGON,
                        scale = 1.2f,
                        monochrome = true
                    )
                )
            )
        )

        val resolved = policy.iconSpecFor(key)
        assertEquals(IconShapePolicy.HEXAGON, resolved.shape)
        assertEquals(1.2f, resolved.scale)
        assertEquals(true, resolved.monochrome)
        assertEquals(SurfaceTarget.FOLDER_WINDOW, policy.windowSpecFor(SurfaceTarget.FOLDER_WINDOW).target)
    }
}
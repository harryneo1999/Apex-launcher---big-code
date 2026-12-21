package com.apex.primehome.drawer

import org.junit.Assert.assertEquals
import org.junit.Test

class DrawerPolicyCodecTest {

    @Test
    fun `round-trips DrawerPolicyConfig cleanly`() {
        val original = DrawerPolicyConfig(
            columns = 6,
            sortMode = DrawerSortMode.MOST_USED,
            backgroundStyle = DrawerBackgroundStyle.SOLID_DARK,
            backgroundAlpha = 0.85f,
            showWorkTab = false,
            lockDrawerLayout = true
        )
        assertEquals(original, DrawerPolicyCodec.fromMap(DrawerPolicyCodec.toMap(original)))
    }
}

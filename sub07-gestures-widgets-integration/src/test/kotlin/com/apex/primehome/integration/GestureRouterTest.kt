package com.apex.primehome.integration

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GestureRouterTest {

    @Test
    fun `routes gestures, handles disabled bindings, and ignores malformed imports`() {
        val router = GestureRouter()
        var lastAction: GestureAction? = null
        assertTrue(router.dispatch(GestureTrigger.SWIPE_UP) { lastAction = it; true })
        assertEquals(GestureAction.OpenDrawer, lastAction)

        router.setBinding(GestureBinding(GestureTrigger.SWIPE_LEFT, GestureAction.OpenFolder("f_media"), enabled = false))
        assertFalse(router.dispatch(GestureTrigger.SWIPE_LEFT) { true })

        val hub = LauncherIntegrationHub(router)
        val exported = hub.exportGestureSection()
        val targetRouter = GestureRouter(emptyMap())
        val targetHub = LauncherIntegrationHub(targetRouter)
        val count = targetHub.importGestureSection(
            exported + mapOf("BOGUS_TRIGGER" to "open_drawer", "SWIPE_RIGHT" to "launch:invalid_no_slash")
        )
        assertTrue(count >= 3)
        assertEquals(GestureAction.OpenDrawer, targetRouter.resolve(GestureTrigger.SWIPE_UP))
        assertEquals(GestureAction.None, targetRouter.resolve(GestureTrigger.SWIPE_RIGHT))
    }

    @Test
    fun `edge exclusion insets block edge touches`() {
        val insets = EdgeExclusionInsets(leftPx = 32, rightPx = 32)
        assertTrue(insets.isExcluded(10f, 200f, 1080, 2400))
        assertFalse(insets.isExcluded(200f, 200f, 1080, 2400))
    }
}

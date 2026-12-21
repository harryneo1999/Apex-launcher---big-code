package com.apex.primehome.integration

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class IntegrationHubAndroidTest {

    @Test
    fun widgetControllerSpillsCompactsPrunesAndPersistsGestures() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val ctrl = WidgetHostController(ctx, prefsName = "test_widget_placements_v3")
        val bounds = GridBounds(columns = 2, rows = 2)

        ctrl.upsertPlacement(
            WidgetPlacement(1, "com.a", "W1", 0, 0, 0, 2, 2),
            bounds
        )
        val spilled = ctrl.upsertPlacement(
            WidgetPlacement(2, "com.b", "W2", 0, 0, 0, 2, 2),
            bounds,
            resolveCollisions = true,
            spillToNextPage = true
        )
        assertEquals(1, spilled.pageIndex)

        ctrl.removePlacement(1)
        val moved = ctrl.compactPage(1, bounds)
        assertEquals(0, moved)

        val pruned = ctrl.pruneUninstalledProviders(setOf("com.b"))
        assertEquals(0, pruned)
        assertFalse(ctrl.collides(spilled))

        val store = GestureBindingStore(ctx, prefsName = "test_gesture_bindings_v3")
        val router = GestureRouter(store = store)
        router.setBinding(GestureBinding(GestureTrigger.SWIPE_LEFT, GestureAction.OpenFolder("f_work")))
        val reloaded = GestureRouter(store = store)
        assertEquals(GestureAction.OpenFolder("f_work"), reloaded.resolve(GestureTrigger.SWIPE_LEFT))
    }
}

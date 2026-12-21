package com.apex.primehome.shell

import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.view.ViewGroup
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetHostControllerTest {

    @Test
    fun `allocates, releases, and tracks host lifecycle calls`() {
        var listening = false
        var allocated = 0
        val deleted = mutableListOf<Int>()

        val gateway = object : WidgetHostGateway {
            override fun startListening() { listening = true }
            override fun stopListening() { listening = false }
            override fun allocateAppWidgetId(): Int = ++allocated
            override fun deleteAppWidgetId(appWidgetId: Int) { deleted += appWidgetId }
            override fun getAppWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? = null
            override fun createView(
                context: Context,
                appWidgetId: Int,
                info: AppWidgetProviderInfo
            ): AppWidgetHostView = throw UnsupportedOperationException("not used in unit test")
        }

        val controller = WidgetHostController(gateway)
        controller.startListening()
        assertEquals(true, listening)

        val id = controller.allocateWidgetId()
        assertEquals(1, id)
        controller.releaseWidgetId(id)
        assertEquals(listOf(1), deleted)

        controller.stopListening()
        assertEquals(false, listening)
    }
}

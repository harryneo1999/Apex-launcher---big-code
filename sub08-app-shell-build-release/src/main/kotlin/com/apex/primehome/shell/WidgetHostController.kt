package com.apex.primehome.shell

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.view.ViewGroup

interface WidgetHostGateway {
    fun startListening()
    fun stopListening()
    fun allocateAppWidgetId(): Int
    fun deleteAppWidgetId(appWidgetId: Int)
    fun getAppWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo?
    fun createView(context: Context, appWidgetId: Int, info: AppWidgetProviderInfo): AppWidgetHostView
}

class AndroidWidgetHostGateway(
    context: Context,
    hostId: Int = DEFAULT_HOST_ID
) : WidgetHostGateway {
    private val manager: AppWidgetManager = AppWidgetManager.getInstance(context)
    private val host: AppWidgetHost = ApexAppWidgetHost(context, hostId)

    override fun startListening() = host.startListening()
    override fun stopListening() = host.stopListening()
    override fun allocateAppWidgetId(): Int = host.allocateAppWidgetId()
    override fun deleteAppWidgetId(appWidgetId: Int) = host.deleteAppWidgetId(appWidgetId)
    override fun getAppWidgetInfo(appWidgetId: Int): AppWidgetProviderInfo? = manager.getAppWidgetInfo(appWidgetId)
    override fun createView(
        context: Context,
        appWidgetId: Int,
        info: AppWidgetProviderInfo
    ): AppWidgetHostView = host.createView(context, appWidgetId, info)

    private class ApexAppWidgetHost(context: Context, hostId: Int) : AppWidgetHost(context, hostId)

    companion object {
        const val DEFAULT_HOST_ID = 0x41504558 // "APEX"
    }
}

/**
 * Manages widget host listening and attaching bound widget views into the home container.
 */
class WidgetHostController(
    private val gateway: WidgetHostGateway
) {
    private val attachedIds = LinkedHashSet<Int>()

    val widgetCount: Int
        get() = attachedIds.size

    fun startListening() {
        gateway.startListening()
    }

    fun stopListening() {
        gateway.stopListening()
    }

    fun allocateWidgetId(): Int = gateway.allocateAppWidgetId()

    fun releaseWidgetId(appWidgetId: Int) {
        attachedIds.remove(appWidgetId)
        gateway.deleteAppWidgetId(appWidgetId)
    }

    fun attachWidgets(
        context: Context,
        container: ViewGroup,
        widgetIds: List<Int>
    ): Int {
        container.removeAllViews()
        attachedIds.clear()
        var mounted = 0
        for (id in widgetIds) {
            val info = gateway.getAppWidgetInfo(id) ?: continue
            val view = gateway.createView(context, id, info)
            view.setAppWidget(id, info)
            container.addView(view)
            attachedIds += id
            mounted++
        }
        return mounted
    }
}

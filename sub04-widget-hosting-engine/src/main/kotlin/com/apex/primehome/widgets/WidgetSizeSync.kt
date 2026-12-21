package com.apex.primehome.widgets

import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.os.Bundle

/**
 * Syncs computed [WidgetSizeMetrics] to Android's AppWidget sizing APIs.
 */
object WidgetSizeSync {

    fun syncToHost(
        hostView: AppWidgetHostView,
        appWidgetId: Int,
        metrics: WidgetSizeMetrics,
        manager: AppWidgetManager? = null
    ) {
        runCatching {
            hostView.updateAppWidgetSize(
                Bundle.EMPTY,
                metrics.minWidthDp,
                metrics.minHeightDp,
                metrics.maxWidthDp,
                metrics.maxHeightDp
            )
        }
        manager?.let { mgr ->
            val opts = Bundle().apply {
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, metrics.minWidthDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, metrics.minHeightDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, metrics.maxWidthDp)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, metrics.maxHeightDp)
            }
            runCatching { mgr.updateAppWidgetOptions(appWidgetId, opts) }
        }
    }
}

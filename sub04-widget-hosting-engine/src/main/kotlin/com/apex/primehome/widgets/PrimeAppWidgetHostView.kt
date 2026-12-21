package com.apex.primehome.widgets

import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.content.Context
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View

/**
 * Hardened AppWidgetHostView subclass with safe padding, size/options syncing,
 * fallback placeholder view, and resilience against broken provider views.
 */
class PrimeAppWidgetHostView(context: Context) : AppWidgetHostView(context) {

    fun applyRecordPadding(paddingDp: Float) {
        val px = TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            paddingDp.coerceIn(0f, 32f),
            resources.displayMetrics
        ).toInt()
        setPadding(px, px, px, px)
    }

    fun syncSize(
        metrics: WidgetSizeMetrics,
        manager: AppWidgetManager? = AppWidgetManager.getInstance(context)
    ) {
        WidgetSizeSync.syncToHost(this, appWidgetId, metrics, manager)
    }

    override fun getErrorView(): View {
        return LayoutInflater.from(context).inflate(R.layout.view_widget_placeholder, this, false)
    }
}

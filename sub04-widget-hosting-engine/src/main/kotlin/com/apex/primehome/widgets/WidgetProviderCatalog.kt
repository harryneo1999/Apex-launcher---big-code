package com.apex.primehome.widgets

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build

/**
 * Discovers installed AppWidget providers and plans permission-safe binding & configuration intents.
 */
class WidgetProviderCatalog(
    private val context: Context,
    private val manager: AppWidgetManager? = AppWidgetManager.getInstance(context)
) {

    fun listProviders(): List<WidgetProviderMeta> {
        val mgr = manager ?: return emptyList()
        val providers = runCatching { mgr.installedProviders }.getOrNull().orEmpty()
        return providers.map { info ->
            val resizeMode = mapResizeMode(info.resizeMode)
            val supportsReconfig = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                (info.widgetFeatures and android.appwidget.AppWidgetProviderInfo.WIDGET_FEATURE_RECONFIGURABLE) != 0
            WidgetProviderMeta(
                providerComponent = info.provider.flattenToString(),
                label = runCatching { info.loadLabel(context.packageManager).toString() }
                    .getOrDefault(info.provider.className),
                packageName = info.provider.packageName,
                minWidthDp = info.minWidth,
                minHeightDp = info.minHeight,
                resizeMode = resizeMode,
                supportsReconfigure = supportsReconfig,
                configureActivityComponent = info.configure?.flattenToString()
            )
        }.sortedBy { it.label.lowercase() }
    }

    fun planBind(
        appWidgetId: Int,
        provider: WidgetProviderMeta,
        alreadyBound: Boolean = false
    ): WidgetBindPlan {
        if (appWidgetId <= 0) {
            return WidgetBindPlan(WidgetBindOutcome.FAILED, appWidgetId, provider.providerComponent)
        }
        if (alreadyBound) {
            val outcome = if (provider.configureActivityComponent != null) {
                WidgetBindOutcome.NEEDS_CONFIGURE_INTENT
            } else {
                WidgetBindOutcome.ALREADY_BOUND
            }
            return WidgetBindPlan(outcome, appWidgetId, provider.providerComponent, provider.configureActivityComponent)
        }

        val mgr = manager
        val component = ComponentName.unflattenFromString(provider.providerComponent)
        if (mgr != null && component != null) {
            val allowed = runCatching {
                mgr.bindAppWidgetIdIfAllowed(appWidgetId, component)
            }.getOrDefault(false)
            if (allowed) {
                val nextOutcome = if (provider.configureActivityComponent != null) {
                    WidgetBindOutcome.NEEDS_CONFIGURE_INTENT
                } else {
                    WidgetBindOutcome.BOUND_DIRECTLY
                }
                return WidgetBindPlan(nextOutcome, appWidgetId, provider.providerComponent, provider.configureActivityComponent)
            }
            return WidgetBindPlan(
                outcome = WidgetBindOutcome.NEEDS_PERMISSION_INTENT,
                appWidgetId = appWidgetId,
                providerComponent = provider.providerComponent,
                configureActivityComponent = provider.configureActivityComponent
            )
        }

        return WidgetBindPlan(WidgetBindOutcome.BOUND_DIRECTLY, appWidgetId, provider.providerComponent)
    }

    fun buildBindPermissionIntent(appWidgetId: Int, providerComponent: String): Intent? {
        val component = ComponentName.unflattenFromString(providerComponent) ?: return null
        return Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, component)
        }
    }

    fun buildConfigureIntent(appWidgetId: Int, configureActivityComponent: String): Intent? {
        val component = ComponentName.unflattenFromString(configureActivityComponent) ?: return null
        return Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).apply {
            setComponent(component)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        }
    }

    private fun mapResizeMode(raw: Int): WidgetResizeMode {
        val h = (raw and android.appwidget.AppWidgetProviderInfo.RESIZE_HORIZONTAL) != 0
        val v = (raw and android.appwidget.AppWidgetProviderInfo.RESIZE_VERTICAL) != 0
        return when {
            h && v -> WidgetResizeMode.BOTH
            h -> WidgetResizeMode.HORIZONTAL
            v -> WidgetResizeMode.VERTICAL
            else -> WidgetResizeMode.NONE
        }
    }
}

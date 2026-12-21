package com.apex.primehome.shell

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import androidx.core.content.ContextCompat

interface PackageEventListener {
    fun onPackageCatalogChanged(reason: String, packageName: String?)
    fun onIconPackChanged(packageName: String?)
}

/**
 * Registers LauncherApps callbacks and package/icon-pack receivers for the home shell.
 */
class PackageEventController(
    private val context: Context,
    private val listener: PackageEventListener
) {
    private val launcherApps: LauncherApps? = context.getSystemService(LauncherApps::class.java)
    private var registered = false

    private val launcherCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) =
            listener.onPackageCatalogChanged("removed", packageName)

        override fun onPackageAdded(packageName: String, user: UserHandle) =
            listener.onPackageCatalogChanged("added", packageName)

        override fun onPackageChanged(packageName: String, user: UserHandle) =
            listener.onPackageCatalogChanged("changed", packageName)

        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) =
            listener.onPackageCatalogChanged("available", packageNames.firstOrNull())

        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) =
            listener.onPackageCatalogChanged("unavailable", packageNames.firstOrNull())
    }

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context, intent: Intent) {
            val pkg = intent.data?.schemeSpecificPart
            when (intent.action) {
                Intent.ACTION_PACKAGE_ADDED,
                Intent.ACTION_PACKAGE_REMOVED,
                Intent.ACTION_PACKAGE_REPLACED -> listener.onPackageCatalogChanged(intent.action.orEmpty(), pkg)
            }
        }
    }

    fun register() {
        if (registered) return
        launcherApps?.registerCallback(launcherCallback, Handler(Looper.getMainLooper()))

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        ContextCompat.registerReceiver(
            context,
            packageReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        registered = true
    }

    fun unregister() {
        if (!registered) return
        runCatching { launcherApps?.unregisterCallback(launcherCallback) }
        runCatching { context.unregisterReceiver(packageReceiver) }
        registered = false
    }

    fun notifyIconPackUpdated(packageName: String?) {
        listener.onIconPackChanged(packageName)
    }
}

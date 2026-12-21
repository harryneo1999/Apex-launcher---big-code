package com.apex.primehome.drawer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.LauncherApps
import android.os.Process
import android.os.UserManager

/**
 * Syncs installed launchable activities across primary and work profiles via [LauncherApps],
 * listens for package add/remove/change broadcasts, and prunes uninstalled items.
 */
class LauncherPackageSync(
    private val context: Context,
    private val engine: DrawerEngine,
    private val historyStore: DrawerHistoryStore,
    private val folderController: FolderController? = null
) {
    private val launcherApps: LauncherApps? =
        context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps
    private val userManager: UserManager? =
        context.getSystemService(Context.USER_SERVICE) as? UserManager

    private var registered = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            refreshNow()
        }
    }

    fun registerReceiver() {
        if (registered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        context.registerReceiver(receiver, filter)
        registered = true
    }

    fun unregisterReceiver() {
        if (!registered) return
        runCatching { context.unregisterReceiver(receiver) }
        registered = false
    }

    fun refreshNow(nowMs: Long = System.currentTimeMillis()): List<DrawerAppEntry> {
        val mgr = launcherApps ?: return engine.entries.value
        val profiles = runCatching { mgr.profiles }.getOrDefault(listOf(Process.myUserHandle()))
        val hiddenSet = historyStore.getHiddenComponents()
        val entries = ArrayList<DrawerAppEntry>()

        for (profile in profiles) {
            val isWork = profile != Process.myUserHandle() &&
                runCatching { userManager?.isManagedProfile ?: false }.getOrDefault(false)
            val activities = runCatching { mgr.getActivityList(null, profile) }.getOrDefault(emptyList())
            for (info in activities) {
                val pkg = info.componentName.packageName
                val cls = info.componentName.className
                val key = "$pkg/$cls"
                val label = info.label?.toString().orEmpty().ifBlank { cls }
                val installedAt = runCatching {
                    context.packageManager.getPackageInfo(pkg, 0).firstInstallTime
                }.getOrDefault(0L)
                entries += DrawerAppEntry(
                    packageName = pkg,
                    className = cls,
                    label = label,
                    category = AppCategoryClassifier.classify(pkg, label),
                    isWorkProfile = isWork,
                    hidden = key in hiddenSet,
                    launchCount = historyStore.launchCount(key),
                    lastLaunchedMs = historyStore.lastLaunchedMs(key),
                    installedAtMs = installedAt
                )
            }
        }

        val installedKeys = entries.map { it.componentKey }.toSet()
        historyStore.pruneHiddenComponents(installedKeys)
        folderController?.pruneInstalledComponents(installedKeys)
        engine.setEntries(entries)
        return entries
    }
}

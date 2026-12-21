package com.apex.primehome.integration

import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.os.Process
import android.os.UserHandle

data class ShortcutEntry(
    val packageName: String,
    val id: String,
    val shortLabel: String,
    val isDisabled: Boolean,
    val isPinned: Boolean,
    val user: UserHandle
)

class ShortcutDispatcher(
    private val context: Context
) {
    private val launcherApps: LauncherApps? =
        context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as? LauncherApps

    fun profiles(): List<UserHandle> {
        val mgr = launcherApps ?: return listOf(Process.myUserHandle())
        return runCatching { mgr.profiles }.getOrDefault(listOf(Process.myUserHandle()))
    }

    fun queryShortcuts(
        packageName: String,
        queryFlags: Int = LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED,
        user: UserHandle = Process.myUserHandle()
    ): List<ShortcutEntry> {
        val mgr = launcherApps ?: return emptyList()
        val query = LauncherApps.ShortcutQuery().apply {
            setPackage(packageName)
            setQueryFlags(queryFlags)
        }
        val list: List<ShortcutInfo> = runCatching {
            mgr.getShortcuts(query, user)
        }.getOrNull().orEmpty()
        return list.map { info ->
            ShortcutEntry(
                packageName = info.`package`,
                id = info.id,
                shortLabel = info.shortLabel?.toString().orEmpty(),
                isDisabled = !info.isEnabled,
                isPinned = info.isPinned,
                user = info.userHandle
            )
        }
    }

    fun startShortcut(packageName: String, shortcutId: String, user: UserHandle = Process.myUserHandle()): Boolean {
        if (packageName.isBlank() || shortcutId.isBlank()) return false
        val mgr = launcherApps ?: return false
        return runCatching {
            mgr.startShortcut(packageName, shortcutId, null, null, user)
            true
        }.getOrDefault(false)
    }

    fun launchComponent(componentKey: String): Boolean {
        val parts = componentKey.split('/', limit = 2)
        if (parts.size != 2 || parts[0].isBlank() || parts[1].isBlank()) return false
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setClassName(parts[0], parts[1])
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}

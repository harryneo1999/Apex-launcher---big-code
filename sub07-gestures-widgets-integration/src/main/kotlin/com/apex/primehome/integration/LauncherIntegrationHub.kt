package com.apex.primehome.integration

class LauncherIntegrationHub(
    private val gestureRouter: GestureRouter,
    private val widgetHostController: WidgetHostController? = null,
    private val bindingStore: GestureBindingStore? = null
) {
    fun exportGestureSection(): Map<String, String> {
        val entries = LinkedHashMap<String, String>()
        for ((trigger, binding) in gestureRouter.bindings.value) {
            if (!binding.enabled) continue
            entries[trigger.name] = bindingStore?.encodeAction(binding.action)
                ?: GestureBindingStoreSupport.encodeAction(binding.action)
        }
        return entries
    }

    fun importGestureSection(entries: Map<String, String>): Int {
        var applied = 0
        val next = gestureRouter.bindings.value.toMutableMap()
        for ((key, encoded) in entries) {
            val trigger = runCatching { GestureTrigger.valueOf(key.trim()) }.getOrNull() ?: continue
            val action = bindingStore?.decodeAction(encoded.trim())
                ?: GestureBindingStoreSupport.decodeAction(encoded.trim())
            if (action == null) continue
            next[trigger] = GestureBinding(trigger = trigger, action = action, enabled = true)
            applied++
        }
        if (applied > 0) {
            gestureRouter.replaceAll(next)
        }
        return applied
    }

    fun exportWidgetSection(): Map<String, String> =
        widgetHostController?.exportBackupMap().orEmpty()

    fun importWidgetSection(
        entries: Map<String, String>,
        bounds: GridBounds = GridBounds(5, 6),
        resolveCollisions: Boolean = true,
        spillToNextPage: Boolean = true,
        occupiedRects: List<OccupiedRect> = emptyList()
    ): Int {
        val ctrl = widgetHostController ?: return 0
        val restored = ctrl.importBackupMap(entries)
        for (p in restored) {
            ctrl.upsertPlacement(
                p,
                bounds,
                resolveCollisions = resolveCollisions,
                spillToNextPage = spillToNextPage,
                occupiedRects = occupiedRects
            )
        }
        return restored.size
    }

    fun pruneUninstalledProviders(installedPackages: Set<String>): Int =
        widgetHostController?.pruneUninstalledProviders(installedPackages) ?: 0

    private object GestureBindingStoreSupport {
        fun encodeAction(action: GestureAction): String = when (action) {
            GestureAction.None -> "none"
            GestureAction.OpenDrawer -> "open_drawer"
            GestureAction.OpenSearch -> "open_search"
            GestureAction.ExpandNotifications -> "expand_notifications"
            GestureAction.ExpandQuickSettings -> "expand_quick_settings"
            GestureAction.LockScreen -> "lock_screen"
            is GestureAction.LaunchComponent -> "launch:${action.componentKey}"
            is GestureAction.OpenFolder -> "folder:${action.folderId}"
            is GestureAction.TriggerShortcut -> "shortcut:${action.packageName}:${action.shortcutId}"
        }

        fun decodeAction(raw: String): GestureAction? = when {
            raw == "none" -> GestureAction.None
            raw == "open_drawer" -> GestureAction.OpenDrawer
            raw == "open_search" -> GestureAction.OpenSearch
            raw == "expand_notifications" -> GestureAction.ExpandNotifications
            raw == "expand_quick_settings" -> GestureAction.ExpandQuickSettings
            raw == "lock_screen" -> GestureAction.LockScreen
            raw.startsWith("launch:") -> {
                val comp = raw.removePrefix("launch:")
                if (comp.contains('/') && comp.isNotBlank()) GestureAction.LaunchComponent(comp) else null
            }
            raw.startsWith("folder:") -> {
                val id = raw.removePrefix("folder:")
                if (id.isNotBlank()) GestureAction.OpenFolder(id) else null
            }
            raw.startsWith("shortcut:") -> {
                val parts = raw.removePrefix("shortcut:").split(':', limit = 2)
                if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                    GestureAction.TriggerShortcut(parts[0], parts[1])
                } else null
            }
            else -> null
        }
    }
}

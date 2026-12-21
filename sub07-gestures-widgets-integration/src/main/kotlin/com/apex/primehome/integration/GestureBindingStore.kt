package com.apex.primehome.integration

import android.content.Context
import android.content.SharedPreferences

class GestureBindingStore(
    context: Context,
    prefsName: String = "apex_gesture_bindings"
) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    fun saveBindings(bindings: Map<GestureTrigger, GestureBinding>) {
        val encoded = bindings.entries
            .sortedBy { it.key.ordinal }
            .joinToString("\n") { (trigger, binding) ->
                listOf(
                    trigger.name,
                    binding.enabled.toString(),
                    escape(encodeAction(binding.action))
                ).joinToString("|")
            }
        prefs.edit()
            .putInt(KEY_SCHEMA_VERSION, SCHEMA_VERSION)
            .putString(KEY_BINDINGS, encoded)
            .apply()
    }

    fun loadBindings(): Map<GestureTrigger, GestureBinding> {
        val version = prefs.getInt(KEY_SCHEMA_VERSION, 0)
        val raw = prefs.getString(KEY_BINDINGS, "").orEmpty()
        val decoded = decode(raw)
        if (version < SCHEMA_VERSION && decoded.isNotEmpty()) {
            saveBindings(decoded)
        }
        return decoded
    }

    fun exportBackupMap(): Map<String, String> = mapOf(
        KEY_SCHEMA_VERSION to SCHEMA_VERSION.toString(),
        KEY_BINDINGS to prefs.getString(KEY_BINDINGS, "").orEmpty()
    )

    fun importBackupMap(map: Map<String, String>): Map<GestureTrigger, GestureBinding> {
        val restored = decode(map[KEY_BINDINGS].orEmpty())
        saveBindings(restored)
        return restored
    }

    fun decode(raw: String): Map<GestureTrigger, GestureBinding> {
        if (raw.isBlank()) return emptyMap()
        val result = LinkedHashMap<GestureTrigger, GestureBinding>()
        for (line in raw.lines()) {
            if (line.isBlank()) continue
            val parts = line.split('|')
            if (parts.size < 3) continue
            val trigger = runCatching { GestureTrigger.valueOf(parts[0].trim()) }.getOrNull() ?: continue
            val enabled = parts[1].trim().toBooleanStrictOrNull() ?: true
            val action = decodeAction(unescape(parts[2])) ?: continue
            result[trigger] = GestureBinding(trigger = trigger, action = action, enabled = enabled)
        }
        return result
    }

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

    private fun escape(s: String): String =
        s.replace("\\", "\\\\").replace("|", "%7C").replace("\n", "%0A")

    private fun unescape(s: String): String =
        s.replace("%0A", "\n").replace("%7C", "|").replace("\\\\", "\\")

    companion object {
        const val SCHEMA_VERSION = 1
        const val KEY_SCHEMA_VERSION = "gesture_schema_version"
        const val KEY_BINDINGS = "gesture_bindings_v1"
    }
}

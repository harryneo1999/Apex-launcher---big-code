package com.apex.primehome.desktop

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class DesktopPolicyStore(context: Context, prefsName: String = "apex_desktop_policy") {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    private val _config = MutableStateFlow(load())
    val config: StateFlow<GridConfig> = _config.asStateFlow()

    fun load(): GridConfig {
        val raw = HashMap<String, String>()
        for ((k, v) in prefs.all) {
            if (v != null) raw[k] = v.toString()
        }
        return DesktopPolicyCodec.fromMap(raw)
    }

    fun save(config: GridConfig) {
        val encoded = DesktopPolicyCodec.toMap(config)
        val editor = prefs.edit()
        for ((k, v) in encoded) editor.putString(k, v)
        editor.apply()
        _config.value = config
    }

    fun update(transform: (GridConfig) -> GridConfig): GridConfig {
        val next = transform(_config.value)
        save(next)
        return next
    }

    fun exportBackupMap(): Map<String, String> = DesktopPolicyCodec.toMap(_config.value)

    fun importBackupMap(map: Map<String, String>): GridConfig {
        val restored = DesktopPolicyCodec.fromMap(map)
        save(restored)
        return restored
    }
}

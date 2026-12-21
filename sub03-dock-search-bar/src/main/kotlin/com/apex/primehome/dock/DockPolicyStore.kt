package com.apex.primehome.dock

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class DockPolicyStore(context: Context, prefsName: String = "apex_dock_policy") {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    private val _config = MutableStateFlow(load())
    val config: StateFlow<DockConfig> = _config.asStateFlow()

    fun load(): DockConfig {
        val raw = HashMap<String, String>()
        for ((k, v) in prefs.all) {
            if (v != null) raw[k] = v.toString()
        }
        return DockPolicyCodec.fromMap(raw)
    }

    fun save(config: DockConfig) {
        val encoded = DockPolicyCodec.toMap(config)
        val editor = prefs.edit()
        for ((k, v) in encoded) editor.putString(k, v)
        editor.apply()
        _config.value = config
    }

    fun update(transform: (DockConfig) -> DockConfig): DockConfig {
        val next = transform(_config.value)
        save(next)
        return next
    }

    fun exportBackupMap(): Map<String, String> = DockPolicyCodec.toMap(_config.value)

    fun importBackupMap(map: Map<String, String>): DockConfig {
        val restored = DockPolicyCodec.fromMap(map)
        save(restored)
        return restored
    }
}

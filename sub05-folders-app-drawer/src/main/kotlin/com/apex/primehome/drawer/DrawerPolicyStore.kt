package com.apex.primehome.drawer

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class DrawerPolicyStore(context: Context, prefsName: String = "apex_drawer_policy") {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    private val _config = MutableStateFlow(load())
    val config: StateFlow<DrawerPolicyConfig> = _config.asStateFlow()

    fun load(): DrawerPolicyConfig {
        val raw = HashMap<String, String>()
        for ((k, v) in prefs.all) {
            if (v != null) raw[k] = v.toString()
        }
        return DrawerPolicyCodec.fromMap(raw)
    }

    fun save(config: DrawerPolicyConfig) {
        val encoded = DrawerPolicyCodec.toMap(config)
        val editor = prefs.edit()
        for ((k, v) in encoded) editor.putString(k, v)
        editor.apply()
        _config.value = config
    }

    fun exportBackupMap(): Map<String, String> = DrawerPolicyCodec.toMap(_config.value)

    fun importBackupMap(map: Map<String, String>): DrawerPolicyConfig {
        val restored = DrawerPolicyCodec.fromMap(map)
        save(restored)
        return restored
    }
}

package com.apex.primehome.theme

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ThemePolicyStore(context: Context, prefsName: String = "apex_theme_policy") {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    private val _config = MutableStateFlow(load())
    val config: StateFlow<ThemePolicyConfig> = _config.asStateFlow()

    fun load(): ThemePolicyConfig {
        val raw = HashMap<String, String>()
        for ((k, v) in prefs.all) {
            if (v != null) raw[k] = v.toString()
        }
        return ThemePolicyCodec.fromMap(raw)
    }

    fun save(config: ThemePolicyConfig) {
        val encoded = ThemePolicyCodec.toMap(config)
        val editor = prefs.edit()
        for ((k, v) in encoded) editor.putString(k, v)
        editor.apply()
        _config.value = config
    }

    fun exportBackupMap(): Map<String, String> = ThemePolicyCodec.toMap(_config.value)

    fun importBackupMap(map: Map<String, String>): ThemePolicyConfig {
        val restored = ThemePolicyCodec.fromMap(map)
        save(restored)
        return restored
    }
}

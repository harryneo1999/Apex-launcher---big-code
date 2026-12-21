package com.apex.primehome.widgets

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class WidgetPolicyStore(context: Context, prefsName: String = "apex_widget_policy") {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    private val _config = MutableStateFlow(load())
    val config: StateFlow<WidgetPolicyConfig> = _config.asStateFlow()

    fun load(): WidgetPolicyConfig {
        val raw = HashMap<String, String>()
        for ((k, v) in prefs.all) {
            if (v != null) raw[k] = v.toString()
        }
        return WidgetPolicyCodec.fromMap(raw)
    }

    fun save(config: WidgetPolicyConfig) {
        val encoded = WidgetPolicyCodec.toMap(config)
        val editor = prefs.edit()
        for ((k, v) in encoded) editor.putString(k, v)
        editor.apply()
        _config.value = config
    }

    fun exportBackupMap(): Map<String, String> = WidgetPolicyCodec.toMap(_config.value)

    fun importBackupMap(map: Map<String, String>): WidgetPolicyConfig {
        val restored = WidgetPolicyCodec.fromMap(map)
        save(restored)
        return restored
    }
}

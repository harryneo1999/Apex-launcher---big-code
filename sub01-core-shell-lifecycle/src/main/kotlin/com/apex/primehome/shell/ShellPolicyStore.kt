package com.apex.primehome.shell

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ShellPolicyStore(context: Context, prefsName: String = "apex_shell_policy") {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)

    private val _policy = MutableStateFlow(load())
    val policy: StateFlow<ShellPolicy> = _policy.asStateFlow()

    fun load(): ShellPolicy {
        val raw = HashMap<String, String>()
        for ((k, v) in prefs.all) {
            if (v != null) raw[k] = v.toString()
        }
        return ShellPolicyCodec.fromMap(raw)
    }

    fun save(policy: ShellPolicy) {
        val encoded = ShellPolicyCodec.toMap(policy)
        val editor = prefs.edit()
        for ((k, v) in encoded) {
            editor.putString(k, v)
        }
        editor.apply()
        _policy.value = policy
    }

    fun update(transform: (ShellPolicy) -> ShellPolicy): ShellPolicy {
        val next = transform(_policy.value)
        save(next)
        return next
    }

    fun reset(): ShellPolicy {
        val defaults = ShellPolicy()
        prefs.edit().clear().apply()
        save(defaults)
        return defaults
    }

    fun exportBackupMap(): Map<String, String> = ShellPolicyCodec.toMap(_policy.value)

    fun importBackupMap(map: Map<String, String>): ShellPolicy {
        val restored = ShellPolicyCodec.fromMap(map)
        save(restored)
        return restored
    }
}

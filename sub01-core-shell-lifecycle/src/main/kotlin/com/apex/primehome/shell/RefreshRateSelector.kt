package com.apex.primehome.shell

import kotlin.math.abs

/**
 * Pure Kotlin refresh-rate selection logic (decoupled from Android Window/Display for unit testing).
 */
object RefreshRateSelector {

    fun select(
        supportedHz: List<Float>,
        targetHz: Float,
        preferHighest: Boolean,
        thermalAdaptive: Boolean,
        thermalState: ThermalState
    ): Float {
        val valid = supportedHz.filter { it.isFinite() && it > 0f }.distinct().sorted()
        if (valid.isEmpty()) return 60f

        val thermalCap = if (!thermalAdaptive) {
            Float.MAX_VALUE
        } else {
            when (thermalState) {
                ThermalState.NONE, ThermalState.LIGHT -> Float.MAX_VALUE
                ThermalState.MODERATE -> 90f
                ThermalState.SEVERE, ThermalState.CRITICAL, ThermalState.EMERGENCY, ThermalState.SHUTDOWN -> 60f
            }
        }

        val effectiveTarget = minOf(targetHz.coerceAtLeast(30f), thermalCap)
        val underCap = valid.filter { it <= thermalCap + 0.5f }
        val pool = if (underCap.isNotEmpty()) underCap else listOf(valid.first())

        if (preferHighest) {
            val withinTarget = pool.filter { it <= effectiveTarget + 0.5f }
            if (withinTarget.isNotEmpty()) return withinTarget.max()
        }
        return pool.minByOrNull { abs(it - effectiveTarget) } ?: pool.first()
    }
}

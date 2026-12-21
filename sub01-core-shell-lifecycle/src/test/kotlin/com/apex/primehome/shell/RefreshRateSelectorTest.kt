package com.apex.primehome.shell

import org.junit.Assert.assertEquals
import org.junit.Test

class RefreshRateSelectorTest {

    @Test
    fun `prefers highest rate up to target under normal thermals`() {
        val chosen = RefreshRateSelector.select(
            supportedHz = listOf(60f, 90f, 120f, 144f),
            targetHz = 120f,
            preferHighest = true,
            thermalAdaptive = true,
            thermalState = ThermalState.NONE
        )
        assertEquals(120f, chosen, 0.01f)
    }

    @Test
    fun `steps down to 90Hz under moderate thermal pressure and 60Hz under severe`() {
        val mod = RefreshRateSelector.select(
            supportedHz = listOf(60f, 90f, 120f),
            targetHz = 120f,
            preferHighest = true,
            thermalAdaptive = true,
            thermalState = ThermalState.MODERATE
        )
        assertEquals(90f, mod, 0.01f)

        val sev = RefreshRateSelector.select(
            supportedHz = listOf(60f, 90f, 120f),
            targetHz = 120f,
            preferHighest = true,
            thermalAdaptive = true,
            thermalState = ThermalState.SEVERE
        )
        assertEquals(60f, sev, 0.01f)
    }

    @Test
    fun `falls back to 60Hz when supported list is empty`() {
        val chosen = RefreshRateSelector.select(
            supportedHz = emptyList(),
            targetHz = 120f,
            preferHighest = true,
            thermalAdaptive = true,
            thermalState = ThermalState.NONE
        )
        assertEquals(60f, chosen, 0.01f)
    }
}

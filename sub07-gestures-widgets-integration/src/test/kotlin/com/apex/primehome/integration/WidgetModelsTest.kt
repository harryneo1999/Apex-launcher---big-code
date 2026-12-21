package com.apex.primehome.integration

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetModelsTest {

    @Test(expected = IllegalArgumentException::class)
    fun `rejects non-positive appWidgetId`() {
        WidgetPlacement(0, "com.pkg", "Cls", 0, 0, 0, 2, 2)
    }

    @Test
    fun `constructs valid GridBounds and constraints`() {
        val b = GridBounds(columns = 5, rows = 6)
        val c = WidgetResizeConstraints(minSpanX = 2, minSpanY = 1)
        assertEquals(5, b.columns)
        assertEquals(2, c.minSpanX)
    }
}

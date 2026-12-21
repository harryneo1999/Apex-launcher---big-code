package com.apex.primehome.dock

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class MicroResultEvaluatorTest {

    @Test
    fun `evaluates arithmetic with operator precedence and parentheses`() {
        val res = MicroResultEvaluator.evaluateArithmetic("(2 + 3) * 4 - 2")
        assertNotNull(res)
        assertEquals("18", res!!.title)
    }

    @Test
    fun `returns null on division by zero`() {
        assertNull(MicroResultEvaluator.evaluateArithmetic("10 / 0"))
    }

    @Test
    fun `evaluates unit conversions and direct urls`() {
        val res = MicroResultEvaluator.evaluateConversion("100 c to f")
        assertNotNull(res)
        assertEquals("212 f", res!!.title)

        val url = MicroResultEvaluator.evaluateDirectUrl("example.com/docs")
        assertNotNull(url)
        assertEquals("https://example.com/docs", url!!.targetUri)
    }
}

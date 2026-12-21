package com.apex.primehome.theme

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayInputStream

class AppFilterParserTest {

    @Test
    fun `parses ComponentInfo mappings, scale, and masks`() {
        val xml = """
            <resources>
                <iconback img1="icon_back" />
                <scale factor="0.88" />
                <item component="ComponentInfo{com.example.app/com.example.app.MainActivity}" drawable="ic_example" />
            </resources>
        """.trimIndent()
        val mapping = AppFilterParser.parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
        assertEquals("ic_example", mapping.componentMappings["com.example.app/com.example.app.MainActivity"])
        assertEquals(0.88f, mapping.scaleFactor, 0.001f)
        assertEquals(listOf("icon_back"), mapping.maskDrawables)
    }

    @Test(expected = Exception::class)
    fun `rejects malformed appfilter xml`() {
        AppFilterParser.parse(ByteArrayInputStream("<resources><item".toByteArray(Charsets.UTF_8)))
    }
}

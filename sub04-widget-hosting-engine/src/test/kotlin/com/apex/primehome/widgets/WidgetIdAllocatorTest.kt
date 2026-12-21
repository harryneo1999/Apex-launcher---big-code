package com.apex.primehome.widgets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetIdAllocatorTest {

    @Test
    fun `allocates unique positive ids avoiding collisions`() {
        val alloc = WidgetIdAllocator(host = null)
        val existing = setOf(10_000, 10_001)
        val id = alloc.allocateId(existing)
        assertTrue(id > 0 && id !in existing)
    }

    @Test
    fun `detects orphan ids not referenced by hosted records`() {
        val alloc = WidgetIdAllocator(host = null)
        val records = listOf(
            HostedWidgetRecord("w1", 101, "pkg/.W1", "p0", 0, 0, 2, 2)
        )
        val orphans = alloc.findOrphans(listOf(101, 102, 103), records)
        assertEquals(listOf(102, 103), orphans)
    }
}

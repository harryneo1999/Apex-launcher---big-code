package com.apex.primehome.shell

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BackupOrchestratorTest {

    @Test
    fun `exports, verifies, and rejects tampered backup envelopes`() {
        val tmp = File.createTempFile("shell_backup", ".txt")
        try {
            val orch = BackupOrchestrator()
            val sections = listOf(
                SectionSnapshot("drawer", mapOf("columns" to "5")),
                SectionSnapshot("gestures", mapOf("SWIPE_UP" to "open_drawer"))
            )
            val exp = orch.exportToFile(tmp, sections)
            assertTrue(exp.ok)

            val plan = orch.parseAndVerify(tmp)
            assertTrue(plan.valid)
            assertEquals(2, plan.sections.size)

            val raw = tmp.readText().replace("columns=5", "columns=6")
            tmp.writeText(raw)
            val tampered = orch.parseAndVerify(tmp)
            assertFalse(tampered.valid)
        } finally {
            tmp.delete()
        }
    }
}

package com.apex.primehome.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupManifestCodecTest {

    @Test
    fun `computes deterministic sha256 and detects tampering`() {
        val sections = listOf(
            BackupSectionPayload("theme", mapOf("accentHex" to "#FF67A3FF")),
            BackupSectionPayload("grid", mapOf("columns" to "5"))
        )
        val bundle = BackupManifestCodec.buildBundle(sections, appVersionName = "1.0.0", createdAtMs = 1234L)
        assertTrue(BackupManifestCodec.verifyChecksum(bundle))

        val tampered = bundle.copy(
            sections = listOf(BackupSectionPayload("grid", mapOf("columns" to "6")))
        )
        assertFalse(BackupManifestCodec.verifyChecksum(tampered))
        assertEquals(2, bundle.manifest.sections.size)
    }
}

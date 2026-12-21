package com.apex.primehome.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BackupArchiveSecurityTest {

    @Test(expected = IOException::class)
    fun `rejects zip slip traversal entries`() {
        val tmp = File.createTempFile("slip_test", ".zip")
        try {
            ZipOutputStream(tmp.outputStream()).use { zip ->
                zip.putNextEntry(ZipEntry("../evil.properties"))
                zip.write("a=1".toByteArray())
                zip.closeEntry()
            }
            BackupArchiveManager().readArchive(tmp)
        } finally {
            tmp.delete()
        }
    }

    @Test
    fun `strict checksum aborts restore while dryRun reports diff`() {
        val bundle = BackupManifestCodec.buildBundle(
            sections = listOf(BackupSectionPayload("theme", mapOf("accentHex" to "#FF112233"))),
            appVersionName = "1.0.0",
            createdAtMs = 1L
        )
        val tampered = bundle.copy(manifest = bundle.manifest.copy(sha256Hex = "deadbeef"))
        val mgr = BackupArchiveManager()

        val dry = mgr.dryRunRestore(tampered, currentBySection = mapOf("theme" to mapOf("accentHex" to "#FF67A3FF")))
        assertFalse(dry.validChecksum)
        assertEquals(setOf("accentHex"), dry.diffs.first().changedKeys)

        var restored = false
        val report = mgr.restoreFromBundle(tampered, strictChecksum = true) { restored = true }
        assertFalse(report.validChecksum)
        assertFalse(restored)
        assertTrue(report.warnings.any { it.contains("aborted", ignoreCase = true) })
    }
}

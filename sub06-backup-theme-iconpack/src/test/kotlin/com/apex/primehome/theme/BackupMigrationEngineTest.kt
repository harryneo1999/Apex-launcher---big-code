package com.apex.primehome.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupMigrationEngineTest {

    @Test
    fun `migrates legacy theme section, computes diffs, and reports warnings`() {
        val legacy = BackupBundle(
            manifest = BackupManifest(
                formatVersion = 0,
                createdAtMs = 1L,
                appVersionName = "0.9",
                sections = listOf("theme"),
                sha256Hex = "unused"
            ),
            sections = listOf(BackupSectionPayload("theme", mapOf("themeMode" to "AMOLED")))
        )
        val (migrated, warnings) = BackupMigrationEngine.migrateBundle(legacy)
        assertEquals(BackupManifest.CURRENT_FORMAT_VERSION, migrated.manifest.formatVersion)
        assertEquals("1", migrated.sections.first().entries["schemaVersion"])
        assertTrue(warnings.isNotEmpty())

        val diffs = BackupMigrationEngine.computeDiffs(
            incoming = migrated.sections,
            currentBySection = mapOf("theme" to mapOf("themeMode" to "DARK", "oldKey" to "1"))
        )
        assertEquals(setOf("schemaVersion"), diffs.first().addedKeys)
        assertEquals(setOf("themeMode"), diffs.first().changedKeys)
        assertEquals(setOf("oldKey"), diffs.first().removedKeys)
    }
}

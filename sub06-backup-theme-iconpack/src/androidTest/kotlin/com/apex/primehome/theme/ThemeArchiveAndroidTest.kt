package com.apex.primehome.theme

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ThemeArchiveAndroidTest {

    @Test
    fun writesReadsAndVerifiesBackupArchive() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val store = ThemePolicyStore(ctx, prefsName = "test_theme_policy")
        val cfg = ThemePolicyConfig(themeMode = ThemeMode.DARK, accentHex = "#FF67A3FF")
        store.save(cfg)

        val bundle = BackupManifestCodec.buildBundle(
            sections = listOf(BackupSectionPayload("theme", store.exportBackupMap())),
            appVersionName = "1.0.0",
            createdAtMs = 999L
        )
        val archiveFile = File(ctx.cacheDir, "test_backup.zip")
        val mgr = BackupArchiveManager()
        mgr.writeArchive(archiveFile, bundle)

        val read = mgr.readArchive(archiveFile)
        val dry = mgr.dryRunRestore(read)
        assertTrue(dry.validChecksum)

        val restoredSections = ArrayList<String>()
        val report = mgr.restoreFromBundle(read) { restoredSections += it.sectionId }
        assertTrue(report.validChecksum)
        assertEquals(listOf("theme"), restoredSections)
        archiveFile.delete()
    }
}

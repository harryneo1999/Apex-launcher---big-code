package com.apex.primehome.shell

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ShellSmokeAndroidTest {

    @Test
    fun writesAndVerifiesSnapshotInCacheDir() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(ctx.cacheDir, "shell_smoke.env")
        val adapter = ShellBackupAdapter(ctx)
        val res = adapter.exportBundle(file)
        assertTrue(res.ok)
        assertTrue(BackupOrchestrator().parseAndVerify(file).valid)
        file.delete()
    }
}

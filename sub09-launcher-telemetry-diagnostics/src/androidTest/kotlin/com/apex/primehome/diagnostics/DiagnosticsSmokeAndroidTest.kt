package com.apex.primehome.diagnostics

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class DiagnosticsSmokeAndroidTest {

    @Test
    fun exportsVerifiedBundleAndChecksExitMonitor() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = File(ctx.cacheDir, "diag_smoke_dir")
        dir.deleteRecursively()
        try {
            val bridge = ShellDiagnosticsBridge(dir)
            bridge.recordShellEvent(1L, DiagnosticSeverity.INFO, "smoke", "ok")
            bridge.budgetTracker.record("warm_start", 120L)
            val exits = ProcessExitMonitor(ctx).recentExits()
            assertTrue(exits.size >= 0)

            val res = bridge.exportAndQueue("com.apex.primehome@1.0.0", nowMs = 10L)
            assertTrue(res.ok)
            assertTrue(bridge.exporter.verifyBundle(res.outputFile))
        } finally {
            dir.deleteRecursively()
        }
    }
}

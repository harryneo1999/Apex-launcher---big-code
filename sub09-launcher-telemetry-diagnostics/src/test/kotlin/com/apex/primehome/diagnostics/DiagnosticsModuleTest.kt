package com.apex.primehome.diagnostics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files
import java.util.concurrent.Executors

class DiagnosticsModuleTest {

    @Test
    fun `ring buffer bounds capacity, stays thread-safe, and redacts PII`() {
        val buf = DiagnosticRingBuffer(capacity = 50, strictRedaction = true)
        val pool = Executors.newFixedThreadPool(4)
        try {
            val tasks = (1..200).map { i ->
                pool.submit {
                    buf.record(
                        i.toLong(),
                        DiagnosticSeverity.INFO,
                        "net",
                        "user@example.com token=secret123 ip=10.0.0.5 path=/data/user/0/app"
                    )
                }
            }
            tasks.forEach { it.get() }
        } finally {
            pool.shutdown()
        }
        assertEquals(50, buf.size())
        val dump = buf.toCanonicalDump()
        assertFalse(dump.contains("secret123"))
        assertFalse(dump.contains("10.0.0.5"))
        assertTrue(dump.contains("/data/<app>"))
    }

    @Test
    fun `rotating log store enforces size and file quotas`() {
        val dir = Files.createTempDirectory("rot_logs").toFile()
        try {
            val store = RotatingLogStore(dir, maxFileBytes = 120L, maxFiles = 3, maxTotalBytes = 360L)
            repeat(40) { i -> store.appendLine("entry-$i-aaaaaaaaaaaaaaaaaaaaaaaaaa") }
            assertTrue(store.totalBytes() <= 360L)
            assertTrue(store.readAllLines().isNotEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `bundle exporter verifies sha256 and upload queue retries with backoff`() {
        val dir = Files.createTempDirectory("diag_bridge").toFile()
        try {
            val bridge = ShellDiagnosticsBridge(dir)
            bridge.recordShellEvent(100L, DiagnosticSeverity.INFO, "shell", "ready")
            bridge.budgetTracker.record("cold_start", 800L)

            val res = bridge.exportAndQueue("com.apex.primehome@1.0.0", nowMs = 1000L)
            assertTrue(res.ok)
            assertTrue(bridge.exporter.verifyBundle(res.outputFile))
            assertEquals(1, bridge.uploadQueue.pendingCount())

            // Fail first upload -> stays queued with backoff
            assertEquals(0, bridge.uploadQueue.drainDue(1000L, object : BundleUploader {
                override fun upload(file: File): Boolean = false
            }))
            assertEquals(1, bridge.uploadQueue.pendingCount())

            // Succeed after backoff -> drained
            assertEquals(1, bridge.uploadQueue.drainDue(20_000L, object : BundleUploader {
                override fun upload(file: File): Boolean = true
            }))
            assertEquals(0, bridge.uploadQueue.pendingCount())
        } finally {
            dir.deleteRecursively()
        }
    }
}

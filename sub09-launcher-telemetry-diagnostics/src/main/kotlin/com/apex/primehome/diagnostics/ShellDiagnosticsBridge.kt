package com.apex.primehome.diagnostics

import java.io.File

/**
 * Integrates Module 9 telemetry with Module 8 shell summaries, rotating logs, and bundle exports.
 */
class ShellDiagnosticsBridge(
    private val baseDir: File,
    val ringBuffer: DiagnosticRingBuffer = DiagnosticRingBuffer(capacity = 512),
    val budgetTracker: StartupBudgetTracker = StartupBudgetTracker()
) {
    val logStore = RotatingLogStore(File(baseDir, "logs"))
    val crashController = CrashCaptureController(
        reportFile = File(baseDir, "crash_latest.txt"),
        ringBuffer = ringBuffer,
        logStore = logStore
    )
    val exporter = DiagnosticsBundleExporter(ringBuffer, budgetTracker, crashController, logStore)
    val uploadQueue = DiagnosticsUploadQueue(File(baseDir, "upload_queue"))

    fun recordShellEvent(
        timestampMs: Long,
        severity: DiagnosticSeverity,
        tag: String,
        message: String
    ) {
        ringBuffer.record(timestampMs, severity, tag, message)
        logStore.appendLine("$timestampMs|${severity.name}|$tag|$message")
    }

    fun exportAndQueue(shellSummary: String, nowMs: Long = System.currentTimeMillis()): DiagnosticsExportResult {
        val bundle = File(baseDir, "exports/diag_$nowMs.bundle")
        val res = exporter.export(bundle, shellSummary)
        if (res.ok) uploadQueue.enqueue(bundle, nowMs)
        return res
    }
}

package com.apex.primehome.diagnostics

import java.io.File

/**
 * Chains Thread.UncaughtExceptionHandler to record a bounded, redacted crash report
 * into both a rotating log store and the latest crash file before OS termination.
 */
class CrashCaptureController(
    private val reportFile: File,
    private val ringBuffer: DiagnosticRingBuffer,
    private val logStore: RotatingLogStore? = null,
    private val clockMs: () -> Long = { System.currentTimeMillis() }
) : Thread.UncaughtExceptionHandler {

    private var previousHandler: Thread.UncaughtExceptionHandler? = null
    private var installed = false

    @Synchronized
    fun install() {
        if (installed) return
        previousHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler(this)
        installed = true
    }

    @Synchronized
    fun uninstall() {
        if (!installed) return
        if (Thread.getDefaultUncaughtExceptionHandler() === this) {
            Thread.setDefaultUncaughtExceptionHandler(previousHandler)
        }
        previousHandler = null
        installed = false
    }

    override fun uncaughtException(t: Thread, e: Throwable) {
        val now = clockMs()
        val safeStack = LogRedactor.sanitize(e.stackTraceToString().lines().take(40).joinToString("\n"), true)
        ringBuffer.record(
            timestampMs = now,
            severity = DiagnosticSeverity.FATAL,
            tag = "UncaughtException",
            message = "${e::class.java.name}: ${e.message.orEmpty()}",
            attributes = mapOf("thread" to t.name)
        )
        val record = buildString {
            appendLine("timestampMs=$now")
            appendLine("thread=${t.name}")
            appendLine("exception=${e::class.java.name}")
            appendLine("recentEvents=${ringBuffer.size()}")
            appendLine(safeStack)
        }
        runCatching {
            logStore?.appendLine("FATAL|${e::class.java.name}|thread=${t.name}")
            reportFile.parentFile?.mkdirs()
            val tmp = File(reportFile.parentFile, "${reportFile.name}.tmp")
            tmp.writeText(record, Charsets.UTF_8)
            if (reportFile.exists()) reportFile.delete()
            tmp.renameTo(reportFile)
        }
        previousHandler?.uncaughtException(t, e)
    }

    fun readLastCrashReport(): String? =
        if (reportFile.exists() && reportFile.isFile) reportFile.readText(Charsets.UTF_8) else null

    fun clearCrashReport() {
        if (reportFile.exists()) reportFile.delete()
    }
}

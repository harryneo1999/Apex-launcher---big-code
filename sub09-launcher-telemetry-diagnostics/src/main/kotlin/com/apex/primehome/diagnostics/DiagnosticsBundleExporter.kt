package com.apex.primehome.diagnostics

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

data class DiagnosticsExportResult(
    val ok: Boolean,
    val outputFile: File,
    val sha256Hex: String,
    val eventCount: Int,
    val violationCount: Int,
    val error: String? = null
)

/**
 * Exports a SHA-256 verified diagnostics bundle atomically.
 */
class DiagnosticsBundleExporter(
    private val ringBuffer: DiagnosticRingBuffer,
    private val budgetTracker: StartupBudgetTracker,
    private val crashController: CrashCaptureController? = null,
    private val logStore: RotatingLogStore? = null
) {

    fun export(outputFile: File, shellSummary: String = ""): DiagnosticsExportResult = runCatching {
        val events = ringBuffer.snapshot()
        val budgets = budgetTracker.measurements()
        val violations = budgetTracker.violations()
        val persistedLines = logStore?.readAllLines(maxLines = 500).orEmpty()

        val body = buildString {
            appendLine("schema=2")
            appendLine("shellSummary=${LogRedactor.sanitize(shellSummary, true)}")
            appendLine("eventCount=${events.size}")
            appendLine("budgetViolations=${violations.size}")
            appendLine("[budgets]")
            budgets.forEach { appendLine("${it.phase}=${it.durationMs}ms/${it.budgetMs}ms(ok=${it.withinBudget})") }
            appendLine("[events]")
            events.forEach { appendLine(it.toCanonicalLine()) }
            if (persistedLines.isNotEmpty()) {
                appendLine("[rotating_logs]")
                persistedLines.forEach { appendLine(it) }
            }
            val crash = crashController?.readLastCrashReport()
            if (!crash.isNullOrBlank()) {
                appendLine("[last_crash]")
                appendLine(LogRedactor.sanitize(crash, true))
            }
        }

        val sha = sha256Hex(body)
        val payload = "sha256=$sha
$body"
        val parent = outputFile.parentFile ?: File(".")
        parent.mkdirs()
        val tmp = File.createTempFile(".apex_diag_", ".tmp", parent)
        try {
            tmp.writeText(payload, Charsets.UTF_8)
            runCatching {
                Files.move(
                    tmp.toPath(),
                    outputFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
                )
            }.recoverCatching {
                Files.move(tmp.toPath(), outputFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }.getOrThrow()
        } finally {
            if (tmp.exists()) tmp.delete()
        }

        DiagnosticsExportResult(true, outputFile, sha, events.size, violations.size)
    }.getOrElse { ex ->
        DiagnosticsExportResult(false, outputFile, "", 0, 0, ex.message ?: "export failed")
    }

    fun verifyBundle(file: File): Boolean {
        if (!file.exists() || !file.isFile) return false
        val lines = file.readText(Charsets.UTF_8).lines()
        val expected = lines.firstOrNull()?.removePrefix("sha256=")?.trim().orEmpty()
        if (expected.isBlank() || lines.size < 2) return false
        val body = lines.drop(1).joinToString("\n")
        return sha256Hex(body).equals(expected, ignoreCase = true)
    }

    private fun sha256Hex(input: String): String =
        MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
}

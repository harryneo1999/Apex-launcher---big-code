package com.apex.primehome.shell

import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

data class SectionSnapshot(
    val sectionId: String,
    val entries: Map<String, String>
)

data class ExportResult(
    val ok: Boolean,
    val targetFile: File,
    val sha256Hex: String,
    val sectionCounts: Map<String, Int>,
    val error: String? = null
)

data class ImportPlan(
    val valid: Boolean,
    val sections: List<SectionSnapshot>,
    val error: String? = null
)

/**
 * Coordinates canonical multi-section backup export/import envelopes with atomic writes.
 */
class BackupOrchestrator {

    fun buildEnvelope(sections: List<SectionSnapshot>): Pair<String, String> {
        val canonical = sections.sortedBy { it.sectionId }.joinToString("\n---\n") { sec ->
            val rows = sec.entries.toSortedMap().entries.joinToString("\n") { (k, v) ->
                "${escape(k)}=${escape(v)}"
            }
            "[${escape(sec.sectionId)}]\n$rows"
        }
        val sha = sha256Hex(canonical)
        val envelope = buildString {
            appendLine("schema=1")
            appendLine("sha256=$sha")
            appendLine(canonical)
        }
        return envelope to sha
    }

    fun exportToFile(targetFile: File, sections: List<SectionSnapshot>): ExportResult {
        return runCatching {
            val (envelope, sha) = buildEnvelope(sections)
            val parent = targetFile.parentFile ?: File(".")
            parent.mkdirs()
            val tempFile = File.createTempFile(".apex_backup_", ".tmp", parent)
            try {
                tempFile.writeText(envelope, Charsets.UTF_8)
                runCatching {
                    Files.move(
                        tempFile.toPath(),
                        targetFile.toPath(),
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE
                    )
                }.recoverCatching {
                    Files.move(tempFile.toPath(), targetFile.toPath(), StandardCopyOption.REPLACE_EXISTING)
                }.getOrThrow()
            } finally {
                if (tempFile.exists()) tempFile.delete()
            }
            ExportResult(
                ok = true,
                targetFile = targetFile,
                sha256Hex = sha,
                sectionCounts = sections.associate { it.sectionId to it.entries.size }
            )
        }.getOrElse { ex ->
            ExportResult(
                ok = false,
                targetFile = targetFile,
                sha256Hex = "",
                sectionCounts = emptyMap(),
                error = ex.message ?: "export failed"
            )
        }
    }

    fun parseAndVerify(sourceFile: File): ImportPlan {
        if (!sourceFile.exists() || !sourceFile.isFile) {
            return ImportPlan(valid = false, sections = emptyList(), error = "Backup file missing")
        }
        val text = sourceFile.readText(Charsets.UTF_8)
        val lines = text.lines()
        val expectedSha = lines.firstOrNull { it.startsWith("sha256=") }?.removePrefix("sha256=")?.trim().orEmpty()
        val sepIndex = lines.indexOfFirst { it.startsWith("[") }
        if (expectedSha.isBlank() || sepIndex < 0) {
            return ImportPlan(valid = false, sections = emptyList(), error = "Malformed backup envelope")
        }

        val body = lines.subList(sepIndex, lines.size).joinToString("\n")
        val actualSha = sha256Hex(body)
        if (!actualSha.equals(expectedSha, ignoreCase = true)) {
            return ImportPlan(valid = false, sections = emptyList(), error = "Checksum mismatch")
        }

        val blocks = body.split("\n---\n")
        val sections = ArrayList<SectionSnapshot>(blocks.size)
        for (block in blocks) {
            val blockLines = block.lines()
            val header = blockLines.firstOrNull()?.trim().orEmpty()
            if (!header.startsWith("[") || !header.endsWith("]")) continue
            val sectionId = unescape(header.substring(1, header.length - 1))
            val entries = LinkedHashMap<String, String>()
            for (row in blockLines.drop(1)) {
                val eq = row.indexOf('=')
                if (eq <= 0) continue
                entries[unescape(row.substring(0, eq))] = unescape(row.substring(eq + 1))
            }
            sections += SectionSnapshot(sectionId = sectionId, entries = entries)
        }
        return ImportPlan(valid = true, sections = sections)
    }

    private fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    private fun escape(s: String): String =
        s.replace("\\", "\\\\").replace("=", "%3D").replace("[", "%5B").replace("]", "%5D").replace("\n", "%0A")

    private fun unescape(s: String): String =
        s.replace("%0A", "\n").replace("%5D", "]").replace("%5B", "[").replace("%3D", "=").replace("\\\\", "\\")
}

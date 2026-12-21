package com.apex.primehome.theme

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

/**
 * Reads and writes self-verifying ZIP backup archives with ZIP-slip, entry-count,
 * and decompression-bomb guards plus dry-run diff reporting.
 */
class BackupArchiveManager(
    private val maxEntries: Int = 64,
    private val maxTotalUncompressedBytes: Long = 8L * 1024L * 1024L
) {

    fun writeArchive(targetFile: File, bundle: BackupBundle) {
        targetFile.parentFile?.mkdirs()
        ZipOutputStream(targetFile.outputStream().buffered()).use { zip ->
            val manifestLines = buildString {
                appendLine("formatVersion=${bundle.manifest.formatVersion}")
                appendLine("createdAtMs=${bundle.manifest.createdAtMs}")
                appendLine("appVersionName=${bundle.manifest.appVersionName}")
                appendLine("sha256Hex=${bundle.manifest.sha256Hex}")
                appendLine("sections=${bundle.manifest.sections.joinToString(",")}")
            }
            writeEntry(zip, "manifest.properties", manifestLines)

            for (sec in bundle.sections) {
                val safeId = sanitizeEntryName(sec.sectionId)
                val content = sec.entries.toSortedMap().entries.joinToString("\n") { (k, v) ->
                    "${escape(k)}=${escape(v)}"
                }
                writeEntry(zip, "section_${safeId}.properties", content)
            }
        }
    }

    fun readArchive(sourceFile: File): BackupBundle {
        var formatVersion = BackupManifest.CURRENT_FORMAT_VERSION
        var createdAtMs = 0L
        var appVersionName = ""
        var sha256Hex = ""
        var manifestSections = emptyList<String>()
        val sections = ArrayList<BackupSectionPayload>()
        var entryCount = 0
        var totalBytes = 0L

        ZipInputStream(sourceFile.inputStream().buffered()).use { zip ->
            var entry: ZipEntry? = zip.nextEntry
            while (entry != null) {
                entryCount++
                if (entryCount > maxEntries) {
                    throw IOException("Backup archive exceeds max entry limit ($maxEntries)")
                }
                val safeName = validateEntryName(entry.name)
                val text = readEntryBounded(zip, maxTotalUncompressedBytes - totalBytes)
                totalBytes += text.toByteArray(Charsets.UTF_8).size

                when {
                    safeName == "manifest.properties" -> {
                        val map = parseProps(text)
                        formatVersion = map["formatVersion"]?.toIntOrNull() ?: BackupManifest.CURRENT_FORMAT_VERSION
                        createdAtMs = map["createdAtMs"]?.toLongOrNull() ?: 0L
                        appVersionName = map["appVersionName"].orEmpty()
                        sha256Hex = map["sha256Hex"].orEmpty()
                        manifestSections = map["sections"].orEmpty().split(',').filter { it.isNotBlank() }
                    }
                    safeName.startsWith("section_") && safeName.endsWith(".properties") -> {
                        val id = safeName.removePrefix("section_").removeSuffix(".properties")
                        sections += BackupSectionPayload(sectionId = id, entries = parseProps(text))
                    }
                }
                zip.closeEntry()
                entry = zip.nextEntry
            }
        }

        if (sha256Hex.isBlank() && sections.isEmpty()) {
            throw IOException("Invalid or empty backup archive")
        }

        val manifest = BackupManifest(
            formatVersion = formatVersion,
            createdAtMs = createdAtMs,
            appVersionName = appVersionName,
            sections = manifestSections.ifEmpty { sections.map { it.sectionId } },
            sha256Hex = sha256Hex
        )
        return BackupBundle(manifest = manifest, sections = sections.sortedBy { it.sectionId })
    }

    fun dryRunRestore(
        bundle: BackupBundle,
        currentBySection: Map<String, Map<String, String>> = emptyMap()
    ): RestoreReport {
        val valid = BackupManifestCodec.verifyChecksum(bundle)
        val (migrated, warnings) = BackupMigrationEngine.migrateBundle(bundle)
        val diffs = BackupMigrationEngine.computeDiffs(migrated.sections, currentBySection)
        val allWarnings = warnings.toMutableList()
        if (!valid) allWarnings += "SHA-256 checksum mismatch detected in dry-run."
        return RestoreReport(
            validChecksum = valid,
            migratedFromVersion = bundle.manifest.formatVersion,
            restoredSections = emptyList(),
            diffs = diffs,
            warnings = allWarnings
        )
    }

    fun restoreFromBundle(
        bundle: BackupBundle,
        strictChecksum: Boolean = true,
        currentBySection: Map<String, Map<String, String>> = emptyMap(),
        onSectionRestore: (BackupSectionPayload) -> Unit
    ): RestoreReport {
        val valid = BackupManifestCodec.verifyChecksum(bundle)
        if (!valid && strictChecksum) {
            return RestoreReport(
                validChecksum = false,
                migratedFromVersion = bundle.manifest.formatVersion,
                restoredSections = emptyList(),
                diffs = emptyList(),
                warnings = listOf("SHA-256 checksum mismatch; restore aborted.")
            )
        }
        val (migrated, warnings) = BackupMigrationEngine.migrateBundle(bundle)
        val diffs = BackupMigrationEngine.computeDiffs(migrated.sections, currentBySection)
        val allWarnings = warnings.toMutableList()
        if (!valid) {
            allWarnings += "SHA-256 checksum mismatch ignored (strictChecksum=false)."
        }
        for (sec in migrated.sections) {
            onSectionRestore(sec)
        }
        return RestoreReport(
            validChecksum = valid,
            migratedFromVersion = bundle.manifest.formatVersion,
            restoredSections = migrated.sections.map { it.sectionId },
            diffs = diffs,
            warnings = allWarnings
        )
    }

    private fun validateEntryName(name: String): String {
        if (name.isBlank() || name.startsWith("/") || name.startsWith("\\") || name.contains("..")) {
            throw IOException("Unsafe ZIP entry path: $name")
        }
        return name
    }

    private fun sanitizeEntryName(id: String): String =
        id.replace(Regex("[^A-Za-z0-9._-]"), "_")

    private fun readEntryBounded(zip: ZipInputStream, remainingBudget: Long): String {
        if (remainingBudget <= 0L) throw IOException("Backup archive exceeded uncompressed budget")
        val out = ByteArrayOutputStream()
        val buf = ByteArray(4096)
        var readTotal = 0L
        while (true) {
            val n = zip.read(buf)
            if (n <= 0) break
            readTotal += n
            if (readTotal > remainingBudget) throw IOException("Backup entry exceeded uncompressed budget")
            out.write(buf, 0, n)
        }
        return out.toString(Charsets.UTF_8.name())
    }

    private fun writeEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(Charsets.UTF_8))
        zip.closeEntry()
    }

    private fun parseProps(text: String): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        for (line in text.lines()) {
            if (line.isBlank()) continue
            val idx = line.indexOf('=')
            if (idx <= 0) continue
            val k = unescape(line.substring(0, idx))
            val v = unescape(line.substring(idx + 1))
            map[k] = v
        }
        return map
    }

    private fun escape(s: String): String =
        s.replace("\\", "\\\\").replace("=", "%3D").replace("\n", "%0A")

    private fun unescape(s: String): String =
        s.replace("%0A", "\n").replace("%3D", "=").replace("\\\\", "\\")
}

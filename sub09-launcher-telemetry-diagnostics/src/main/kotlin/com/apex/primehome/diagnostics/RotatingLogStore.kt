package com.apex.primehome.diagnostics

import java.io.File

/**
 * Multi-file rotating log & crash store with bounded file size, retention count, and disk quota.
 */
class RotatingLogStore(
    private val directory: File,
    private val prefix: String = "diag",
    private val maxFileBytes: Long = 64L * 1024L,
    private val maxFiles: Int = 5,
    private val maxTotalBytes: Long = 256L * 1024L
) {
    init {
        require(maxFileBytes > 0) { "maxFileBytes must be > 0" }
        require(maxFiles > 0) { "maxFiles must be > 0" }
        require(maxTotalBytes >= maxFileBytes) { "maxTotalBytes must be >= maxFileBytes" }
    }

    private val lock = Any()

    fun appendLine(line: String): Boolean = synchronized(lock) {
        runCatching {
            directory.mkdirs()
            val clean = LogRedactor.sanitize(line, strictPii = true)
            val active = activeFile()
            if (active.exists() && active.length() + clean.length + 1 > maxFileBytes) {
                rotate()
            }
            File(directory, "${prefix}_0.log").appendText("$clean
", Charsets.UTF_8)
            enforceQuotas()
            true
        }.getOrElse { false }
    }

    fun readAllLines(maxLines: Int = 2000): List<String> = synchronized(lock) {
        if (!directory.exists()) return emptyList()
        val ordered = listFilesNewestFirst().reversed()
        val out = ArrayList<String>()
        for (file in ordered) {
            if (!file.isFile) continue
            val lines = runCatching { file.readLines(Charsets.UTF_8) }.getOrDefault(emptyList())
            for (line in lines) {
                if (line.isNotBlank()) out += line
                if (out.size >= maxLines) return out.takeLast(maxLines)
            }
        }
        out
    }

    fun totalBytes(): Long = synchronized(lock) {
        if (!directory.exists()) return 0L
        directory.listFiles()?.filter { it.isFile && it.name.startsWith(prefix) }?.sumOf { it.length() } ?: 0L
    }

    fun clear() = synchronized(lock) {
        if (!directory.exists()) return
        directory.listFiles()?.filter { it.isFile && it.name.startsWith(prefix) }?.forEach { it.delete() }
    }

    private fun activeFile(): File = File(directory, "${prefix}_0.log")

    private fun rotate() {
        for (i in maxFiles - 1 downTo 0) {
            val src = File(directory, "${prefix}_$i.log")
            if (!src.exists()) continue
            val dst = File(directory, "${prefix}_${i + 1}.log")
            if (i + 1 >= maxFiles) {
                src.delete()
            } else {
                if (dst.exists()) dst.delete()
                src.renameTo(dst)
            }
        }
    }

    private fun enforceQuotas() {
        val files = listFilesNewestFirst().toMutableList()
        while (files.size > maxFiles) {
            files.removeLast().delete()
        }
        var total = files.sumOf { it.length() }
        while (total > maxTotalBytes && files.size > 1) {
            val oldest = files.removeLast()
            total -= oldest.length()
            oldest.delete()
        }
    }

    private fun listFilesNewestFirst(): List<File> {
        if (!directory.exists()) return emptyList()
        return directory.listFiles()
            ?.filter { it.isFile && it.name.startsWith("${prefix}_") && it.name.endsWith(".log") }
            ?.sortedBy { file ->
                file.name.removePrefix("${prefix}_").removeSuffix(".log").toIntOrNull() ?: Int.MAX_VALUE
            }
            ?: emptyList()
    }
}

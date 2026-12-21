package com.apex.primehome.diagnostics

import java.io.File

data class PendingBundle(
    val file: File,
    val attempts: Int,
    val nextAttemptAtMs: Long
)

interface BundleUploader {
    fun upload(file: File): Boolean
}

/**
 * Bounded retry/backoff queue for shipping exported diagnostics bundles.
 */
class DiagnosticsUploadQueue(
    private val queueDir: File,
    private val maxQueueFiles: Int = 12,
    private val maxAttempts: Int = 5,
    private val baseBackoffMs: Long = 5_000L
) {
    private val lock = Any()

    fun enqueue(bundleFile: File, nowMs: Long = System.currentTimeMillis()): File? = synchronized(lock) {
        if (!bundleFile.exists() || !bundleFile.isFile) return null
        queueDir.mkdirs()
        val target = File(queueDir, "0_${nowMs}_${bundleFile.name}")
        bundleFile.copyTo(target, overwrite = true)
        pruneLocked()
        target
    }

    fun drainDue(nowMs: Long, uploader: BundleUploader): Int = synchronized(lock) {
        if (!queueDir.exists()) return 0
        val files = queueDir.listFiles()?.filter { it.isFile }?.sortedBy { it.name }.orEmpty()
        var shipped = 0
        for (file in files) {
            val parts = file.name.split("_", limit = 3)
            val attempts = parts.firstOrNull()?.toIntOrNull() ?: 0
            val dueAt = parts.getOrNull(1)?.toLongOrNull() ?: 0L
            if (dueAt > nowMs) continue

            if (uploader.upload(file)) {
                file.delete()
                shipped++
            } else {
                val nextAttempts = attempts + 1
                if (nextAttempts >= maxAttempts) {
                    file.delete()
                } else {
                    val backoff = baseBackoffMs * (1L shl (nextAttempts - 1).coerceAtMost(4))
                    val suffix = parts.getOrNull(2) ?: file.name
                    val renamed = File(queueDir, "${nextAttempts}_${nowMs + backoff}_$suffix")
                    file.renameTo(renamed)
                }
            }
        }
        shipped
    }

    fun pendingCount(): Int = synchronized(lock) {
        if (!queueDir.exists()) 0 else queueDir.listFiles()?.count { it.isFile } ?: 0
    }

    private fun pruneLocked() {
        val files = queueDir.listFiles()?.filter { it.isFile }?.sortedBy { it.name }?.toMutableList() ?: return
        while (files.size > maxQueueFiles) {
            files.removeAt(0).delete()
        }
    }
}

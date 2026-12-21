package com.apex.primehome.diagnostics

import android.app.ActivityManager
import android.content.Context
import android.os.Build

data class ProcessExitRecord(
    val timestampMs: Long,
    val reasonCode: Int,
    val description: String,
    val pssKb: Long
)

/**
 * Queries Android 11+ historical process exit reasons (ANR, LMK, crash, user request).
 */
class ProcessExitMonitor(private val context: Context) {

    fun recentExits(maxEntries: Int = 8): List<ProcessExitRecord> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return emptyList()
        val am = context.getSystemService(ActivityManager::class.java) ?: return emptyList()
        val reasons = runCatching {
            am.getHistoricalProcessExitReasons(context.packageName, 0, maxEntries)
        }.getOrElse { return emptyList() }

        return reasons.map { info ->
            ProcessExitRecord(
                timestampMs = info.timestamp,
                reasonCode = info.reason,
                description = LogRedactor.sanitize(info.description.orEmpty(), strictPii = true),
                pssKb = info.pss
            )
        }
    }
}

package com.apex.primehome.shell

import android.content.Context
import java.io.File

/**
 * Bridges SharedPreferences sections used across Modules 5–7 to [BackupOrchestrator].
 */
class ShellBackupAdapter(
    private val context: Context,
    private val orchestrator: BackupOrchestrator = BackupOrchestrator()
) {
    private val prefFiles = listOf(
        "drawer" to "apex_drawer_policy",
        "folders" to "apex_folders_store",
        "history" to "apex_drawer_history",
        "theme" to "apex_theme_policy",
        "gestures" to "apex_gesture_bindings",
        "widgets" to "apex_widget_placements"
    )

    fun captureSections(): List<SectionSnapshot> = prefFiles.map { (sectionId, prefsName) ->
        val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val entries = prefs.all.entries
            .filter { it.value != null }
            .associate { (k, v) -> k to v.toString() }
        SectionSnapshot(sectionId = sectionId, entries = entries)
    }

    fun exportBundle(targetFile: File): ExportResult =
        orchestrator.exportToFile(targetFile, captureSections())

    fun importBundle(sourceFile: File): ImportPlan {
        val plan = orchestrator.parseAndVerify(sourceFile)
        if (!plan.valid) return plan

        val sectionToPrefs = prefFiles.toMap()
        for (section in plan.sections) {
            val prefsName = sectionToPrefs[section.sectionId] ?: continue
            val editor = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
            editor.clear()
            for ((k, v) in section.entries) {
                editor.putString(k, v)
            }
            editor.apply()
        }
        return plan
    }
}

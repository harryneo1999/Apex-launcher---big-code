package com.apex.primehome.theme

data class BackupManifest(
    val formatVersion: Int = CURRENT_FORMAT_VERSION,
    val createdAtMs: Long,
    val appVersionName: String,
    val sections: List<String>,
    val sha256Hex: String
) {
    companion object {
        const val CURRENT_FORMAT_VERSION = 1
    }
}

data class BackupSectionPayload(
    val sectionId: String,
    val entries: Map<String, String>
)

data class BackupBundle(
    val manifest: BackupManifest,
    val sections: List<BackupSectionPayload>
)

data class SectionDiff(
    val sectionId: String,
    val addedKeys: Set<String>,
    val changedKeys: Set<String>,
    val removedKeys: Set<String>
)

data class RestoreReport(
    val validChecksum: Boolean,
    val migratedFromVersion: Int,
    val restoredSections: List<String>,
    val diffs: List<SectionDiff> = emptyList(),
    val warnings: List<String> = emptyList()
)

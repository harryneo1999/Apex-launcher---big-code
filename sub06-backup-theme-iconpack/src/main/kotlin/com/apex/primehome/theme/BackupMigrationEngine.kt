package com.apex.primehome.theme

/**
 * Normalizes, diffs, and migrates backup section payloads forward to the current schema.
 */
object BackupMigrationEngine {

    fun migrateBundle(bundle: BackupBundle): Pair<BackupBundle, List<String>> {
        val warnings = ArrayList<String>()
        val sourceVersion = bundle.manifest.formatVersion
        if (sourceVersion > BackupManifest.CURRENT_FORMAT_VERSION) {
            warnings += "Backup format v$sourceVersion is newer than supported v${BackupManifest.CURRENT_FORMAT_VERSION}; best-effort import applied."
        }

        val migratedSections = bundle.sections.map { sec ->
            val entries = sec.entries.toMutableMap()
            if (sec.sectionId == "theme" && !entries.containsKey("schemaVersion")) {
                entries["schemaVersion"] = ThemePolicyConfig.CURRENT_SCHEMA_VERSION.toString()
                warnings += "Migrated legacy theme section to schema v1."
            }
            BackupSectionPayload(sectionId = sec.sectionId, entries = entries)
        }

        val updatedManifest = bundle.manifest.copy(
            formatVersion = BackupManifest.CURRENT_FORMAT_VERSION,
            sections = migratedSections.map { it.sectionId }
        )
        return BackupBundle(manifest = updatedManifest, sections = migratedSections) to warnings
    }

    fun computeDiffs(
        incoming: List<BackupSectionPayload>,
        currentBySection: Map<String, Map<String, String>>
    ): List<SectionDiff> = incoming.map { sec ->
        val current = currentBySection[sec.sectionId].orEmpty()
        val added = sec.entries.keys - current.keys
        val removed = current.keys - sec.entries.keys
        val changed = sec.entries.keys.intersect(current.keys).filter { k -> sec.entries[k] != current[k] }.toSet()
        SectionDiff(
            sectionId = sec.sectionId,
            addedKeys = added,
            changedKeys = changed,
            removedKeys = removed
        )
    }
}

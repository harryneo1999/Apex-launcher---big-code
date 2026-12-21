package com.apex.primehome.theme

import java.security.MessageDigest

/**
 * Deterministic canonical serialization and SHA-256 checksum computation for backup bundles.
 */
object BackupManifestCodec {

    fun canonicalPayloadString(sections: List<BackupSectionPayload>): String =
        sections.sortedBy { it.sectionId }.joinToString("\n---\n") { sec ->
            val sortedEntries = sec.entries.toSortedMap().entries.joinToString("\n") { (k, v) ->
                "${escape(k)}=${escape(v)}"
            }
            "[section:${escape(sec.sectionId)}]\n$sortedEntries"
        }

    fun computeSha256Hex(payload: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(payload.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun buildBundle(
        sections: List<BackupSectionPayload>,
        appVersionName: String,
        createdAtMs: Long = System.currentTimeMillis()
    ): BackupBundle {
        val sorted = sections.sortedBy { it.sectionId }
        val checksum = computeSha256Hex(canonicalPayloadString(sorted))
        val manifest = BackupManifest(
            formatVersion = BackupManifest.CURRENT_FORMAT_VERSION,
            createdAtMs = createdAtMs,
            appVersionName = appVersionName,
            sections = sorted.map { it.sectionId },
            sha256Hex = checksum
        )
        return BackupBundle(manifest = manifest, sections = sorted)
    }

    fun verifyChecksum(bundle: BackupBundle): Boolean {
        val actual = computeSha256Hex(canonicalPayloadString(bundle.sections))
        return actual.equals(bundle.manifest.sha256Hex, ignoreCase = true)
    }

    private fun escape(s: String): String =
        s.replace("\\", "\\\\").replace("=", "%3D").replace("\n", "%0A")
}

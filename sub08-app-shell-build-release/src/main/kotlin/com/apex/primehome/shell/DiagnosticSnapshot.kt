package com.apex.primehome.shell

data class DiagnosticSnapshot(
    val capturedAtMs: Long,
    val release: ReleaseMetadata,
    val hostListening: Boolean,
    val sectionKeys: Map<String, Int>,
    val notes: List<String> = emptyList()
) {
    fun toCanonicalText(): String = buildString {
        appendLine("capturedAtMs=$capturedAtMs")
        appendLine("app=${release.applicationId} v=${release.versionName} (${release.versionCode}) channel=${release.channel.name}")
        appendLine("sdk=${release.minSdk}..${release.targetSdk} hostListening=$hostListening")
        for ((section, count) in sectionKeys.toSortedMap()) {
            appendLine("section.$section=$count")
        }
        if (notes.isNotEmpty()) {
            appendLine("notes=${notes.joinToString("; ")}")
        }
    }

    fun toRedactedSummary(): String =
        "${release.applicationId}@${release.versionName}(${release.channel.suffix}) listening=$hostListening sections=${sectionKeys.size}"
}

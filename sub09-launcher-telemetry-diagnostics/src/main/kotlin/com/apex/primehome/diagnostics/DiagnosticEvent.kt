package com.apex.primehome.diagnostics

enum class DiagnosticSeverity {
    INFO,
    WARN,
    ERROR,
    FATAL
}

data class DiagnosticEvent(
    val timestampMs: Long,
    val severity: DiagnosticSeverity,
    val tag: String,
    val message: String,
    val attributes: Map<String, String> = emptyMap()
) {
    fun toCanonicalLine(): String {
        val attrs = if (attributes.isEmpty()) "" else attributes.toSortedMap().entries.joinToString(
            prefix = " {",
            postfix = "}"
        ) { (k, v) -> "$k=$v" }
        return "$timestampMs|${severity.name}|$tag|$message$attrs"
    }
}

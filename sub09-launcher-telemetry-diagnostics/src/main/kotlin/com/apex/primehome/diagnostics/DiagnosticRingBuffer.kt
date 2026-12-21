package com.apex.primehome.diagnostics

/**
 * Bounded, thread-safe ring buffer for recent launcher telemetry and error events.
 */
class DiagnosticRingBuffer(
    private val capacity: Int = 512,
    private val strictRedaction: Boolean = true
) {
    init {
        require(capacity > 0) { "capacity must be > 0" }
    }

    private val lock = Any()
    private val entries = ArrayDeque<DiagnosticEvent>(capacity)

    fun record(
        timestampMs: Long,
        severity: DiagnosticSeverity,
        tag: String,
        message: String,
        attributes: Map<String, String> = emptyMap()
    ) {
        val event = DiagnosticEvent(
            timestampMs = timestampMs,
            severity = severity,
            tag = tag.take(64),
            message = LogRedactor.sanitize(message, strictRedaction),
            attributes = attributes.entries.associate { (k, v) ->
                LogRedactor.sanitize(k, true) to LogRedactor.sanitize(v, strictRedaction)
            }
        )
        synchronized(lock) {
            if (entries.size == capacity) entries.removeFirst()
            entries.addLast(event)
        }
    }

    fun snapshot(): List<DiagnosticEvent> = synchronized(lock) { entries.toList() }
    fun size(): Int = synchronized(lock) { entries.size }
    fun clear() = synchronized(lock) { entries.clear() }
    fun toCanonicalDump(): String = snapshot().joinToString("\n") { it.toCanonicalLine() }
}

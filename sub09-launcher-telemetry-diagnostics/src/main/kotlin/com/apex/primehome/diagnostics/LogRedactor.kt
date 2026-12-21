package com.apex.primehome.diagnostics

/**
 * Redacts PII, tokens, paths, and network identifiers before persisting or exporting diagnostics.
 */
object LogRedactor {
    private val emailRegex = Regex("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}")
    private val bearerRegex = Regex("(?i)(bearer|token|key|secret|password|auth)=[^&\s]+")
    private val pathRegex = Regex("/data/(?:user|data)/[^/\s]+")
    private val ipv4Regex = Regex("\b(?:\d{1,3}\.){3}\d{1,3}\b")

    fun sanitize(raw: String, strictPii: Boolean = true): String {
        var out = raw
        if (strictPii) {
            out = emailRegex.replace(out, "<email>")
            out = bearerRegex.replace(out, "$1=<redacted>")
            out = pathRegex.replace(out, "/data/<app>")
            out = ipv4Regex.replace(out, "<ip>")
        }
        return out.take(4096)
    }
}

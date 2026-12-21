package com.apex.primehome.dock

import java.util.Locale
import kotlin.math.abs

/**
 * Offline inline micro-result evaluator for instant search-bar utilities:
 * - Basic arithmetic (+, -, *, /, %, parentheses)
 * - Common unit conversions (km/mi, c/f, kg/lb, mb/gb)
 * - Quick URL / tracking-number detection
 */
object MicroResultEvaluator {

    private val conversionRegex = Regex(
        """^\s*(-?\d+(?:\.\d+)?)\s*(km|mi|miles|c|f|kg|lbs|lb|mb|gb)\s+(?:to|in|=)\s*(km|mi|miles|c|f|kg|lbs|lb|mb|gb)\s*$""",
        RegexOption.IGNORE_CASE
    )

    private val urlRegex = Regex(
        """^(https?://)?([a-z0-9-]+\.)+[a-z]{2,}(/.*)?$""",
        RegexOption.IGNORE_CASE
    )

    fun evaluate(query: String): SearchIndexEntry? {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return null

        evaluateConversion(trimmed)?.let { return it }
        evaluateArithmetic(trimmed)?.let { return it }
        evaluateDirectUrl(trimmed)?.let { return it }
        return null
    }

    fun evaluateDirectUrl(query: String): SearchIndexEntry? {
        if (query.any { it.isWhitespace() }) return null
        if (!urlRegex.matches(query)) return null
        val normalized = if (query.startsWith("http://", true) || query.startsWith("https://", true)) {
            query
        } else {
            "https://$query"
        }
        return SearchIndexEntry(
            id = "micro_url_${normalized.hashCode()}",
            title = "Open $normalized",
            subtitle = "Direct URL action",
            providerType = SearchProviderType.WEB_SUGGESTION,
            targetUri = normalized,
            pinned = true
        )
    }

    fun evaluateConversion(query: String): SearchIndexEntry? {
        val m = conversionRegex.matchEntire(query) ?: return null
        val value = m.groupValues[1].toDoubleOrNull() ?: return null
        val from = normalizeUnit(m.groupValues[2])
        val to = normalizeUnit(m.groupValues[3])
        if (from == to) return null

        val converted = when (from to to) {
            "km" to "mi" -> value * 0.621371
            "mi" to "km" -> value / 0.621371
            "c" to "f" -> value * 9.0 / 5.0 + 32.0
            "f" to "c" -> (value - 32.0) * 5.0 / 9.0
            "kg" to "lb" -> value * 2.20462
            "lb" to "kg" -> value / 2.20462
            "mb" to "gb" -> value / 1024.0
            "gb" to "mb" -> value * 1024.0
            else -> return null
        }

        val formatted = formatNumber(converted)
        return SearchIndexEntry(
            id = "micro_conv_${query.hashCode()}",
            title = "$formatted $to",
            subtitle = "Converted from ${formatNumber(value)} $from",
            providerType = SearchProviderType.MICRO_CONVERSION,
            pinned = true
        )
    }

    fun evaluateArithmetic(query: String): SearchIndexEntry? {
        if (!query.any { it.isDigit() }) return null
        if (!query.all { it.isDigit() || it in setOf('.', '+', '-', '*', '/', '%', '(', ')', ' ') }) return null
        val value = runCatching { Parser(query).parse() }.getOrNull() ?: return null
        if (!value.isFinite()) return null

        return SearchIndexEntry(
            id = "micro_math_${query.hashCode()}",
            title = formatNumber(value),
            subtitle = "Calculator: $query",
            providerType = SearchProviderType.MICRO_MATH,
            pinned = true
        )
    }

    private fun normalizeUnit(raw: String): String = when (raw.lowercase(Locale.US)) {
        "miles" -> "mi"
        "lbs" -> "lb"
        else -> raw.lowercase(Locale.US)
    }

    private fun formatNumber(v: Double): String {
        val rounded = Math.rint(v * 10000.0) / 10000.0
        return if (abs(rounded - rounded.toLong().toDouble()) < 1e-9) {
            rounded.toLong().toString()
        } else {
            String.format(Locale.US, "%.4f", rounded).trimEnd('0').trimEnd('.')
        }
    }

    private class Parser(private val expr: String) {
        private var pos = 0

        fun parse(): Double {
            val res = parseExpression()
            skipWhitespace()
            if (pos != expr.length) throw IllegalArgumentException("Unexpected token")
            return res
        }

        private fun parseExpression(): Double {
            var v = parseTerm()
            while (true) {
                skipWhitespace()
                if (pos >= expr.length) break
                val op = expr[pos]
                if (op == '+' || op == '-') {
                    pos++
                    val rhs = parseTerm()
                    v = if (op == '+') v + rhs else v - rhs
                } else break
            }
            return v
        }

        private fun parseTerm(): Double {
            var v = parseFactor()
            while (true) {
                skipWhitespace()
                if (pos >= expr.length) break
                val op = expr[pos]
                if (op == '*' || op == '/' || op == '%') {
                    pos++
                    val rhs = parseFactor()
                    v = when (op) {
                        '*' -> v * rhs
                        '/' -> if (rhs == 0.0) Double.NaN else v / rhs
                        else -> if (rhs == 0.0) Double.NaN else v % rhs
                    }
                } else break
            }
            return v
        }

        private fun parseFactor(): Double {
            skipWhitespace()
            if (pos < expr.length && expr[pos] == '+') {
                pos++
                return parseFactor()
            }
            if (pos < expr.length && expr[pos] == '-') {
                pos++
                return -parseFactor()
            }
            if (pos < expr.length && expr[pos] == '(') {
                pos++
                val v = parseExpression()
                skipWhitespace()
                if (pos >= expr.length || expr[pos] != ')') throw IllegalArgumentException("Missing )")
                pos++
                return v
            }
            val start = pos
            while (pos < expr.length && (expr[pos].isDigit() || expr[pos] == '.')) pos++
            if (start == pos) throw IllegalArgumentException("Expected number")
            return expr.substring(start, pos).toDouble()
        }

        private fun skipWhitespace() {
            while (pos < expr.length && expr[pos].isWhitespace()) pos++
        }
    }
}

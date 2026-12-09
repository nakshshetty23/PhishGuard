package com.phishguard.app

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

/**
 * Pure JVM helpers for PDF report filenames and text formatting.
 */
object ReportFileHelper {

    private const val MAX_HOST_LENGTH = 40
    private val SCHEME_PREFIX_REGEX = Regex("""^[a-zA-Z][a-zA-Z0-9+.-]*://""")

    fun buildReportFileName(
        url: String,
        timestamp: Date = Date(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): String {
        val hostPart = sanitizeHostForFileName(extractHost(url))
        val formatter = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).apply {
            this.timeZone = timeZone
        }
        return "PhishGuard_${hostPart}_${formatter.format(timestamp)}.pdf"
    }

    internal fun extractHost(url: String): String {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return ""
        val withoutScheme = if (SCHEME_PREFIX_REGEX.containsMatchIn(trimmed)) {
            trimmed.substringAfter("://")
        } else {
            trimmed
        }
        val authority = withoutScheme
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
            .trim()
        if (authority.isEmpty() || authority.any { it.isWhitespace() }) return ""

        val hostPort = authority.substringAfterLast('@')
        if (hostPort.isEmpty()) return ""

        return if (hostPort.startsWith("[")) {
            val closeIdx = hostPort.indexOf(']')
            if (closeIdx > 1) hostPort.substring(1, closeIdx) else ""
        } else {
            hostPort.substringBefore(':')
        }
    }

    internal fun sanitizeHostForFileName(host: String): String {
        val trimmed = host.trim().lowercase(Locale.US)
        if (trimmed.isEmpty()) return "url"

        val sb = StringBuilder(trimmed.length)
        var lastWasUnderscore = false
        for (ch in trimmed) {
            when {
                ch.isLetterOrDigit() || ch == '-' -> {
                    sb.append(ch)
                    lastWasUnderscore = false
                }
                ch == '_' || ch == '.' -> {
                    if (!lastWasUnderscore && sb.isNotEmpty()) {
                        sb.append('_')
                        lastWasUnderscore = true
                    }
                }
                else -> {
                    if (!lastWasUnderscore && sb.isNotEmpty()) {
                        sb.append('_')
                        lastWasUnderscore = true
                    }
                }
            }
        }
        val cleaned = sb.toString()
            .trim('_', '-')
            .take(MAX_HOST_LENGTH)
            .trimEnd('_', '-')

        return cleaned.ifEmpty { "url" }
    }

    fun verdictDisplayLabel(verdict: String): String = when (verdict.lowercase(Locale.US)) {
        "safe" -> "SAFE"
        "malicious" -> "MALICIOUS"
        else -> "CAUTION"
    }

    fun formatScorePercentage(score: Double): String {
        val clamped = score.coerceIn(0.0, 1.0)
        return String.format(Locale.US, "%.1f%%", clamped * 100.0)
    }

    fun sourceDisplayName(source: String): String = when (source.lowercase(Locale.US)) {
        "allowlist" -> "Trusted Allowlist"
        "blocklist" -> "Threat-Feed Blocklist"
        "model" -> "LightGBM + SHAP"
        else -> source.replaceFirstChar { it.titlecase(Locale.US) }
    }

    fun formatLatencyMs(checkedMs: Double): String {
        val rounded = checkedMs.roundToInt()
        return if (rounded <= 0) "<1 ms" else "$rounded ms"
    }

    fun formatScanTimestamp(
        timestamp: Date = Date(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): String {
        val formatter = SimpleDateFormat("dd MMM yyyy, HH:mm:ss z", Locale.US).apply {
            this.timeZone = timeZone
        }
        return formatter.format(timestamp)
    }

    fun defaultGuidance(verdict: String): String = when (verdict.lowercase(Locale.US)) {
        "safe" -> "No phishing signals strong enough to warn about. Still be careful with unexpected requests for passwords or payment."
        "malicious" -> "Do not open this link or enter any personal information. If you already did, change the affected passwords."
        else -> "This link looks unusual. Avoid entering passwords or payment details unless you reach the site by typing its address yourself."
    }

    fun wrapLines(text: String, maxCharsPerLine: Int): List<String> {
        if (maxCharsPerLine <= 0) return listOf(text)
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return emptyList()

        val lines = mutableListOf<String>()
        for (paragraph in trimmed.split('\n')) {
            val words = paragraph.trim().split(Regex("""\s+""")).filter { it.isNotEmpty() }
            if (words.isEmpty()) continue
            var current = StringBuilder()
            for (word in words) {
                if (word.length > maxCharsPerLine) {
                    if (current.isNotEmpty()) {
                        lines += current.toString()
                        current = StringBuilder()
                    }
                    var idx = 0
                    while (idx < word.length) {
                        val end = minOf(idx + maxCharsPerLine, word.length)
                        lines += word.substring(idx, end)
                        idx = end
                    }
                } else if (current.isEmpty()) {
                    current.append(word)
                } else if (current.length + 1 + word.length <= maxCharsPerLine) {
                    current.append(' ').append(word)
                } else {
                    lines += current.toString()
                    current = StringBuilder(word)
                }
            }
            if (current.isNotEmpty()) {
                lines += current.toString()
            }
        }
        return lines
    }
}

package com.phishguard.app

sealed interface UrlNormalizationResult {
    data class Valid(val url: String) : UrlNormalizationResult
    data class Invalid(val errorMessage: String) : UrlNormalizationResult
}

/**
 * Cleans and validates user-entered, pasted, or shared URL text before sending it
 * to `POST /check`. Pure Kotlin/JVM so it can be unit-tested without Android.
 */
object UrlNormalizer {
    private val SCHEME_URL_REGEX = Regex("""https?://[^\s<>"']+""", RegexOption.IGNORE_CASE)
    private val BARE_URL_TOKEN_REGEX = Regex(
        """^(?:[a-zA-Z0-9-]+\.)+[a-zA-Z]{2,}(?::\d{1,5})?(?:[/?#]\S*)?$"""
    )
    private val IPV4_TOKEN_REGEX = Regex(
        """^(?:\d{1,3}\.){3}\d{1,3}(?::\d{1,5})?(?:[/?#]\S*)?$"""
    )
    private val EXPLICIT_SCHEME_REGEX = Regex("""^([a-zA-Z][a-zA-Z0-9+.-]*)://""")
    private val NON_HTTP_COLON_SCHEME_REGEX = Regex("""^[a-zA-Z][a-zA-Z0-9+.-]*:""")
    private val TRAILING_PROSE_PUNCT = setOf('.', ',', ';', '!', '?', '>', '"', '\'', '\u201D', '\u2019')
    private val LEADING_WRAPPER_CHARS = setOf('<', '"', '\'', '(', '[', '\u201C', '\u2018')
    private val WHITESPACE_REGEX = Regex("""\s+""")

    fun normalize(raw: String): UrlNormalizationResult {
        val trimmed = trimAndStripWrappers(raw)
        if (trimmed.isEmpty()) {
            return UrlNormalizationResult.Invalid("Enter or paste a website URL.")
        }

        val candidate = if (WHITESPACE_REGEX.containsMatchIn(trimmed)) {
            extractFromText(trimmed)
                ?: return UrlNormalizationResult.Invalid(
                    "Enter a valid website address (for example, example.com)."
                )
        } else {
            trimmed
        }

        return validateAndPrependScheme(candidate)
    }

    private fun trimAndStripWrappers(input: String): String {
        var s = input.trim()
        while (s.length >= 2) {
            val first = s.first()
            val last = s.last()
            val wrapped = (first == '"' && last == '"') ||
                (first == '\'' && last == '\'') ||
                (first == '`' && last == '`') ||
                (first == '<' && last == '>') ||
                (first == '\u201C' && last == '\u201D') ||
                (first == '\u2018' && last == '\u2019')
            if (!wrapped) break
            s = s.substring(1, s.length - 1).trim()
        }
        return s.trim('<', '>', '"', '\'', '`').trim()
    }

    private fun extractFromText(text: String): String? {
        // 1. Prefer an explicit http:// or https:// URL anywhere in the snippet.
        val schemeMatch = SCHEME_URL_REGEX.find(text)
        if (schemeMatch != null) {
            return cleanExtractedToken(schemeMatch.value)
        }

        // If the user explicitly typed a scheme with whitespace (e.g., "https://bad host.com"),
        // SCHEME_URL_REGEX would already have matched "https://bad" above and validation will
        // reject the incomplete host. What if they wrote "bad host.com" (2 words, no prose)?
        // Only scan multi-word snippets for a bare domain token if it looks like a sentence or
        // contains a path/www prefix, or has a clean domain token.
        val tokens = text.split(WHITESPACE_REGEX)
        // Reject obvious spaced-out domain typos like "example .com" or "my .site.com".
        if (tokens.any { it.startsWith(".") }) return null

        for (rawToken in tokens) {
            val token = cleanExtractedToken(rawToken)
            if (token.isEmpty()) continue
            if (BARE_URL_TOKEN_REGEX.matches(token) || IPV4_TOKEN_REGEX.matches(token)) {
                return token
            }
        }
        return null
    }

    private fun cleanExtractedToken(rawToken: String): String {
        var s = rawToken.trim()
        while (s.isNotEmpty() && s.first() in LEADING_WRAPPER_CHARS) {
            s = s.substring(1)
        }
        while (s.isNotEmpty()) {
            val last = s.last()
            val unmatchedClosingParen = last == ')' && s.count { it == '(' } < s.count { it == ')' }
            val unmatchedClosingBracket = last == ']' && s.count { it == '[' } < s.count { it == ']' }
            if (last in TRAILING_PROSE_PUNCT || unmatchedClosingParen || unmatchedClosingBracket) {
                s = s.dropLast(1)
            } else {
                break
            }
        }
        return s
    }

    private fun validateAndPrependScheme(candidate: String): UrlNormalizationResult {
        if (candidate.any { it.isWhitespace() }) {
            return UrlNormalizationResult.Invalid("Website address cannot contain spaces.")
        }

        val schemeMatch = EXPLICIT_SCHEME_REGEX.find(candidate)
        val withScheme = if (schemeMatch != null) {
            val scheme = schemeMatch.groupValues[1].lowercase()
            if (scheme != "http" && scheme != "https") {
                return UrlNormalizationResult.Invalid("Only http:// and https:// links are supported.")
            }
            scheme + candidate.substring(scheme.length)
        } else {
            val prefixBeforePath = candidate.substringBefore('/').substringBefore('?').substringBefore('#')
            if (NON_HTTP_COLON_SCHEME_REGEX.containsMatchIn(prefixBeforePath)) {
                // Allow host:port (digits after ':'), reject schemes like mailto: or javascript:
                val afterColon = prefixBeforePath.substringAfter(':')
                if (afterColon.isEmpty() || !afterColon.all { it.isDigit() }) {
                    return UrlNormalizationResult.Invalid("Only http:// and https:// links are supported.")
                }
            }
            "https://$candidate"
        }

        val afterScheme = withScheme.substringAfter("://")
        val authority = afterScheme.substringBefore('/').substringBefore('?').substringBefore('#')
        if (authority.isEmpty()) {
            return UrlNormalizationResult.Invalid("Enter a valid website address (for example, example.com).")
        }

        // Handle optional userinfo@ before host; keep it in the URL for phishing checks.
        val hostPort = authority.substringAfterLast('@')
        if (hostPort.isEmpty()) {
            return UrlNormalizationResult.Invalid("Enter a valid website address.")
        }

        val host: String
        val port: String?
        if (hostPort.startsWith("[")) {
            // Bracketed IPv6 is malformed/unsupported if missing closing ']' or empty.
            val closeIdx = hostPort.indexOf(']')
            if (closeIdx <= 1) {
                return UrlNormalizationResult.Invalid("Enter a valid website address.")
            }
            host = hostPort.substring(1, closeIdx)
            val rest = hostPort.substring(closeIdx + 1)
            port = when {
                rest.isEmpty() -> null
                rest.startsWith(":") -> rest.substring(1)
                else -> return UrlNormalizationResult.Invalid("Enter a valid website address.")
            }
        } else {
            val colonCount = hostPort.count { it == ':' }
            if (colonCount > 1) {
                return UrlNormalizationResult.Invalid("Enter a valid website address.")
            }
            host = hostPort.substringBefore(':')
            port = if (colonCount == 1) hostPort.substringAfter(':') else null
        }

        if (port != null) {
            val portNum = port.toIntOrNull()
            if (portNum == null || portNum !in 1..65535) {
                return UrlNormalizationResult.Invalid("Port number in URL is invalid.")
            }
        }

        if (!isValidHost(host)) {
            return UrlNormalizationResult.Invalid(
                "Enter a valid domain name (for example, example.com)."
            )
        }

        return UrlNormalizationResult.Valid(ensureCanonicalRootPath(withScheme))
    }

    /**
     * Inserts `/` right after the authority when a valid http/https URL has an empty path
     * (e.g. `https://example.com` -> `https://example.com/`, `https://example.com?x=1` ->
     * `https://example.com/?x=1`, `https://example.com#top` -> `https://example.com/#top`).
     */
    private fun ensureCanonicalRootPath(url: String): String {
        val schemeSep = url.indexOf("://")
        if (schemeSep == -1) return url
        val authorityStart = schemeSep + 3
        val delimIdx = url.indexOfAny(charArrayOf('/', '?', '#'), startIndex = authorityStart)
        return when {
            delimIdx == -1 -> "$url/"
            url[delimIdx] == '/' -> url
            else -> url.substring(0, delimIdx) + "/" + url.substring(delimIdx)
        }
    }

    private fun isValidHost(host: String): Boolean {
        if (host.isEmpty() || host.any { it.isWhitespace() }) return false
        if ('.' !in host) return false
        if (host.startsWith('.') || host.endsWith('.')) return false

        val labels = host.split('.')
        if (labels.size < 2) return false
        if (labels.any { it.isEmpty() || it.length > 63 || it.startsWith('-') || it.endsWith('-') }) {
            return false
        }

        val isIpv4 = labels.size == 4 && labels.all { label ->
            val n = label.toIntOrNull()
            n != null && n in 0..255
        }
        if (isIpv4) return true

        val tld = labels.last()
        val validTld = tld.length >= 2 && (tld.all { it.isLetter() } || tld.startsWith("xn--", ignoreCase = true))
        if (!validTld) return false

        return labels.all { label ->
            label.all { ch -> ch.isLetterOrDigit() || ch == '-' || ch == '_' || ch.code > 127 }
        }
    }
}

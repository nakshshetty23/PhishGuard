package com.phishguard.app

import java.util.Locale

enum class RedirectVerdictTier {
    SAFE,
    CAUTION,
    MALICIOUS,
}

data class BrowserRedirectUiModel(
    val tier: RedirectVerdictTier,
    val buttonLabel: String,
    val requiresConfirmation: Boolean,
    val dialogTitle: String? = null,
    val dialogMessage: String? = null,
    val confirmLabel: String = "Open in Chrome",
    val cancelLabel: String = "Stay Safe",
)

/**
 * Pure JVM policy mapper that derives the "Open in Chrome" button behavior and
 * safety confirmation copy from a backend [CheckResponse].
 */
object BrowserRedirectPolicy {

    fun fromResponse(response: CheckResponse): BrowserRedirectUiModel {
        val topFactorLabel = response.factors
            .orEmpty()
            .firstOrNull()
            ?.label
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

        val impersonatedBrand = response.impersonates
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?.replaceFirstChar { it.titlecase(Locale.US) }

        return when (response.verdict.lowercase(Locale.US)) {
            "safe" -> BrowserRedirectUiModel(
                tier = RedirectVerdictTier.SAFE,
                buttonLabel = "Open in Chrome",
                requiresConfirmation = false,
            )

            "malicious" -> {
                val reasonMessage = when {
                    impersonatedBrand != null ->
                        "Warning: This link appears to imitate $impersonatedBrand without matching its official domain. Opening it in Chrome may expose your passwords or personal data."
                    topFactorLabel != null ->
                        "High phishing risk detected — top flagged reason: $topFactorLabel. Opening this link in Chrome is strongly discouraged."
                    response.source.equals("blocklist", ignoreCase = true) ->
                        "Listed on known phishing blocklist. Opening this link in Chrome is strongly discouraged."
                    else ->
                        "This link was flagged as malicious. Opening it in Chrome is strongly discouraged."
                }
                BrowserRedirectUiModel(
                    tier = RedirectVerdictTier.MALICIOUS,
                    buttonLabel = "Open Anyway",
                    requiresConfirmation = true,
                    dialogTitle = "Dangerous Link Detected",
                    dialogMessage = reasonMessage,
                )
            }

            else -> {
                val cautionReason = buildString {
                    append("Suspicious signals were detected for this link")
                    if (impersonatedBrand != null) {
                        append(" (possible imitation of $impersonatedBrand)")
                    } else if (topFactorLabel != null) {
                        append(" ($topFactorLabel)")
                    }
                    append(". Are you sure you want to open it in Chrome?")
                }
                BrowserRedirectUiModel(
                    tier = RedirectVerdictTier.CAUTION,
                    buttonLabel = "Open in Chrome",
                    requiresConfirmation = true,
                    dialogTitle = "Open Suspicious Link?",
                    dialogMessage = cautionReason,
                )
            }
        }
    }
}

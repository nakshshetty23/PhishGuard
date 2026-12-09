package com.phishguard.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BrowserRedirectPolicyTest {

    private fun response(
        verdict: String,
        source: String = "model",
        impersonates: String? = null,
        factors: List<Factor>? = emptyList(),
    ) = CheckResponse(
        url = "https://example.com",
        host = "example.com",
        verdict = verdict,
        score = 0.5,
        threshold = 0.758,
        factors = factors,
        impersonates = impersonates,
        guidance = null,
        source = source,
        checkedMs = 25.0,
    )

    @Test
    fun `safe verdict opens link without confirmation`() {
        val policy = BrowserRedirectPolicy.fromResponse(response(verdict = "safe", source = "allowlist"))

        assertEquals(RedirectVerdictTier.SAFE, policy.tier)
        assertEquals("Open Link", policy.buttonLabel)
        assertFalse(policy.requiresConfirmation)
        assertNull(policy.dialogTitle)
        assertNull(policy.dialogMessage)
    }

    @Test
    fun `caution verdict requires confirmation with warning copy`() {
        val policy = BrowserRedirectPolicy.fromResponse(
            response(
                verdict = "caution",
                factors = listOf(Factor("path_length", "Long path after the site name", 1.0, 48.0)),
            )
        )

        assertEquals(RedirectVerdictTier.CAUTION, policy.tier)
        assertEquals("Open Link", policy.buttonLabel)
        assertEquals("Open Link", policy.confirmLabel)
        assertTrue(policy.requiresConfirmation)
        assertEquals("Open Suspicious Link?", policy.dialogTitle)
        assertTrue(policy.dialogMessage!!.contains("Suspicious signals were detected"))
        assertTrue(policy.dialogMessage!!.contains("Long path after the site name"))
    }

    @Test
    fun `malicious verdict surfaces brand impersonation warning when present`() {
        val policy = BrowserRedirectPolicy.fromResponse(
            response(
                verdict = "malicious",
                impersonates = "paypal",
                factors = listOf(Factor("suspicious_tld", "Suspicious domain ending", 1.0, 1.0)),
            )
        )

        assertEquals(RedirectVerdictTier.MALICIOUS, policy.tier)
        assertEquals("Open Anyway", policy.buttonLabel)
        assertEquals("Open Anyway", policy.confirmLabel)
        assertTrue(policy.requiresConfirmation)
        assertEquals("Dangerous Link Detected", policy.dialogTitle)
        assertTrue(policy.dialogMessage!!.contains("imitate Paypal"))
    }

    @Test
    fun `malicious verdict surfaces top shap reason when no impersonation is flagged`() {
        val policy = BrowserRedirectPolicy.fromResponse(
            response(
                verdict = "malicious",
                impersonates = null,
                factors = listOf(
                    Factor("has_ip", "Uses a raw IP address instead of a name", 1.0, 1.0),
                    Factor("num_dots", "Many dots in the address", 0.6, 5.0),
                ),
            )
        )

        assertEquals(RedirectVerdictTier.MALICIOUS, policy.tier)
        assertEquals("Open Anyway", policy.buttonLabel)
        assertTrue(policy.requiresConfirmation)
        assertTrue(policy.dialogMessage!!.contains("Uses a raw IP address instead of a name"))
    }

    @Test
    fun `malicious blocklist verdict uses blocklist fallback copy when factors are empty`() {
        val policy = BrowserRedirectPolicy.fromResponse(
            response(
                verdict = "malicious",
                source = "blocklist",
                impersonates = null,
                factors = emptyList(),
            )
        )

        assertEquals(RedirectVerdictTier.MALICIOUS, policy.tier)
        assertEquals("Open Anyway", policy.buttonLabel)
        assertTrue(policy.requiresConfirmation)
        assertTrue(policy.dialogMessage!!.contains("Listed on known phishing blocklist"))
    }

    @Test
    fun `filterExternalTargets excludes self deduplicates and puts Chrome first`() {
        val raw = listOf(
            BrowserTarget("com.phishguard.app", "com.phishguard.app.MainActivity", "PhishGuard", null),
            BrowserTarget("org.mozilla.firefox", "org.mozilla.firefox.App", "Firefox", null),
            BrowserTarget("com.brave.browser", "com.google.android.apps.chrome.Main", "Brave", null),
            BrowserTarget("com.android.chrome", "com.google.android.apps.chrome.Main", "Chrome", null),
            BrowserTarget("com.android.chrome", "com.google.android.apps.chrome.Alias", "Chrome", null),
            BrowserTarget("", "EmptyPkg", "Broken", null),
        )

        val filtered = BrowserRedirectHelper.filterExternalTargets(
            targets = raw,
            selfPackageName = "com.phishguard.app",
        )

        assertEquals(
            listOf("com.android.chrome", "com.brave.browser", "org.mozilla.firefox"),
            filtered.map { it.packageName },
        )
    }
}

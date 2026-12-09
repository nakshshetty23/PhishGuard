package com.phishguard.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ReportFileHelperTest {

    private fun fixedDate() = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
        set(2026, Calendar.NOVEMBER, 27, 15, 30, 45)
        set(Calendar.MILLISECOND, 0)
    }.time

    private val utc = TimeZone.getTimeZone("UTC")

    @Test
    fun `builds sanitized filename for standard url`() {
        val name = ReportFileHelper.buildReportFileName(
            url = "https://www.google.com/search?q=phishguard",
            timestamp = fixedDate(),
            timeZone = utc,
        )
        assertEquals("PhishGuard_www_google_com_20261127_153045.pdf", name)
    }

    @Test
    fun `sanitizes long malicious url with query params and special characters and caps host`() {
        val longPhishingUrl =
            "http://paypal.com.secure-login.account-verification.extremely-long-subdomain-12345.gq/verify?user=a%20b&token=xyz#frag"
        val name = ReportFileHelper.buildReportFileName(
            url = longPhishingUrl,
            timestamp = fixedDate(),
            timeZone = utc,
        )
        assertTrue(name.startsWith("PhishGuard_"))
        assertTrue(name.endsWith("_20261127_153045.pdf"))
        val hostPart = name.removePrefix("PhishGuard_").removeSuffix("_20261127_153045.pdf")
        assertTrue("Host part length ${hostPart.length} exceeded 40", hostPart.length <= 40)
        assertTrue(hostPart.all { it.isLetterOrDigit() || it == '-' || it == '_' })
    }

    @Test
    fun `handles ipv4 address host with port`() {
        val name = ReportFileHelper.buildReportFileName(
            url = "http://192.168.1.77:8080/login.php",
            timestamp = fixedDate(),
            timeZone = utc,
        )
        assertEquals("PhishGuard_192_168_1_77_20261127_153045.pdf", name)
    }

    @Test
    fun `falls back to url for empty or malformed inputs`() {
        val cases = listOf("", "   ", "https://", "http://[::1", "not a valid url")
        for (raw in cases) {
            val name = ReportFileHelper.buildReportFileName(
                url = raw,
                timestamp = fixedDate(),
                timeZone = utc,
            )
            assertEquals("PhishGuard_url_20261127_153045.pdf", name)
        }
    }

    @Test
    fun `formats verdict score source and latency helpers cleanly`() {
        assertEquals("SAFE", ReportFileHelper.verdictDisplayLabel("safe"))
        assertEquals("CAUTION", ReportFileHelper.verdictDisplayLabel("caution"))
        assertEquals("MALICIOUS", ReportFileHelper.verdictDisplayLabel("malicious"))
        assertEquals("99.8%", ReportFileHelper.formatScorePercentage(0.998))
        assertEquals("Trusted Allowlist", ReportFileHelper.sourceDisplayName("allowlist"))
        assertEquals("Threat-Feed Blocklist", ReportFileHelper.sourceDisplayName("blocklist"))
        assertEquals("LightGBM + SHAP", ReportFileHelper.sourceDisplayName("model"))
        assertEquals("42 ms", ReportFileHelper.formatLatencyMs(42.3))
        assertEquals("<1 ms", ReportFileHelper.formatLatencyMs(0.2))
    }
}

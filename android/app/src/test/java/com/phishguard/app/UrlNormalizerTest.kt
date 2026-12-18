package com.phishguard.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlNormalizerTest {

    @Test
    fun `prepends https and canonical root slash to bare domain`() {
        val result = UrlNormalizer.normalize("paypal.com.secure-login.gq")
        assertEquals(UrlNormalizationResult.Valid("https://paypal.com.secure-login.gq/"), result)
        assertEquals(
            UrlNormalizationResult.Valid("https://eduflourish.com/"),
            UrlNormalizer.normalize("eduflourish.com"),
        )
        assertEquals(
            UrlNormalizationResult.Valid("https://Eduflourish.in/"),
            UrlNormalizer.normalize("Eduflourish.in"),
        )
    }

    @Test
    fun `trims whitespace line breaks and surrounding quotes or angle brackets`() {
        assertEquals(
            UrlNormalizationResult.Valid("https://example.com/"),
            UrlNormalizer.normalize("  \n\"example.com\"\r\n  "),
        )
        assertEquals(
            UrlNormalizationResult.Valid("https://example.com/login?a=1"),
            UrlNormalizer.normalize("  <https://example.com/login?a=1>  "),
        )
        assertEquals(
            UrlNormalizationResult.Valid("https://example.org/path"),
            UrlNormalizer.normalize(" 'https://example.org/path' "),
        )
    }

    @Test
    fun `inserts canonical slash before query or fragment when path is empty`() {
        assertEquals(
            UrlNormalizationResult.Valid("https://example.com/?x=1"),
            UrlNormalizer.normalize("https://example.com?x=1"),
        )
        assertEquals(
            UrlNormalizationResult.Valid("https://example.com/#s"),
            UrlNormalizer.normalize("https://example.com#s"),
        )
        assertEquals(
            UrlNormalizationResult.Valid("https://eduflourish.com/?a=1#top"),
            UrlNormalizer.normalize("eduflourish.com?a=1#top"),
        )
    }

    @Test
    fun `extracts url from pasted sms or whatsapp message snippet`() {
        val smsWithScheme = "URGENT: Your parcel is on hold. Verify here: http://track-pkg.tk/claim?id=42! Reply STOP to opt out."
        assertEquals(
            UrlNormalizationResult.Valid("http://track-pkg.tk/claim?id=42"),
            UrlNormalizer.normalize(smsWithScheme),
        )

        val smsWithBareDomain = "Hi, please review your invoice at paypal.com.secure-login.gq/verify before 5 PM."
        assertEquals(
            UrlNormalizationResult.Valid("https://paypal.com.secure-login.gq/verify"),
            UrlNormalizer.normalize(smsWithBareDomain),
        )
    }

    @Test
    fun `preserves valid http and https links including ports and paths`() {
        assertEquals(
            UrlNormalizationResult.Valid("http://192.168.1.77:8080/login.php"),
            UrlNormalizer.normalize("http://192.168.1.77:8080/login.php"),
        )
        assertEquals(
            UrlNormalizationResult.Valid("https://www.google.com/search?q=phishguard"),
            UrlNormalizer.normalize("HTTPS://www.google.com/search?q=phishguard"),
        )
    }

    @Test
    fun `rejects blank and clearly invalid inputs`() {
        val invalidInputs = listOf(
            "",
            "   \n\t  ",
            "\"\"",
            "localhost",
            "notadomain",
            "just some random words without a link",
            "https://bad host.com/login",
            "example .com",
            "https://",
            "ftp://files.example.com/archive.zip",
            "javascript:alert(1)",
            "example..com",
            "example.com:99999/test",
        )

        for (raw in invalidInputs) {
            val result = UrlNormalizer.normalize(raw)
            assertTrue("Expected invalid for '$raw', got $result", result is UrlNormalizationResult.Invalid)
        }
    }
}

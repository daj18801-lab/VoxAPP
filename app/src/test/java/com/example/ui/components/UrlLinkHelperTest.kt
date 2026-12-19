package com.example.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlLinkHelperTest {

    @Test
    fun detectsExplicitHttpAndHttpsUrlsAndTrimsPunctuation() {
        val text = "Watch https://youtube.com/watch?v=abc123&t=42s, or http://example.org/docs (https://en.wikipedia.org/wiki/Kotlin_(programming_language))."
        val links = UrlLinkHelper.detectUrls(text)

        assertEquals(3, links.size)
        assertEquals("https://youtube.com/watch?v=abc123&t=42s", links[0].launchUrl)
        assertEquals("youtube.com", links[0].hostLabel)
        assertEquals("http://example.org/docs", links[1].launchUrl)
        assertEquals("example.org", links[1].hostLabel)
        assertEquals(
            "https://en.wikipedia.org/wiki/Kotlin_(programming_language)",
            links[2].launchUrl
        )
        assertEquals("en.wikipedia.org", links[2].hostLabel)
    }

    @Test
    fun detectsWwwAndBareDomainsWithHttpsNormalization() {
        val text = "Check www.google.com/maps and github.com/android/compose-samples!"
        val links = UrlLinkHelper.detectUrls(text)

        assertEquals(2, links.size)
        assertEquals("www.google.com/maps", links[0].displayText)
        assertEquals("https://www.google.com/maps", links[0].launchUrl)
        assertEquals("google.com", links[0].hostLabel)

        assertEquals("github.com/android/compose-samples", links[1].displayText)
        assertEquals("https://github.com/android/compose-samples", links[1].launchUrl)
        assertEquals("github.com", links[1].hostLabel)
    }

    @Test
    fun normalizesUppercaseSchemesToLowercase() {
        assertEquals(
            "https://Example.com/Path",
            UrlLinkHelper.sanitizeHttpUrl("HTTPS://Example.com/Path")
        )
        assertEquals(
            "http://example.org",
            UrlLinkHelper.sanitizeHttpUrl("HTTP://example.org")
        )
    }

    @Test
    fun ignoresEmailsAndPlainTextWithoutUrls() {
        val text = "Email alice@gmail.com or bob.smith@company.io about v2.0 release today."
        val links = UrlLinkHelper.detectUrls(text)
        assertTrue("Expected no URLs detected in: $links", links.isEmpty())
    }

    @Test
    fun rejectsDangerousSchemesAndUserInfoPhishing() {
        val unsafeInputs = listOf(
            "javascript:alert(1)",
            "file:///etc/passwd",
            "content://com.example.provider/secret",
            "intent://scan/#Intent;scheme=zxing;end",
            "data:text/html,<script>alert(1)</script>",
            "tel:+15551234567",
            "sms:+15551234567",
            "mailto:user@example.com",
            "https://trusted.com@evil.com/login",
            "https://example.com\nnewline",
            "ftp://files.example.com/archive.zip"
        )
        for (input in unsafeInputs) {
            assertNull("Expected unsafe URL to be rejected: $input", UrlLinkHelper.sanitizeHttpUrl(input))
        }

        val chatWithUnsafe = "Do not click javascript:alert(1) or file:///etc/passwd or https://bank.com@evil.com"
        assertTrue(UrlLinkHelper.detectUrls(chatWithUnsafe).isEmpty())
    }
}

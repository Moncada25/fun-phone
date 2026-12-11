package com.bookverse.contacts.ui.screens.contacts

import com.bookverse.contacts.data.model.SocialMediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SocialMediaSearchDialogTest {
    @Test
    fun resolvesEveryPlatformIncludingGithubAndWebsites() {
        assertEquals("https://www.github.com/octocat", resolveSocialLink(SocialMediaType.GITHUB, "@octocat"))
        assertEquals("https://www.facebook.com/jane.doe", resolveSocialLink(SocialMediaType.FACEBOOK, "jane.doe"))
        assertEquals("https://example.com", resolveSocialLink(null, "example.com"))
        assertNull(resolveSocialLink(null, ""))
    }

    @Test
    fun detectsThePlatformOfAPastedLink() {
        assertEquals(0, detectPlatform("instagram.com/jane"))
        assertEquals(2, detectPlatform("https://github.com/octocat"))
        assertEquals(3, detectPlatform("https://example.com"))
        assertEquals(3, detectPlatform("https://www.facebook.com/jane"))
        assertEquals(-1, detectPlatform("jane"))
    }

    @Test
    fun emptyQueryNeverRequestsAPageAndFreeTextTargetsASearch() {
        assertNull(previewTarget(null, "", null))
        assertNull(previewTarget(null, "   ", null))
        assertEquals("https://www.google.com/search?q=fun+phone", previewTarget(null, "fun phone", null))
        assertEquals("https://example.com", previewTarget(null, "example.com", "https://example.com"))
        assertNull(previewTarget(SocialMediaType.GITHUB, "", null))
    }

    @Test
    fun previewLoadsOnlyTheTargetTheUserApproved() {
        assertNull(approvedPreview(null, "https://example.com"))
        assertNull(approvedPreview("https://example.com", "https://example.com/other"))
        assertNull(approvedPreview("https://example.com", null))
        assertEquals("https://example.com", approvedPreview("https://example.com", "https://example.com"))
    }

    @Test
    fun browsedPagesAreSelectableExceptGoogleItself() {
        assertEquals("https://example.com/about", browsedSelection("https://example.com/about"))
        assertNull(browsedSelection("https://www.google.com/search?q=x"))
        assertNull(browsedSelection("https://consent.google.com/ml"))
        assertNull(browsedSelection("https://www.google.com.co/"))
    }

    @Test
    fun previewUsesTheBrowserUserAgentWithoutWebViewMarkers() {
        val webView = "Mozilla/5.0 (Linux; Android 14; Pixel 8 Build/AP1A; wv) AppleWebKit/537.36 (KHTML, like Gecko) Version/4.0 Chrome/131.0.0.0 Mobile Safari/537.36"
        assertEquals(
            "Mozilla/5.0 (Linux; Android 14; Pixel 8 Build/AP1A) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36",
            browserUserAgent(webView),
        )
    }
}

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
        assertEquals(3, detectPlatform("https://github.com/octocat"))
        assertEquals(0, detectPlatform("m.facebook.com/jane"))
        assertEquals(-1, detectPlatform("jane"))
        assertEquals(-1, detectPlatform("https://example.com"))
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

package com.bookverse.contacts.domain.passwords

import com.bookverse.contacts.data.password.PasswordCredential
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CredentialMatchPolicyTest {
    private val browser = "org.mozilla.firefox"

    private fun web(domain: String) = CredentialTarget(browser, domain)

    private fun credential(id: Long, url: String?, deleted: Boolean = false) = PasswordCredential(
        id = id, name = "n$id", username = "u", password = "p", note = null,
        updatedAt = 0, createdAt = 0, isDeleted = deleted, url = url,
    )

    @Test
    fun hostIsNormalizedFromLooseInput() {
        assertEquals("example.com", CredentialMatchPolicy.hostOf("https://www.Example.com/login?x=1"))
        assertEquals("example.com", CredentialMatchPolicy.hostOf("example.com"))
        assertEquals("login.example.com", CredentialMatchPolicy.hostOf(" http://login.example.com:8443/a "))
        assertNull(CredentialMatchPolicy.hostOf("androidapp://com.example"))
        assertNull(CredentialMatchPolicy.hostOf(""))
        assertNull(CredentialMatchPolicy.hostOf(null))
        assertNull(CredentialMatchPolicy.hostOf("not a url"))
    }

    @Test
    fun webDomainMatchesSameHostOrSubdomainOfStoredHost() {
        assertTrue(CredentialMatchPolicy.matches("https://example.com/login", web("example.com")))
        assertTrue(CredentialMatchPolicy.matches("example.com", web("www.example.com")))
        assertTrue(CredentialMatchPolicy.matches("example.com", web("accounts.example.com")))
        assertFalse(CredentialMatchPolicy.matches("accounts.example.com", web("example.com")))
        assertFalse(CredentialMatchPolicy.matches("accounts.example.com", web("mail.example.com")))
    }

    @Test
    fun lookalikeAndSuffixDomainsDoNotMatch() {
        assertFalse(CredentialMatchPolicy.matches("example.com", web("badexample.com")))
        assertFalse(CredentialMatchPolicy.matches("example.com", web("example.com.evil.org")))
        assertFalse(CredentialMatchPolicy.matches("example.com", web("example.org")))
        assertFalse(CredentialMatchPolicy.matches("com", web("example.com")))
        assertFalse(CredentialMatchPolicy.matches("", web("example.com")))
        assertFalse(CredentialMatchPolicy.matches(null, web("example.com")))
    }

    @Test
    fun appsMatchOnlyTheirExactPackageLink() {
        val app = CredentialTarget("com.example.app", null)
        assertTrue(CredentialMatchPolicy.matches("androidapp://com.example.app", app))
        assertFalse(CredentialMatchPolicy.matches("androidapp://com.example.app.evil", app))
        assertFalse(CredentialMatchPolicy.matches("androidapp://com.example", app))
        assertFalse(CredentialMatchPolicy.matches("https://example.com", app))
        assertFalse(CredentialMatchPolicy.matches("androidapp://$browser", web("example.com")))
    }

    @Test
    fun targetUrlPrefersWebDomainThenPackage() {
        assertEquals("https://example.com", CredentialMatchPolicy.targetUrl(web("www.example.com")))
        assertEquals(
            "androidapp://com.example.app",
            CredentialMatchPolicy.targetUrl(CredentialTarget("com.example.app", null)),
        )
    }

    @Test
    fun trustedBrowserDomainIsVerifiedAndFillsSilently() {
        val target = CredentialMatchPolicy.resolveTarget(browser, "example.com", "https", "example.com", true)
        assertEquals(CredentialTarget(browser, "example.com"), target)
        assertTrue(CredentialMatchPolicy.allowsSilentFill("https://example.com", target))
        assertFalse(CredentialMatchPolicy.allowsSilentFill("https://other.com", target))
    }

    @Test
    fun untrustedAppKeepsTheClaimedDomainForSavingButSuggestsNothing() {
        val target = CredentialMatchPolicy.resolveTarget("com.unknown.browser", "example.com", "https", "example.com", false)
        assertEquals("example.com", target.webDomain)
        assertFalse(target.domainVerified)
        assertTrue(target.confirmationRequired)
        assertEquals("https://example.com", CredentialMatchPolicy.targetUrl(target))
        assertFalse(CredentialMatchPolicy.matches("https://example.com", target))
        assertFalse(CredentialMatchPolicy.matches("https://evil.org", target))
        assertFalse(CredentialMatchPolicy.matches("androidapp://com.unknown.browser", target))
        assertFalse(CredentialMatchPolicy.allowsSilentFill("https://example.com", target))
        assertEquals("com.unknown.browser", CredentialMatchPolicy.displayTarget(target))
    }

    @Test
    fun untrustedAppCannotClaimAnotherSitesLogins() {
        val target = CredentialMatchPolicy.resolveTarget("com.evil.app", "accounts.google.com", "https", null, false)
        val credentials = listOf(
            credential(1, "https://accounts.google.com"),
            credential(2, "https://google.com"),
        )
        assertTrue(CredentialMatchPolicy.matching(credentials, target).isEmpty())
        assertEquals("com.evil.app", CredentialMatchPolicy.displayTarget(target))
    }

    @Test
    fun nativeFieldNextToWebContentKeepsItsAppLoginBehindThePicker() {
        val target = CredentialMatchPolicy.resolveTarget("com.example.app", null, null, "ads.example.net", false)
        assertEquals(CredentialTarget("com.example.app", null, confirmationRequired = true), target)
        assertEquals("androidapp://com.example.app", CredentialMatchPolicy.targetUrl(target))
        assertTrue(CredentialMatchPolicy.matches("androidapp://com.example.app", target))
        assertFalse(CredentialMatchPolicy.matches("https://ads.example.net", target))
        assertFalse(CredentialMatchPolicy.allowsSilentFill("androidapp://com.example.app", target))
    }

    @Test
    fun nativeAppWithoutWebNodesStillFillsSilently() {
        val target = CredentialMatchPolicy.resolveTarget("com.example.app", null, null, null, false)
        assertEquals(CredentialTarget("com.example.app", null), target)
        assertTrue(CredentialMatchPolicy.allowsSilentFill("androidapp://com.example.app", target))
    }

    @Test
    fun trustedBrowserNativeFieldIgnoresOtherDomainsInTheStructure() {
        val target = CredentialMatchPolicy.resolveTarget(browser, " ", null, "example.com", true)
        assertEquals(CredentialTarget(browser, null), target)
    }

    @Test
    fun insecurePageRequiresThePickerEvenInATrustedBrowser() {
        val http = CredentialMatchPolicy.resolveTarget(browser, "example.com", "HTTP", "example.com", true)
        assertTrue(http.domainVerified)
        assertTrue(http.confirmationRequired)
        assertTrue(CredentialMatchPolicy.matches("example.com", http))
        assertFalse(CredentialMatchPolicy.allowsSilentFill("example.com", http))
        val unknownScheme = CredentialMatchPolicy.resolveTarget(browser, "example.com", null, "example.com", true)
        assertTrue(CredentialMatchPolicy.allowsSilentFill("example.com", unknownScheme))
    }

    @Test
    fun unparseableWebDomainIsNeverStoredAsThePackage() {
        val target = CredentialTarget("com.unknown.browser", "bad domain", domainVerified = false, confirmationRequired = true)
        assertFalse(CredentialMatchPolicy.targetUrl(target).startsWith(CredentialMatchPolicy.APP_SCHEME))
    }

    @Test
    fun webUrlOnlyAllowsHttpAndHttps() {
        assertEquals("https://example.com", CredentialMatchPolicy.webUrl("example.com"))
        assertEquals("http://example.com/a", CredentialMatchPolicy.webUrl("http://example.com/a"))
        assertNull(CredentialMatchPolicy.webUrl("javascript://example.com/%0aalert(1)"))
        assertNull(CredentialMatchPolicy.webUrl("intent://example.com#Intent;end"))
        assertNull(CredentialMatchPolicy.webUrl("file:///sdcard/a"))
        assertNull(CredentialMatchPolicy.webUrl("androidapp://com.example"))
        assertNull(CredentialMatchPolicy.webUrl(" "))
    }

    @Test
    fun matchingSkipsDeletedEntries() {
        val all = listOf(
            credential(1, "example.com"),
            credential(2, "example.com", deleted = true),
            credential(3, "other.com"),
            credential(4, null),
        )
        assertEquals(listOf(1L), CredentialMatchPolicy.matching(all, web("example.com")).map { it.id })
    }
}

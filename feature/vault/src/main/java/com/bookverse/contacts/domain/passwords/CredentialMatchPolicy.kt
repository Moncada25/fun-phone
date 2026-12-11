package com.bookverse.contacts.domain.passwords

import com.bookverse.contacts.data.password.PasswordCredential
import java.net.URI
import java.util.Locale

data class CredentialTarget(
    val packageName: String,
    val webDomain: String?,
    val domainVerified: Boolean = true,
    val confirmationRequired: Boolean = false,
)

object CredentialMatchPolicy {
    const val APP_SCHEME = "androidapp://"

    fun appUrl(packageName: String): String = APP_SCHEME + packageName

    fun targetUrl(target: CredentialTarget): String =
        hostOf(target.webDomain)?.let { "https://$it" }
            ?: target.webDomain?.trim()?.takeIf { it.isNotEmpty() }?.let { "https://$it" }
            ?: appUrl(target.packageName)

    fun hostOf(url: String?): String? {
        val value = url?.trim().orEmpty()
        if (value.isEmpty() || value.startsWith(APP_SCHEME, ignoreCase = true)) return null
        val candidate = if ("://" in value) value else "https://$value"
        val host = runCatching { URI(candidate).host }.getOrNull() ?: return null
        return host.lowercase(Locale.ROOT).removePrefix("www.").trimEnd('.').takeIf { it.isNotEmpty() }
    }

    fun webUrl(url: String?): String? {
        val value = url?.trim().orEmpty()
        if (value.isEmpty() || value.startsWith(APP_SCHEME, ignoreCase = true)) return null
        val candidate = if ("://" in value) value else "https://$value"
        val parsed = runCatching { URI(candidate) }.getOrNull() ?: return null
        val scheme = parsed.scheme?.lowercase(Locale.ROOT)
        if (scheme != "https" && scheme != "http") return null
        return candidate.takeIf { !parsed.host.isNullOrEmpty() }
    }

    fun matchesExactly(storedUrl: String?, target: CredentialTarget): Boolean {
        val stored = storedUrl?.trim().orEmpty()
        if (stored.isEmpty()) return false
        val requestHost = hostOf(target.webDomain)
        if (requestHost == null) {
            return target.webDomain == null && stored == appUrl(target.packageName)
        }
        val storedHost = hostOf(stored) ?: return false
        if ('.' !in storedHost && storedHost != "localhost") return false
        return requestHost == storedHost || requestHost.endsWith(".$storedHost")
    }

    fun resolveTarget(
        packageName: String,
        fieldDomain: String?,
        fieldScheme: String?,
        structureDomain: String?,
        trustedBrowser: Boolean,
    ): CredentialTarget {
        val domain = fieldDomain?.trim()?.takeIf { it.isNotEmpty() }
        if (domain == null) {
            val hostsWebContent = !structureDomain.isNullOrBlank()
            return CredentialTarget(
                packageName = packageName,
                webDomain = null,
                confirmationRequired = !trustedBrowser && hostsWebContent,
            )
        }
        val scheme = fieldScheme?.trim()?.lowercase(Locale.ROOT)?.takeIf { it.isNotEmpty() }
        return CredentialTarget(
            packageName = packageName,
            webDomain = domain,
            domainVerified = trustedBrowser,
            confirmationRequired = !trustedBrowser || (scheme != null && scheme != "https"),
        )
    }

    fun allowsSilentFill(storedUrl: String?, target: CredentialTarget): Boolean =
        !target.confirmationRequired &&
            (target.webDomain == null || target.domainVerified) &&
            matchesExactly(storedUrl, target)

    fun hasUnverifiedDomain(target: CredentialTarget): Boolean =
        target.webDomain != null && !target.domainVerified

    fun displayTarget(target: CredentialTarget): String =
        hostOf(target.webDomain)?.takeUnless { hasUnverifiedDomain(target) } ?: target.packageName

    fun matches(storedUrl: String?, target: CredentialTarget): Boolean =
        !hasUnverifiedDomain(target) &&
            (matchesExactly(storedUrl, target) || matchesKnownService(storedUrl, target))

    private fun matchesKnownService(storedUrl: String?, target: CredentialTarget): Boolean {
        val service = KnownServices.forHost(hostOf(storedUrl)) ?: return false
        val requestHost = hostOf(target.webDomain)
        return when {
            requestHost != null -> KnownServices.coversHost(service, requestHost)
            target.webDomain == null -> target.packageName in service.packages
            else -> false
        }
    }

    fun matching(
        credentials: List<PasswordCredential>,
        target: CredentialTarget,
    ): List<PasswordCredential> =
        credentials.filter { !it.isDeleted && matches(it.url, target) }
}

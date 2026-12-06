package com.bookverse.contacts.domain.contacts

import java.net.URI
import java.net.URLEncoder
import java.util.Locale

/** Only user-requested HTTPS pages may enter the embedded preview. */
object SocialLinkPolicy {
    fun website(raw: String): String? {
        val value = raw.trim()
        if (value.isBlank() || value.any { it.isWhitespace() || it.isISOControl() }) return null
        val candidate = if ("://" in value) value else "https://$value"
        val uri = runCatching { URI(candidate) }.getOrNull() ?: return null
        if (uri.rawUserInfo != null || !isPublicHttps(uri.scheme, uri.host, uri.port)) return null
        return uri.toASCIIString()
    }

    fun isPublicHttps(scheme: String?, rawHost: String?, port: Int): Boolean {
        if (!scheme.equals("https", true) || rawHost.isNullOrBlank() || rawHost.contains('\\') || port !in listOf(-1, 443)) return false
        val host = rawHost.lowercase(Locale.ROOT).trimEnd('.')
        return host.contains('.') && host.none { it == ':' || it == '[' || it == ']' || it.isWhitespace() } &&
            !host.all { it.isDigit() || it == '.' } &&
            LOCAL_SUFFIXES.none { host == it || host.endsWith(".$it") }
    }

    fun display(url: String): String {
        val uri = website(url)?.let { runCatching { URI(it) }.getOrNull() } ?: return url
        val host = uri.host.lowercase(Locale.ROOT).removePrefix("www.")
        val path = uri.rawPath.orEmpty().trimEnd('/')
        val query = uri.rawQuery?.let { "?$it" }.orEmpty()
        return host + path + query
    }

    fun googleSearch(query: String): String =
        "${GOOGLE_HOME}search?q=${URLEncoder.encode(query.trim(), "UTF-8")}"

    fun isSearchEngine(url: String): Boolean {
        val host = website(url)?.let { URI(it).host.lowercase(Locale.ROOT).trimEnd('.') } ?: return false
        return GOOGLE_HOST.containsMatchIn(host)
    }

    fun isDomain(raw: String, domain: String): Boolean {
        val host = website(raw)?.let { URI(it).host.lowercase(Locale.ROOT) } ?: return false
        return host == domain || host.endsWith(".$domain")
    }

    fun home(domain: String): String = "https://www.$domain/"

    fun profile(domain: String, raw: String): String? {
        val input = raw.trim().removePrefix("@")
        if (input.isBlank()) return null
        val username = if (input.contains("://") || input.contains('/') || input.equals(domain, true) || input.equals("www.$domain", true)) {
            val url = website(input) ?: return null
            val uri = URI(url)
            val host = uri.host.lowercase(Locale.ROOT)
            if (host != domain && !host.endsWith(".$domain")) return null
            val parts = uri.path.trim('/').split('/')
            if (domain == FACEBOOK && parts == listOf("profile.php")) {
                val id = facebookProfileId(uri.rawQuery) ?: return null
                return "${home(domain)}profile.php?id=$id"
            }
            if (domain == "linkedin.com") {
                if (parts.size != 2 || parts[0] != "in") return null
                parts[1]
            } else {
                if (parts.size != 1) return null
                parts[0]
            }
        } else input
        if (!username.matches(Regex("[\\p{L}\\p{N}._-]+")) ||
            username.lowercase(Locale.ROOT) in setOf("login", "accounts", "search", "explore", "signup")
        ) return null
        val encoded = URLEncoder.encode(username, "UTF-8").replace("+", "%20")
        val prefix = if (domain == "linkedin.com") "in/" else ""
        return "${home(domain)}$prefix$encoded"
    }

    private fun facebookProfileId(query: String?): String? = query
        ?.split('&')
        ?.firstNotNullOfOrNull { param -> param.removePrefix("id=").takeIf { param.startsWith("id=") } }
        ?.takeIf { id -> id.isNotEmpty() && id.all { it.isDigit() } }

    const val GOOGLE_HOME = "https://www.google.com/"
    private const val FACEBOOK = "facebook.com"
    private val GOOGLE_HOST = Regex("""(^|\.)google\.[a-z]{2,3}(\.[a-z]{2})?$""")
    private val LOCAL_SUFFIXES = listOf("localhost", "local", "internal", "lan", "home", "test", "invalid")
}

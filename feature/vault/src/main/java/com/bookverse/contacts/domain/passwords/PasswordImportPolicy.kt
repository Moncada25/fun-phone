package com.bookverse.contacts.domain.passwords

import com.bookverse.contacts.data.password.PasswordCredential

data class PasswordImportResult(val imported: Int, val skipped: Int)

data class PasswordImportPlan(
    val toImport: List<PasswordCredential>,
    val existing: List<PasswordCredential>,
) {
    val skipped: Int get() = existing.size
}

object PasswordImportPolicy {
    private data class Identity(val name: String, val username: String, val password: String)

    private data class SiteIdentity(val host: String, val username: String, val password: String)

    private fun PasswordCredential.identity() = Identity(name.trim(), username, password)

    private fun PasswordCredential.siteIdentity(): SiteIdentity? =
        CredentialMatchPolicy.hostOf(url)?.let { SiteIdentity(it, username, password) }

    fun plan(
        existing: List<PasswordCredential>,
        incoming: List<PasswordCredential>,
        matchByWebsite: Boolean = false,
    ): PasswordImportPlan {
        val stored = existing.filterNot { it.isDeleted }
        val remaining = stored.groupingBy { it.identity() }.eachCount().toMutableMap()
        val storedSites = if (matchByWebsite) stored.mapNotNull { it.siteIdentity() }.toSet() else emptySet()
        val toImport = mutableListOf<PasswordCredential>()
        val alreadyStored = mutableListOf<PasswordCredential>()
        for (credential in incoming) {
            val identity = credential.identity()
            val matches = remaining[identity] ?: 0
            when {
                matches > 0 -> {
                    remaining[identity] = matches - 1
                    alreadyStored += credential
                }
                credential.siteIdentity() in storedSites -> alreadyStored += credential
                else -> toImport += credential
            }
        }
        return PasswordImportPlan(toImport, alreadyStored)
    }
}

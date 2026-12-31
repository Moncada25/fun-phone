package com.bookverse.contacts.domain.passwords.imports

import com.bookverse.contacts.data.password.PasswordCredential
import com.bookverse.contacts.domain.passwords.CredentialMatchPolicy
import com.bookverse.contacts.domain.passwords.Totp

internal class ImportEntry(
    val name: String = "",
    val username: String = "",
    val password: String = "",
    val urls: List<String> = emptyList(),
    val note: String = "",
    val totp: String = "",
    val extraFields: List<Pair<String, String>> = emptyList(),
    val folder: String? = null,
    val createdAt: Long? = null,
    val updatedAt: Long? = null,
)

internal class ImportCollector(private val now: Long) {
    private val candidates = mutableListOf<ImportCandidate>()
    private val omitted = mutableListOf<OmittedEntry>()

    fun add(entry: ImportEntry) {
        val urls = entry.urls.map(String::trim).filter(String::isNotEmpty).distinct()
        val username = entry.username.trim()
        val name = entry.name.trim()
            .ifEmpty { urls.firstNotNullOfOrNull(CredentialMatchPolicy::hostOf).orEmpty() }
            .ifEmpty { urls.firstOrNull().orEmpty() }
            .ifEmpty { username }
        val totpInput = entry.totp.trim()
        if (name.isEmpty() || (entry.password.isEmpty() && totpInput.isEmpty())) {
            omit(name, OmittedReason.INCOMPLETE)
            return
        }
        val totp = Totp.parse(totpInput)?.let(Totp::toUri)
        val createdAt = entry.createdAt ?: entry.updatedAt ?: now
        candidates += ImportCandidate(
            credential = PasswordCredential(
                name = name,
                username = username,
                password = entry.password,
                note = noteFor(entry, urls, totpInput.takeIf { totp == null }.orEmpty()),
                createdAt = createdAt,
                updatedAt = entry.updatedAt ?: createdAt,
                url = urls.firstOrNull(),
                totp = totp,
            ),
            folderName = entry.folder?.trim()?.takeIf(String::isNotEmpty),
        )
    }

    fun omit(name: String, reason: OmittedReason) {
        omitted += OmittedEntry(name.trim(), reason)
    }

    fun toFile(source: PasswordFileSource) = ParsedPasswordFile(source, candidates, omitted)

    private fun noteFor(entry: ImportEntry, urls: List<String>, unsupportedCode: String): String? {
        val extras = entry.extraFields
            .filter { (_, value) -> value.isNotBlank() }
            .map { (label, value) -> if (label.isBlank()) value.trim() else "${label.trim()}: ${value.trim()}" }
        val code = unsupportedCode.takeIf(String::isNotEmpty)?.let { "TOTP: $it" }
        return (listOf(entry.note.trim()) + urls.drop(1) + extras + code.orEmpty())
            .filter(String::isNotEmpty)
            .joinToString("\n")
            .takeIf(String::isNotEmpty)
    }
}

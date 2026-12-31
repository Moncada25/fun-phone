package com.bookverse.contacts.domain.passwords.imports

import androidx.compose.runtime.Immutable
import com.bookverse.contacts.data.password.PasswordCredential
import com.bookverse.contacts.data.password.PasswordFolder
import com.bookverse.contacts.domain.passwords.PasswordImportPolicy

@Immutable
data class ImportEntryLabel(val name: String, val username: String)

@Immutable
class PasswordImportPreview(
    val source: PasswordFileSource,
    val encryptedFile: Boolean,
    val toAdd: List<ImportEntryLabel>,
    val existing: List<ImportEntryLabel>,
    val omitted: List<OmittedEntry>,
    internal val candidates: List<ImportCandidate>,
    internal val folders: List<PasswordFolder>,
) {
    val remindsToDeleteFile: Boolean get() = !encryptedFile

    companion object {
        fun of(
            file: ParsedPasswordFile,
            stored: List<PasswordCredential>,
            encryptedFile: Boolean,
        ): PasswordImportPreview {
            val plan = PasswordImportPolicy.plan(
                existing = stored,
                incoming = file.candidates.map(ImportCandidate::credential),
                matchByWebsite = file.source != PasswordFileSource.FUN_PHONE,
            )
            val pending = ArrayDeque(plan.toImport)
            val candidates = file.candidates.filter { candidate ->
                val isNew = pending.firstOrNull() === candidate.credential
                if (isNew) pending.removeFirst()
                isNew
            }
            return PasswordImportPreview(
                source = file.source,
                encryptedFile = encryptedFile,
                toAdd = plan.toImport.map(::labelOf),
                existing = plan.existing.map(::labelOf),
                omitted = file.omitted,
                candidates = candidates,
                folders = file.folders,
            )
        }

        private fun labelOf(credential: PasswordCredential) =
            ImportEntryLabel(credential.name, credential.username)
    }
}

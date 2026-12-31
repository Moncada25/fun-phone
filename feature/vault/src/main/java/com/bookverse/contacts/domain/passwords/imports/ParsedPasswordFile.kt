package com.bookverse.contacts.domain.passwords.imports

import androidx.compose.runtime.Immutable
import com.bookverse.contacts.data.password.PasswordCredential
import com.bookverse.contacts.data.password.PasswordFolder
import java.io.IOException

enum class PasswordFileSource {
    FUN_PHONE,
    BROWSER,
    BITWARDEN,
    KEEPASS,
}

enum class PasswordFileProblem {
    UNKNOWN_FORMAT,
    KEEPASS_DATABASE,
    BITWARDEN_ENCRYPTED,
}

class PasswordFileException(val problem: PasswordFileProblem) : IOException(problem.name)

enum class OmittedReason {
    INCOMPLETE,
    NOT_A_LOGIN,
    IN_RECYCLE_BIN,
}

@Immutable
data class OmittedEntry(val name: String, val reason: OmittedReason)

data class ImportCandidate(
    val credential: PasswordCredential,
    val folderName: String? = null,
)

data class ParsedPasswordFile(
    val source: PasswordFileSource,
    val candidates: List<ImportCandidate>,
    val omitted: List<OmittedEntry> = emptyList(),
    val folders: List<PasswordFolder> = emptyList(),
)

package com.bookverse.contacts.security

import java.security.GeneralSecurityException

class VaultKeyUnavailableException(cause: Throwable? = null) :
    IllegalStateException("Encryption key unavailable", cause)

internal sealed interface StoredDek {
    data object Missing : StoredDek
    data object Invalid : StoredDek
    class Present(val wrapped: ByteArray) : StoredDek
}

internal object DekRecoveryPolicy {
    fun resolve(
        stored: StoredDek,
        unwrap: (ByteArray) -> ByteArray,
        migrateLegacy: () -> ByteArray?,
        create: () -> ByteArray,
    ): ByteArray = when (stored) {
        StoredDek.Missing -> migrateLegacy() ?: create()
        StoredDek.Invalid -> migrateLegacy() ?: throw VaultKeyUnavailableException()
        is StoredDek.Present -> try {
            unwrap(stored.wrapped)
        } catch (exception: GeneralSecurityException) {
            migrateLegacy() ?: throw VaultKeyUnavailableException(exception)
        } catch (exception: VaultKeyUnavailableException) {
            migrateLegacy() ?: throw exception
        }
    }
}

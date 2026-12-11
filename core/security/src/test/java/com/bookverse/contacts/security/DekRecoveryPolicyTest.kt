package com.bookverse.contacts.security

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Test
import javax.crypto.AEADBadTagException

class DekRecoveryPolicyTest {
    private val storedKey = byteArrayOf(1, 2, 3)
    private val legacyKey = byteArrayOf(4, 5, 6)
    private val freshKey = byteArrayOf(7, 8, 9)
    private var created = 0

    private fun resolve(
        stored: StoredDek,
        unwrap: (ByteArray) -> ByteArray = { storedKey },
        legacy: ByteArray? = null,
    ): ByteArray = DekRecoveryPolicy.resolve(
        stored = stored,
        unwrap = unwrap,
        migrateLegacy = { legacy },
        create = {
            created++
            freshKey
        },
    )

    @Test
    fun unwrapsAnExistingKeyWithoutCreatingAnother() {
        assertArrayEquals(storedKey, resolve(StoredDek.Present(byteArrayOf(0))))
        assertEquals(0, created)
    }

    @Test
    fun createsAKeyOnlyWhenNothingIsStored() {
        assertArrayEquals(freshKey, resolve(StoredDek.Missing))
        assertEquals(1, created)
    }

    @Test
    fun prefersTheLegacyKeyOverCreatingANewOne() {
        assertArrayEquals(legacyKey, resolve(StoredDek.Missing, legacy = legacyKey))
        assertEquals(0, created)
    }

    @Test
    fun neverReplacesAStoredKeyThatCannotBeUnwrapped() {
        val failure = AEADBadTagException("synthetic")
        val error = assertThrows(VaultKeyUnavailableException::class.java) {
            resolve(StoredDek.Present(byteArrayOf(0)), unwrap = { throw failure })
        }
        assertSame(failure, error.cause)
        assertEquals(0, created)
    }

    @Test
    fun keepsTheStoredKeyWhenTheKeystoreIsUnavailable() {
        val failure = VaultKeyUnavailableException()
        val error = assertThrows(VaultKeyUnavailableException::class.java) {
            resolve(StoredDek.Present(byteArrayOf(0)), unwrap = { throw failure })
        }
        assertSame(failure, error)
        assertEquals(0, created)
    }

    @Test
    fun recoversFromTheLegacyKeyWhenUnwrapFails() {
        val recovered = resolve(
            StoredDek.Present(byteArrayOf(0)),
            unwrap = { throw AEADBadTagException("synthetic") },
            legacy = legacyKey,
        )
        assertArrayEquals(legacyKey, recovered)
        assertEquals(0, created)
    }

    @Test
    fun neverReplacesAnUndecodableStoredKey() {
        assertThrows(VaultKeyUnavailableException::class.java) { resolve(StoredDek.Invalid) }
        assertEquals(0, created)
        assertArrayEquals(legacyKey, resolve(StoredDek.Invalid, legacy = legacyKey))
    }
}

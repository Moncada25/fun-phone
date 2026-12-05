package com.bookverse.contacts.security

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.File
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinAuthenticatorTest {
    @Test
    fun serializesAttemptsAcrossConcurrentAuthenticatorInstances() = runTest {
        val file = File.createTempFile("pin-concurrent", ".preferences_pb").apply { delete(); deleteOnExit() }
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope, produceFile = { file })
        store.edit { it[stringPreferencesKey("password_pin_hash")] = "03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4" }
        val attempts = (1..5).map { async { PinAuthenticator(store) { 100_000L }.verify("0000") } }.awaitAll()
        assertEquals(4, attempts.count { it == PinResult.Invalid })
        assertEquals(1, attempts.count { it == PinResult.Locked(30) })
        assertEquals(PinResult.Locked(30), PinAuthenticator(store) { 100_000L }.verify("1234"))
    }

    @Test
    fun migratesOnlyAfterSuccessfulAuthenticationAndPersistsLockout() = runTest {
        val file = File.createTempFile("pin-auth", ".preferences_pb").apply { delete(); deleteOnExit() }
        val store = PreferenceDataStoreFactory.create(scope = backgroundScope, produceFile = { file })
        val hashKey = stringPreferencesKey("password_pin_hash")
        val legacy = "03ac674216f3e15c761ee1a5e255f067953623c8b388b4459e13f978d7c846f4"
        store.edit { it[hashKey] = legacy }
        var time = 100_000L
        val authenticator = PinAuthenticator(store) { time }
        repeat(4) { assertEquals(PinResult.Invalid, authenticator.verify("0000")) }
        assertEquals(legacy, store.data.first()[hashKey])
        assertEquals(PinResult.Locked(30), authenticator.verify("0000"))
        assertEquals(PinResult.Locked(30), PinAuthenticator(store) { time }.verify("1234"))
        time = 0L
        assertEquals(PinResult.Locked(30), PinAuthenticator(store) { time }.verify("1234"))
        time += 30_001
        assertEquals(PinResult.Valid, authenticator.verify("1234"))
        assertTrue(store.data.first()[hashKey]!!.startsWith("pbkdf2-sha256:600000:"))
        authenticator.configureBiometric()
        assertEquals("BIOMETRIC", store.data.first()[stringPreferencesKey("password_auth_method")])
        assertEquals(null, store.data.first()[hashKey])
        authenticator.configure("1234")
        assertEquals("PIN", store.data.first()[stringPreferencesKey("password_auth_method")])
        assertTrue(store.data.first()[hashKey]!!.startsWith("pbkdf2-sha256:600000:"))
        authenticator.clear()
        assertEquals(null, store.data.first()[stringPreferencesKey("password_auth_method")])
        assertEquals(null, store.data.first()[hashKey])
    }

    private fun testStore(scope: kotlinx.coroutines.CoroutineScope, name: String) =
        PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { File.createTempFile(name, ".preferences_pb").apply { delete(); deleteOnExit() } },
        )

    @Test
    fun lockoutGrowsUpToOneHourAndResetsOnSuccess() = runTest {
        val store = testStore(backgroundScope, "pin-progressive")
        var time = 1_000_000L
        val authenticator = PinAuthenticator(store) { time }
        authenticator.configure("123456")
        val expected = listOf(30, 60, 300, 900, 3600, 3600)
        expected.forEach { seconds ->
            repeat(PinAuthenticator.ATTEMPTS_PER_LOCKOUT - 1) { assertEquals(PinResult.Invalid, authenticator.verify("000000")) }
            assertEquals(PinResult.Locked(seconds), authenticator.verify("000000"))
            assertEquals(PinResult.Locked(seconds), authenticator.verify("123456"))
            time += seconds * 1000L + 1
        }
        assertEquals(PinResult.Valid, authenticator.verify("123456"))
        repeat(PinAuthenticator.ATTEMPTS_PER_LOCKOUT - 1) { authenticator.verify("000000") }
        assertEquals(PinResult.Locked(30), authenticator.verify("000000"))
    }

    @Test
    fun rebootRequiresTheActiveWaitAndCorruptDeadlinesAreBounded() = runTest {
        val store = testStore(backgroundScope, "pin-reboot")
        var time = 1_000_000L
        val authenticator = PinAuthenticator(store) { time }
        authenticator.configure("1234")
        repeat(2) {
            repeat(PinAuthenticator.ATTEMPTS_PER_LOCKOUT) { authenticator.verify("0000") }
            time += 30_001
        }
        time = 5_000L
        assertEquals(PinResult.Locked(60), authenticator.verify("1234"))
        time += 60_001
        assertEquals(PinResult.Valid, authenticator.verify("1234"))

        repeat(PinAuthenticator.ATTEMPTS_PER_LOCKOUT) { authenticator.verify("0000") }
        store.edit { it[longPreferencesKey("password_pin_blocked_until_elapsed")] = Long.MAX_VALUE }
        assertEquals(PinResult.Locked(30), authenticator.verify("1234"))
        time += 30_001
        assertEquals(PinResult.Valid, authenticator.verify("1234"))
    }

    @Test
    fun lockoutStateFromPreviousVersionKeepsItsThirtySecondWait() = runTest {
        val store = testStore(backgroundScope, "pin-upgrade")
        val time = 1_000_000L
        PinAuthenticator(store) { time }.configure("1234")
        store.edit {
            it[longPreferencesKey("password_pin_blocked_until_elapsed")] = time + 10_000
            it[longPreferencesKey("password_pin_last_elapsed")] = time - 20_000
            it[intPreferencesKey("password_pin_failures")] = 0
        }
        assertEquals(PinResult.Locked(10), PinAuthenticator(store) { time }.verify("1234"))
        assertEquals(PinResult.Valid, PinAuthenticator(store) { time + 10_001 }.verify("1234"))
    }

    @Test
    fun clearAndReconfigureResetTheLockoutLevel() = runTest {
        val store = testStore(backgroundScope, "pin-reset")
        var time = 1_000_000L
        val authenticator = PinAuthenticator(store) { time }
        authenticator.configure("1234")
        repeat(3) {
            repeat(PinAuthenticator.ATTEMPTS_PER_LOCKOUT) { authenticator.verify("0000") }
            time += 3_600_001
        }
        authenticator.configure("87654321")
        assertEquals(null, store.data.first()[intPreferencesKey("password_pin_lockout_level")])
        repeat(PinAuthenticator.ATTEMPTS_PER_LOCKOUT - 1) { authenticator.verify("0000") }
        assertEquals(PinResult.Locked(30), authenticator.verify("0000"))
        time += 30_001
        assertEquals(PinResult.Valid, authenticator.verify("87654321"))
    }
}

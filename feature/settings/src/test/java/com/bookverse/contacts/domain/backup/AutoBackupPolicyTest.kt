package com.bookverse.contacts.domain.backup

import androidx.datastore.preferences.core.mutablePreferencesOf
import com.bookverse.contacts.data.backup.AutoBackupStore
import com.bookverse.contacts.data.backup.autoBackupProblemRes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.util.Locale

class AutoBackupPolicyTest {
    private val day = 24L * 60 * 60 * 1_000
    private val now = 1_800_000_000_000L

    @Test
    fun isOffAndWithoutTheVaultByDefault() {
        val settings = AutoBackupStore.settingsFrom(mutablePreferencesOf())

        assertEquals(AutoBackupSettings(), settings)
        assertFalse(settings.enabled)
        assertFalse(settings.includeVault)
    }

    @Test
    fun aCopyIsDueOnlyWhenMostOfThePeriodHasPassed() {
        assertTrue(AutoBackupPolicy.isDue(now, null, AutoBackupFrequency.DAILY))
        assertFalse(AutoBackupPolicy.isDue(now, now - day / 2, AutoBackupFrequency.DAILY))
        assertTrue(AutoBackupPolicy.isDue(now, now - day * 20 / 24, AutoBackupFrequency.DAILY))
        assertFalse(AutoBackupPolicy.isDue(now, now - 5 * day, AutoBackupFrequency.WEEKLY))
        assertTrue(AutoBackupPolicy.isDue(now, now - 7 * day, AutoBackupFrequency.WEEKLY))
        assertFalse(AutoBackupPolicy.isDue(now, now - 20 * day, AutoBackupFrequency.MONTHLY))
    }

    @Test
    fun aClockMovedBackDoesNotStopTheCopies() {
        assertTrue(AutoBackupPolicy.isDue(now, now + 400 * day, AutoBackupFrequency.MONTHLY))
    }

    @Test
    fun fileNamesUseTheSameDigitsInEveryLanguage() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale.forLanguageTag("ar-EG-u-nu-arab"))
            assertEquals(
                "funphone-auto-ab12-20261231-090507.funphonebackup",
                AutoBackupPolicy.fileName("ab12", LocalDateTime.of(2026, 12, 31, 9, 5, 7)),
            )
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun rotationDeletesOnlyTheOldestCopiesOfThisInstallation() {
        val own = (1..5).map { StoredBackup("own$it", AutoBackupPolicy.fileName("ab12", LocalDateTime.of(2026, 1, it, 0, 0))) }
        val others = listOf(
            StoredBackup("manual", "funphone-2026-01-01.funphonebackup"),
            StoredBackup("phone", AutoBackupPolicy.fileName("ffff", LocalDateTime.of(2020, 1, 1, 0, 0))),
            StoredBackup("photo", "photo.jpg"),
            StoredBackup("similar", own.first().name + ".bak"),
        )

        val obsolete = AutoBackupPolicy.obsolete((own + others).shuffled(), "ab12", 3)

        assertEquals(listOf("own2", "own1"), obsolete.map { it.id })
        assertEquals(4, AutoBackupPolicy.obsolete(own, "ab12", 0).size)
    }

    @Test
    fun changingTheFolderForgetsTheLastCopyButKeepsTheOptions() {
        val preferences = mutablePreferencesOf()
        AutoBackupStore.applyEnable(preferences, "content://a", "ciphertext")
        AutoBackupStore.applyResult(preferences, AutoBackupResult.SUCCESS, now)
        AutoBackupStore.applyFolder(preferences, "content://a")
        assertEquals(now, AutoBackupStore.settingsFrom(preferences).lastSuccessAt)

        AutoBackupStore.applyFolder(preferences, "content://b")

        val settings = AutoBackupStore.settingsFrom(preferences)
        assertEquals("content://b", settings.folderUri)
        assertNull(settings.lastSuccessAt)
        assertNull(settings.lastResult)
    }

    @Test
    fun aFailureKeepsTheDateOfTheLastGoodCopy() {
        val preferences = mutablePreferencesOf()
        AutoBackupStore.applyEnable(preferences, "content://a", "ciphertext")
        AutoBackupStore.applyResult(preferences, AutoBackupResult.SUCCESS, now)
        AutoBackupStore.applyResult(preferences, AutoBackupResult.FOLDER_UNAVAILABLE, now + day)

        val settings = AutoBackupStore.settingsFrom(preferences)
        assertEquals(now, settings.lastSuccessAt)
        assertEquals(now + day, settings.lastRunAt)
        assertEquals(AutoBackupResult.FOLDER_UNAVAILABLE, settings.lastResult)
        assertNotNull(autoBackupProblemRes(settings.lastResult))
        assertTrue(settings.hasProblem)
        assertFalse(AutoBackupSettings(lastResult = AutoBackupResult.SUCCESS).hasProblem)
        assertFalse(AutoBackupSettings().hasProblem)
        assertNull(autoBackupProblemRes(AutoBackupResult.SUCCESS))
    }

    @Test
    fun turningItOffErasesThePassphraseTheFolderAndTheVaultChoice() {
        val passphraseKey = androidx.datastore.preferences.core.stringPreferencesKey("auto_backup_passphrase")
        val vaultKey = androidx.datastore.preferences.core.booleanPreferencesKey("auto_backup_include_vault")
        val preferences = mutablePreferencesOf(passphraseKey to "ciphertext", vaultKey to true)
        AutoBackupStore.applyFolder(preferences, "content://a")
        assertTrue(AutoBackupStore.settingsFrom(preferences).hasPassphrase)

        AutoBackupStore.applyDisable(preferences)

        assertNull(preferences[passphraseKey])
        assertEquals(AutoBackupSettings(), AutoBackupStore.settingsFrom(preferences))
    }

    @Test
    fun aCopyWithoutContactsIsAProblemAndIsNotRepeatedBeforeItsTime() {
        val preferences = mutablePreferencesOf()
        AutoBackupStore.applyEnable(preferences, "content://a", "ciphertext")
        AutoBackupStore.applyResult(preferences, AutoBackupPolicy.resultFor(includesContacts = true), now)
        AutoBackupStore.applyResult(preferences, AutoBackupPolicy.resultFor(includesContacts = false), now + 7 * day)

        val settings = AutoBackupStore.settingsFrom(preferences)

        assertEquals(AutoBackupResult.CONTACTS_MISSING, settings.lastResult)
        assertTrue(settings.hasProblem)
        assertNotNull(autoBackupProblemRes(settings.lastResult))
        assertEquals("the last full copy keeps its date", now, settings.lastSuccessAt)
        assertFalse(AutoBackupPolicy.isDue(now + 8 * day, settings.lastCopyAt, AutoBackupFrequency.WEEKLY))
        assertTrue(AutoBackupPolicy.isDue(now + 14 * day, settings.lastCopyAt, AutoBackupFrequency.WEEKLY))
    }

    @Test
    fun copiesWithoutContactsNeverPushOutTheOnesThatHaveThemAndHaveTheirOwnLimit() {
        fun copies(year: Int, includesContacts: Boolean) = (1..5).map { month ->
            val name = AutoBackupPolicy.fileName("ab12", LocalDateTime.of(year, month, 1, 0, 0), includesContacts)
            StoredBackup("$year-$month", name)
        }
        val files = copies(2025, includesContacts = true) + copies(2026, includesContacts = false)

        val afterPartial = AutoBackupPolicy.obsolete(files, "ab12", 3, includesContacts = false)
        val afterFull = AutoBackupPolicy.obsolete(files, "ab12", 3, includesContacts = true)

        assertEquals(listOf("2026-2", "2026-1"), afterPartial.map { it.id })
        assertEquals(listOf("2025-2", "2025-1"), afterFull.map { it.id })
    }

    @Test
    fun missingContactsAreAnnouncedOnceAndOtherProblemsEveryTime() {
        val missing = AutoBackupResult.CONTACTS_MISSING
        val lost = AutoBackupResult.FOLDER_UNAVAILABLE

        assertTrue(AutoBackupPolicy.shouldNotify(null, missing))
        assertTrue(AutoBackupPolicy.shouldNotify(AutoBackupResult.SUCCESS, missing))
        assertFalse(AutoBackupPolicy.shouldNotify(missing, missing))
        assertTrue(AutoBackupPolicy.shouldNotify(lost, lost))
        assertTrue(AutoBackupPolicy.shouldNotify(missing, AutoBackupResult.SUCCESS))
    }

    @Test
    fun thePassphraseIsStoredOnlyWhileTheBackupIsOn() {
        val preferences = mutablePreferencesOf()

        AutoBackupStore.applyPassphrase(preferences, "ciphertext")
        assertFalse(AutoBackupStore.settingsFrom(preferences).hasPassphrase)

        AutoBackupStore.applyEnable(preferences, "content://a", "ciphertext")
        AutoBackupStore.applyPassphrase(preferences, "changed")
        assertTrue(AutoBackupStore.settingsFrom(preferences).run { enabled && hasPassphrase })

        AutoBackupStore.applyDisable(preferences)
        AutoBackupStore.applyPassphrase(preferences, "late")
        AutoBackupStore.applyResult(preferences, AutoBackupResult.FAILED, now)
        assertEquals(AutoBackupSettings(), AutoBackupStore.settingsFrom(preferences))
    }
}

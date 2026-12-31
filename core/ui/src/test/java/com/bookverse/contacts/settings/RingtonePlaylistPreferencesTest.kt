package com.bookverse.contacts.settings

import androidx.datastore.preferences.core.mutablePreferencesOf
import com.bookverse.contacts.domain.call.ContactRingtone
import com.bookverse.contacts.domain.call.IncludedRingtone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RingtonePlaylistPreferencesTest {
    private val prefs = mutablePreferencesOf()

    @Test
    fun startsWithThePhoneDefaultAndEveryIncludedRingtoneReady() {
        val settings = settings()

        assertFalse(settings.random)
        assertEquals(ContactRingtone.Default, settings.fixed)
        assertEquals(IncludedRingtone.entries.toSet(), settings.playlist.included)
        assertEquals(emptyList<Any>(), settings.playlist.own)
    }

    @Test
    fun unmarkingEveryIncludedRingtoneIsKept() {
        IncludedRingtone.entries.forEach { CallPreferences.applyIncludedRingtone(prefs, it, playable = false) }

        assertEquals(emptySet<IncludedRingtone>(), settings().playlist.included)
    }

    @Test
    fun marksAndUnmarksOneRingtone() {
        CallPreferences.applyIncludedRingtone(prefs, IncludedRingtone.NEON, playable = false)
        assertEquals(
            IncludedRingtone.entries.toSet() - IncludedRingtone.NEON,
            settings().playlist.included,
        )

        CallPreferences.applyIncludedRingtone(prefs, IncludedRingtone.NEON, playable = true)
        assertEquals(IncludedRingtone.entries.toSet(), settings().playlist.included)
    }

    @Test
    fun readsBackEachGeneralRingtone() {
        listOf(
            ContactRingtone.Silent,
            ContactRingtone.Custom("content://synthetic/ringtone"),
            ContactRingtone.Included(IncludedRingtone.NEON, "com.bookverse.contacts"),
            ContactRingtone.Default,
        ).forEach { ringtone ->
            CallPreferences.applyCallRingtone(prefs, ringtone)

            assertEquals(ringtone, settings().fixed)
        }
    }

    @Test
    fun choosingAGeneralRingtoneTurnsRandomOff() {
        CallPreferences.applyRandomRingtone(prefs)
        assertTrue(settings().random)

        CallPreferences.applyCallRingtone(prefs, ContactRingtone.Silent)

        assertFalse(settings().random)
        assertEquals(ContactRingtone.Silent, settings().fixed)
    }

    private fun settings() = CallPreferences.callRingtoneSettingsFrom(prefs)
}

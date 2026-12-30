package com.bookverse.contacts.settings

import androidx.datastore.preferences.core.mutablePreferencesOf
import com.bookverse.contacts.domain.call.IncludedRingtone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class RingtonePlaylistPreferencesTest {
    private val prefs = mutablePreferencesOf()

    @Test
    fun startsWithThePhoneDefaultAndEveryIncludedRingtoneReady() {
        val playlist = CallPreferences.ringtonePlaylistFrom(prefs)

        assertFalse(playlist.random)
        assertEquals(IncludedRingtone.entries.toSet(), playlist.included)
        assertEquals(emptyList<Any>(), playlist.own)
    }

    @Test
    fun unmarkingEveryIncludedRingtoneIsKept() {
        IncludedRingtone.entries.forEach { CallPreferences.applyIncludedRingtone(prefs, it, playable = false) }

        assertEquals(emptySet<IncludedRingtone>(), CallPreferences.ringtonePlaylistFrom(prefs).included)
    }

    @Test
    fun marksAndUnmarksOneRingtone() {
        CallPreferences.applyIncludedRingtone(prefs, IncludedRingtone.NEON, playable = false)
        assertEquals(
            IncludedRingtone.entries.toSet() - IncludedRingtone.NEON,
            CallPreferences.ringtonePlaylistFrom(prefs).included,
        )

        CallPreferences.applyIncludedRingtone(prefs, IncludedRingtone.NEON, playable = true)
        assertEquals(IncludedRingtone.entries.toSet(), CallPreferences.ringtonePlaylistFrom(prefs).included)
    }
}

package com.bookverse.contacts.domain.call

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RingtonePlaylistPolicyTest {
    private val song = PlaylistRingtone.Own("7f0c", "My song")
    private val playlist = RingtonePlaylist(random = true, own = listOf(song))

    @Test
    fun picksNothingWhileRandomIsOff() {
        assertNull(next(playlist.copy(random = false)))
    }

    @Test
    fun picksNothingWhenTheContactHasItsOwnChoice() {
        listOf(
            ContactRingtone.Silent,
            ContactRingtone.Custom("content://synthetic/ringtone"),
            ContactRingtone.Included(IncludedRingtone.NEON, "com.bookverse.contacts"),
        ).forEach { choice -> assertNull(next(playlist, contactRingtone = choice)) }
    }

    @Test
    fun picksNothingFromAnEmptyList() {
        assertNull(next(RingtonePlaylist(random = true, included = emptySet())))
    }

    @Test
    fun neverRepeatsTheLastRingtoneWhenThereAreOthers() {
        val random = Random(7)
        var last: String? = null
        repeat(500) {
            val picked = checkNotNull(next(playlist, last, random = random)).key
            assertNotEquals(last, picked)
            last = picked
        }
    }

    @Test
    fun reachesEveryRingtoneOfTheList() {
        val random = Random(7)
        val picked = (1..500).mapNotNull { next(playlist, random = random) }.toSet()

        assertEquals(playlist.ringtones.toSet(), picked)
        assertEquals(IncludedRingtone.entries.size + 1, picked.size)
    }

    @Test
    fun repeatsTheOnlyRingtoneOfTheList() {
        val single = RingtonePlaylist(random = true, included = emptySet(), own = listOf(song))

        assertEquals(song, next(single, lastPlayedKey = song.key))
    }

    @Test
    fun readsBackTheOwnRingtonesItStores() {
        val own = listOf(song, PlaylistRingtone.Own("91ab", "Canción \"ñ\", 2"))

        assertEquals(own, RingtonePlaylistPolicy.decodeOwn(RingtonePlaylistPolicy.encodeOwn(own)))
    }

    @Test
    fun skipsStoredOwnRingtonesThatAreDamagedOrLeaveTheirFolder() {
        val stored = """[{"id":"7f0c","name":"My song"},{"id":"../settings","name":"x"},{"name":"y"},3]"""

        assertEquals(listOf(song), RingtonePlaylistPolicy.decodeOwn(stored))
        assertTrue(RingtonePlaylistPolicy.decodeOwn("not json").isEmpty())
        assertTrue(RingtonePlaylistPolicy.decodeOwn(null).isEmpty())
    }

    @Test
    fun countsTheSlotsLeftForOwnRingtones() {
        val full = List(RingtonePlaylistPolicy.MAX_OWN_RINGTONES) { PlaylistRingtone.Own("$it", "Song $it") }

        assertEquals(RingtonePlaylistPolicy.MAX_OWN_RINGTONES - 1, RingtonePlaylistPolicy.remainingSlots(listOf(song)))
        assertEquals(0, RingtonePlaylistPolicy.remainingSlots(full))
    }

    @Test
    fun namesARingtoneAfterItsFileWithoutTheExtension() {
        assertEquals("My song", RingtonePlaylistPolicy.nameFromFile("My song.mp3"))
        assertEquals("Vol. 2", RingtonePlaylistPolicy.nameFromFile("Vol. 2.ogg"))
        assertEquals("Recording", RingtonePlaylistPolicy.nameFromFile("Recording"))
        assertNull(RingtonePlaylistPolicy.nameFromFile("  "))
        assertNull(RingtonePlaylistPolicy.nameFromFile(null))
    }

    private fun next(
        playlist: RingtonePlaylist,
        lastPlayedKey: String? = null,
        contactRingtone: ContactRingtone = ContactRingtone.Default,
        random: Random = Random(1),
    ) = RingtonePlaylistPolicy.next(playlist, contactRingtone, lastPlayedKey, random)
}

package com.bookverse.contacts.domain.call

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class IncludedRingtoneTest {
    @Test
    fun readsBackEveryRingtoneItStores() {
        IncludedRingtone.entries.forEach { ringtone ->
            assertEquals(ringtone, IncludedRingtone.fromStoredUri(ringtone.storedUri("com.bookverse.contacts")))
        }
    }

    @Test
    fun recognizesARingtoneChosenInAnotherEditionOfTheApp() {
        val uri = IncludedRingtone.NEON.storedUri("com.bookverse.contacts.community")

        assertEquals(IncludedRingtone.NEON, IncludedRingtone.fromStoredUri(uri))
    }

    @Test
    fun ignoresSoundsThatAreNotIncluded() {
        listOf(
            "content://media/internal/audio/media/42",
            "android.resource://com.example.other/raw/ringtone_neon",
            "android.resource://com.bookverse.contactsfake/raw/ringtone_neon",
            "android.resource://com.bookverse.contacts/raw/ringtone_missing",
        ).forEach { uri -> assertNull(uri, IncludedRingtone.fromStoredUri(uri)) }
    }

    @Test
    fun everyRingtoneHasItsSoundFile() {
        IncludedRingtone.entries.forEach { ringtone ->
            val name = ringtone.storedUri("com.bookverse.contacts").substringAfterLast('/')
            assertTrue(name, File("src/main/res/raw/$name.ogg").isFile)
        }
    }
}

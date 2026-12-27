package com.bookverse.contacts.domain.call

import org.junit.Assert.assertEquals
import org.junit.Test

class ContactRingtoneTest {
    @Test
    fun usesThePhoneRingtone_whenTheContactHasNone() {
        assertEquals(ContactRingtone.Default, ContactRingtone.fromStoredValue(null))
    }

    @Test
    fun usesThePhoneRingtone_whenTheContactsLibraryStoredTheWordNull() {
        assertEquals(ContactRingtone.Default, ContactRingtone.fromStoredValue("null"))
    }

    @Test
    fun usesThePhoneRingtone_whenThePickerReturnedTheSystemDefault() {
        assertEquals(
            ContactRingtone.Default,
            ContactRingtone.fromStoredValue("content://settings/system/ringtone"),
        )
        assertEquals(
            ContactRingtone.Default,
            ContactRingtone.fromStoredValue("content://settings/system/ringtone?title=Synthetic"),
        )
    }

    @Test
    fun staysSilent_whenTheStoredValueIsEmpty() {
        assertEquals(ContactRingtone.Silent, ContactRingtone.fromStoredValue(""))
    }

    @Test
    fun keepsTheChosenRingtone() {
        val uri = "content://media/internal/audio/media/42?title=Synthetic&canonical=1"

        assertEquals(ContactRingtone.Custom(uri), ContactRingtone.fromStoredValue(uri))
    }
}

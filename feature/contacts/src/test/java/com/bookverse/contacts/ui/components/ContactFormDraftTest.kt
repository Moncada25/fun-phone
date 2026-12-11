package com.bookverse.contacts.ui.components

import com.bookverse.contacts.data.model.ContactPhone
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactFormDraftTest {
    @Test
    fun untouchedFormHasNoChanges() {
        assertFalse(contactFormHasChanges(snapshot(), snapshot()))
    }

    @Test
    fun blankPhoneRowsAreNotChanges() {
        val current = snapshot(phones = listOf(ContactPhone("  ", type = null, countryCode = "+57")))

        assertFalse(contactFormHasChanges(snapshot(), current))
    }

    @Test
    fun typedTextIsAChange() {
        assertTrue(contactFormHasChanges(snapshot(), snapshot(name = "Synthetic")))
        assertTrue(contactFormHasChanges(snapshot(), snapshot(notes = "Synthetic note")))
    }

    @Test
    fun editedPhoneIsAChange() {
        val initial = snapshot(phones = listOf(ContactPhone("5550100", type = null)))
        val current = snapshot(phones = listOf(ContactPhone("5550101", type = null)))

        assertTrue(contactFormHasChanges(initial, current))
    }

    @Test
    fun pickedMediaAndBackgroundsAreChanges() {
        assertTrue(contactFormHasChanges(snapshot(), snapshot(photoUri = "content://synthetic/photo")))
        assertTrue(contactFormHasChanges(snapshot(), snapshot(ringtoneUri = "content://synthetic/ringtone")))
        assertTrue(contactFormHasChanges(snapshot(), snapshot(backgroundsChanged = true)))
        assertTrue(contactFormHasChanges(snapshot(), snapshot(pendingTagIds = setOf(1L))))
    }

    private fun snapshot(
        name: String = "",
        notes: String = "",
        phones: List<ContactPhone> = emptyList(),
        photoUri: String? = null,
        ringtoneUri: String? = null,
        pendingTagIds: Set<Long> = emptySet(),
        backgroundsChanged: Boolean = false,
    ) = ContactFormSnapshot(
        name = name,
        email = "",
        company = "",
        notes = notes,
        phones = phones,
        photoUri = photoUri,
        birthday = null,
        socialNetworks = emptyList(),
        ringtoneUri = ringtoneUri,
        pendingTagIds = pendingTagIds,
        backgroundsChanged = backgroundsChanged,
    )
}

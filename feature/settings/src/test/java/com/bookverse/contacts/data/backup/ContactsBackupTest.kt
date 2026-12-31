package com.bookverse.contacts.data.backup

import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactAccount
import com.bookverse.contacts.data.model.ContactPhone
import contacts.core.entities.PhoneEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactsBackupTest {
    private val account = ContactAccount("ana@example.com", "com.example")

    private fun contact(
        name: String,
        vararg numbers: String,
        email: String? = null,
        favorite: Boolean = false,
    ) = Contact(
        id = "9",
        name = name,
        phones = numbers.map { ContactPhone(it, PhoneEntity.Type.WORK) },
        birthday = 1_000L,
        email = email,
        company = "Example Inc",
        isFavorite = favorite,
        socialMedia = listOf("https://example.com/ana"),
        notes = "línea 1\nlínea 2",
    )

    private fun roundTrip(backup: ContactsBackup): ContactsBackup =
        BackupPayload.decode(BackupPayload.encode(backup), ContactsBackup::class.java)

    @Test
    fun contactsRoundTripWithEveryEmailAndField() {
        val ana = contact("Ana Ñandú", "+57 300 000 0001", "6010000002", email = "ana@example.com", favorite = true)
        val backup = roundTrip(
            ContactsBackup(listOf(ContactsBackupMapper.toBackup(ana, listOf("ana@example.com", "work@example.com")))),
        )

        val draft = ContactsBackupMapper.missingContacts(backup, emptyList(), account).single()

        assertEquals(ana.copy(id = "", accounts = listOf(account)), draft.contact)
        assertEquals(listOf("work@example.com"), draft.additionalEmails)
    }

    @Test
    fun restoringTwiceDoesNotDuplicate() {
        val people = listOf(contact("Ana", "3000000001"), contact("Bea", "3000000002"))
        val backup = roundTrip(ContactsBackup(people.map { ContactsBackupMapper.toBackup(it, emptyList()) }))

        assertEquals(2, ContactsBackupMapper.missingContacts(backup, emptyList(), account).size)
        assertEquals(
            listOf("Bea"),
            ContactsBackupMapper.missingContacts(backup, people.take(1), account).map { it.contact.name },
        )
        assertTrue(ContactsBackupMapper.missingContacts(backup, people, account).isEmpty())
    }

    @Test
    fun aContactWithoutANameKeepsOnlyItsNumber() {
        val unnamed = ContactsBackupMapper.toBackup(contact("3000000003", "3000000003"), emptyList())

        assertEquals(null, unnamed.name)
        val draft = ContactsBackupMapper.missingContacts(roundTrip(ContactsBackup(listOf(unnamed))), emptyList(), account)
        assertEquals("", draft.single().contact.name)
    }

    @Test
    fun toleratesMissingFieldsUnknownTypesAndEntriesWithoutNumbers() {
        val json = """{"items":[{"name":"Cut","phones":[{"number":"3000000004","type":"HOLOGRAM"},{}]},{"name":"None"},{}]}"""
        val backup = BackupPayload.decode(json.toByteArray(), ContactsBackup::class.java)

        val draft = ContactsBackupMapper.missingContacts(backup, emptyList(), account).single()

        assertEquals("Cut", draft.contact.name)
        assertEquals(listOf(ContactPhone("3000000004", null)), draft.contact.phones)
        assertTrue(ContactsBackupMapper.missingContacts(ContactsBackup(), emptyList(), account).isEmpty())
    }
}

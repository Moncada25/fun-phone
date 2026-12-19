package com.bookverse.contacts.domain.contacts

import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactAccount
import com.bookverse.contacts.data.model.ContactPhone
import com.bookverse.contacts.utils.DuplicateDetector
import contacts.core.entities.PhoneEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ContactEditAndImportPolicyTest {
    private val account = ContactAccount("device", "local")

    private fun contact(
        name: String,
        vararg numbers: String,
        id: String = name,
        email: String? = null,
        birthday: Long? = null,
    ) = Contact(
        id = id,
        name = name,
        phones = numbers.map { ContactPhone(it, PhoneEntity.Type.MOBILE) },
        email = email,
        birthday = birthday,
    )

    @Test
    fun aYearlessLeapDayBirthdayFallsBackToTheLastDayOfFebruary() {
        assertEquals(LocalDate.of(2027, 2, 28), ContactBirthdayPolicy.localDate(null, 1, 29, fallbackYear = 2027))
        assertEquals(LocalDate.of(2028, 2, 29), ContactBirthdayPolicy.localDate(null, 1, 29, fallbackYear = 2028))
        assertEquals(LocalDate.of(1990, 3, 15), ContactBirthdayPolicy.localDate(1990, 2, 15, fallbackYear = 2027))
    }

    @Test
    fun unusableEventDatesAreDroppedInsteadOfThrowing() {
        assertNull(ContactBirthdayPolicy.localDate(null, 12, 31, fallbackYear = 2027))
        assertNull(ContactBirthdayPolicy.localDate(2000, 0, 0, fallbackYear = 2027))
    }

    @Test
    fun anEditOnlyWritesTheFieldsThatChanged() {
        val stored = contact("Ada", "300 123 4567", email = "ada@example.com", birthday = 1_000)

        val rename = ContactFieldEditPolicy.resolve(stored, stored.copy(name = "Ada L."))
        assertFalse(rename.writePhones)
        assertFalse(rename.writeEmail)
        assertFalse(rename.writeBirthday)

        val changed = ContactFieldEditPolicy.resolve(
            stored,
            stored.copy(birthday = 2_000, email = "", phones = stored.phones + ContactPhone("1", null)),
        )
        assertTrue(changed.writePhones)
        assertTrue(changed.writeEmail)
        assertTrue(changed.writeBirthday)
    }

    @Test
    fun anEditWithoutASnapshotWritesEveryField() {
        val edit = ContactFieldEditPolicy.resolve(null, contact("Ada", "1"))

        assertTrue(edit.writePhones && edit.writeEmail && edit.writeBirthday)
    }

    @Test
    fun jsonImportSkipsMalformedEntriesAndContactsAlreadyStored() {
        val json = """
            [
              {"name":"Ada","phones":[{"number":"300 123 4567","type":"MOBILE"}],"isFavorite":true},
              {"name":"Grace","phones":[{"number":"555 0101"},{},null],"socialMedia":["https://a.example",null]},
              {"name":"No phone","phones":[{}]},
              {"phones":[{"number":"555 0202","type":"NOT_A_TYPE"}]},
              "not an object",
              {"name":"Grace","phones":[{"number":"555 0101"}]}
            ]
        """.trimIndent()

        val plan = ContactJsonImportPlanner.plan(json, listOf(contact("Ada", "3001234567")), account)

        assertEquals(listOf("Grace", ""), plan.toImport.map { it.name })
        assertEquals(listOf("555 0101"), plan.toImport.first().phones.map { it.number })
        assertEquals(listOf("https://a.example"), plan.toImport.first().socialMedia)
        assertNull(plan.toImport.last().phones.single().type)
        assertEquals(2, plan.duplicates)
        assertEquals(2, plan.invalid)
    }

    @Test
    fun jsonThatIsNotAContactListIsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            ContactJsonImportPlanner.plan("""{"name":"Ada"}""", emptyList(), account)
        }
    }

    @Test
    fun theSameSubscriberInLocalAndInternationalFormatIsOnePhoneCluster() {
        val clusters = DuplicateDetector.samePhoneClusters(
            listOf(
                contact("Spain", "+34 612 345 678"),
                contact("Local", "612 345 678"),
                contact("France", "+33 6 98 76 54 32"),
                contact("Trunk", "06 98 76 54 32"),
                contact("Other", "699 345 678"),
                contact("Neighbour", "310 2345678"),
            ),
        )

        assertEquals(
            setOf(setOf("Spain", "Local"), setOf("France", "Trunk")),
            clusters.map { cluster -> cluster.map { it.name }.toSet() }.toSet(),
        )
    }

    @Test
    fun searchIgnoresAccentsAndPhoneFormatting() {
        val jose = contact("José Müller", "(555) 123-4567", email = "jose@example.com")
        val contacts = listOf(jose, contact("Zoe", "777"))

        assertEquals(listOf(jose), ContactSearchPolicy.filterAndSort(contacts, "jose"))
        assertEquals(listOf(jose), ContactSearchPolicy.filterAndSort(contacts, "MULLER"))
        assertEquals(listOf(jose), ContactSearchPolicy.filterAndSort(contacts, "5551234"))
        assertEquals(listOf(jose), ContactSearchPolicy.filterAndSort(contacts, "555 123"))
        assertEquals(listOf(jose), ContactSearchPolicy.filterAndSort(contacts, "example.com"))
        assertEquals(emptyList<Contact>(), ContactSearchPolicy.filterAndSort(contacts, "xyz"))
    }
}

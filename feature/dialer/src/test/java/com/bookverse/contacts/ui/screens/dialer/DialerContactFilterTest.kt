package com.bookverse.contacts.ui.screens.dialer

import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactPhone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DialerContactFilterTest {
    @Test
    fun formattedPhonesMatchDigitsAndKeepContactOrder() {
        val first = contact("first", "+57 310-555-0101")
        val second = contact("second", "(310) 555-0199")
        val unrelated = contact("other", "604-000-0000")

        val matches = filterDialerContacts(
            searchIndex = buildDialerContactSearchIndex(listOf(first, second, unrelated)),
            rawQuery = "310 555 01",
        )

        assertEquals(listOf(first, second), matches.map { it.contact })
        assertEquals("+57 310-555-0101", matches.first().primaryPhone)
    }

    @Test
    fun blankQueryAndNonPositiveLimitReturnNoResults() {
        val index = buildDialerContactSearchIndex(listOf(contact("first", "5550101")))

        assertTrue(filterDialerContacts(index, " *# ").isEmpty())
        assertTrue(filterDialerContacts(index, "555", limit = 0).isEmpty())
    }

    @Test
    fun resultLimitIsEnforcedBeforeLaterMatches() {
        val contacts = (1..5).map { index -> contact("$index", "555-01$index") }

        val matches = filterDialerContacts(
            searchIndex = buildDialerContactSearchIndex(contacts),
            rawQuery = "555",
            limit = 2,
        )

        assertEquals(listOf("1", "2"), matches.map { it.contact.id })
    }

    @Test
    fun keypadDigitsFindContactsByName() {
        val testing = contact("testing", "300 111 2233", name = "Testing")
        val other = contact("other", "300 999 8877", name = "Daniel Costa")

        assertEquals(listOf(testing), search("8378", testing, other))
        assertEquals(listOf(testing), search("8378464", testing, other))
        assertTrue(search("83784649", testing, other).isEmpty())
    }

    @Test
    fun nameSearchStartsAtAnyWordAndContinuesIntoTheNext() {
        val emma = contact("emma", "3001112233", name = "Emma  Wilson-O'Neil")

        listOf("3662", "945766", "36629", "6345", "94576666345").forEach { query ->
            assertEquals(query, listOf(emma), search(query, emma))
        }
        assertTrue("A match inside a word is noise", search("662", emma).isEmpty())
    }

    @Test
    fun nameSearchIgnoresAccentsAndReadsDigitsInNames() {
        val sofia = contact("sofia", "3001112233", name = "Sofía Núñez")
        val strauss = contact("strauss", "3001112234", name = "STRAUß")
        val shop = contact("shop", "3001112235", name = "Tienda 24")

        assertEquals(listOf(sofia), search("76342", sofia, strauss, shop))
        assertEquals(listOf(sofia), search("68639", sofia, strauss, shop))
        assertEquals(listOf(strauss), search("7872877", sofia, strauss, shop))
        assertEquals(listOf(shop), search("84363224", sofia, strauss, shop))
    }

    @Test
    fun nameMatchesComeBeforeNumberMatchesWithoutRepeating() {
        val byNumber = contact("number", "318 378 0000", name = "Alex")
        val byName = contact("name", "300 111 2233", name = "Testing")
        val byBoth = contact("both", "300 837 8000", name = "Tess")

        assertEquals(listOf(byName, byNumber), search("8378", byNumber, byName))
        assertEquals(listOf(byBoth), search("837", byBoth))
        assertEquals(
            listOf(byName),
            filterDialerContacts(buildDialerContactSearchIndex(listOf(byNumber, byName)), "8378", limit = 1)
                .map { it.contact },
        )
    }

    @Test
    fun internationalPrefixesAndServiceCodesSearchOnlyNumbers() {
        val testing = contact("testing", "300 111 2233", name = "Testing")

        listOf("+8378", "*8378", "#8378").forEach { query ->
            assertTrue(query, search(query, testing).isEmpty())
        }
    }

    private fun search(query: String, vararg contacts: Contact): List<Contact> =
        filterDialerContacts(buildDialerContactSearchIndex(contacts.toList()), query).map { it.contact }

    private fun contact(id: String, phone: String, name: String = id) = Contact(
        id = id,
        name = name,
        phones = listOf(ContactPhone(number = phone, type = null)),
    )
}

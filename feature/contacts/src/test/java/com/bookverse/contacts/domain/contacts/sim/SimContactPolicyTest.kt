package com.bookverse.contacts.domain.contacts.sim

import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactPhone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class SimContactPolicyTest {
    private val simOne = SimCard(id = 1, slotIndex = 0)
    private val simTwo = SimCard(id = 2, slotIndex = 1)
    private val ana = SimContact(1, "Ana", "3001234567")

    @Test
    fun contactsOnTheSimAndThePhoneAppearOnce() {
        val phone = listOf(Contact("Ana", listOf(ContactPhone("+573001234567", null))).copy(id = "7"))
        val sim = listOf(
            SimContactPolicy.toContact(simOne, ana),
            SimContactPolicy.toContact(simOne, SimContact(2, "Beto", "3007654321")),
            SimContactPolicy.toContact(simTwo, SimContact(1, "Beto", "3007654321")),
        )

        assertEquals(listOf("7", "sim:1:2"), SimContactPolicy.merge(phone, sim).map(Contact::id))
    }

    @Test
    fun theSameNumberWithAnotherNameStaysVisible() {
        val phone = listOf(Contact("Casa", listOf(ContactPhone("3001234567", null))).copy(id = "7"))

        assertEquals(2, SimContactPolicy.merge(phone, listOf(SimContactPolicy.toContact(simOne, ana))).size)
    }

    @Test
    fun withoutSimContactsTheListIsTheSame() {
        val phone = listOf(Contact("Ana", listOf(ContactPhone("3001234567", null))))

        assertSame(phone, SimContactPolicy.merge(phone, emptyList()))
    }

    @Test
    fun aContactWithoutNameShowsItsNumber() {
        assertEquals("611", SimContactPolicy.toContact(simOne, SimContact(3, "", "611")).name)
    }

    @Test
    fun recognizesItsOwnContactsAndAccounts() {
        assertTrue(SimContactPolicy.isSimContact(SimContactPolicy.toContact(simOne, ana)))
        assertFalse(SimContactPolicy.isSimContactId("42"))
        assertTrue(SimContactPolicy.isSimAccount(SimContactPolicy.account(simTwo)))
    }
}

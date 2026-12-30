package com.bookverse.contacts.domain.contacts.sim

import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactAccount
import com.bookverse.contacts.data.model.ContactPhone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SimContactImportPlannerTest {
    private val account = ContactAccount(name = "ada@example.com", type = "com.google")

    @Test
    fun importSkipsContactsAlreadyOnThePhoneAndRepeatedOnTheSim() {
        val plan = SimContactImportPlanner.plan(
            selected = listOf(
                SimContact(1, "Ana", "3001234567"),
                SimContact(2, "Beto", "3007654321"),
                SimContact(3, "Beto", "300 765 4321"),
                SimContact(4, "Sin numero", " "),
            ),
            phoneContacts = listOf(phoneContact("Ana", "(300) 123-4567", account)),
            account = account,
        )

        assertEquals(listOf("Beto"), plan.toImport.map(Contact::name))
        assertEquals(listOf(account), plan.toImport.single().accounts)
        assertEquals(2, plan.skippedDuplicates)
        assertEquals(1, plan.failed)
    }

    @Test
    fun storedContactsAreMarkedByRecord() {
        val stored = SimContactImportPlanner.storedOnPhone(
            simContacts = listOf(SimContact(7, "Ana", "3001234567"), SimContact(8, "Beto", "3007654321")),
            phoneContacts = listOf(phoneContact("Ana", "3001234567", account)),
        )

        assertEquals(setOf(7L), stored)
    }

    @Test
    fun contactsThatOnlyLiveOnTheSimDoNotCountAsStoredOnThePhone() {
        val sim = ContactAccount(name = "SIM", type = "vnd.sec.contact.sim")
        val onlySim = phoneContact("Ana", "3001234567", sim)
        val both = onlySim.copy(name = "Beto", accounts = listOf(sim, account))
        val local = onlySim.copy(name = "Carla", accounts = null)

        assertEquals(
            listOf(both, local),
            SimContactImportPlanner.withoutSimOnlyContacts(listOf(onlySim, both, local), emptySet()),
        )
    }

    @Test
    fun simAccountsAreRecognizedByTypeOrBySystemList() {
        listOf("vnd.sec.contact.sim2", "com.android.contacts.sim", "com.vendor.usim", "com.vendor.SIM_card", "com.motorola.ServiceDialingNumbers").forEach {
            assertTrue(it, SimContactImportPlanner.isSimAccount(it, emptySet()))
        }
        listOf("com.google", "com.simple.contacts", "org.simplex.chat").forEach {
            assertFalse(it, SimContactImportPlanner.isSimAccount(it, emptySet()))
        }
        assertTrue(SimContactImportPlanner.isSimAccount("vendor.card", setOf("vendor.card")))
    }

    @Test
    fun simAccountsAreNotADestinationForImportedContacts() {
        val google = ContactAccount("user@example.com", "com.google")
        val serviceNumbers = ContactAccount("SIM1", "com.motorola.ServiceDialingNumbers")
        val vendor = ContactAccount("Card", "vendor.card")

        assertEquals(
            listOf(ContactAccount.LOCAL_ACCOUNT, google),
            SimContactImportPlanner.importAccounts(
                listOf(ContactAccount.LOCAL_ACCOUNT, google, serviceNumbers, vendor),
                setOf("vendor.card"),
            ),
        )
    }

    private fun phoneContact(name: String, number: String, account: ContactAccount) =
        Contact(name, listOf(ContactPhone(number, null))).copy(accounts = listOf(account))
}

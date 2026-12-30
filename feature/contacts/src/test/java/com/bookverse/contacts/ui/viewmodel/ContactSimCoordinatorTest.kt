package com.bookverse.contacts.ui.viewmodel

import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactPhone
import com.bookverse.contacts.data.sim.FakeSimPhonebook
import com.bookverse.contacts.data.sim.SimContactDirectory
import com.bookverse.contacts.data.sim.SimSaveResult
import com.bookverse.contacts.domain.contacts.sim.SimCard
import com.bookverse.contacts.domain.contacts.sim.SimContact
import com.bookverse.contacts.domain.contacts.sim.SimContactPolicy
import com.bookverse.contacts.domain.contacts.sim.SimWriteResult
import com.bookverse.contacts.feature.contacts.R
import com.bookverse.contacts.ui.feedback.UiMessage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ContactSimCoordinatorTest {
    private val sim = SimCard(id = 1, slotIndex = 0)
    private val beto = SimContact(1, "Beto", "3007654321")
    private val phonebook = FakeSimPhonebook(listOf(sim), 1 to listOf(beto))
    private val phoneContacts = MutableStateFlow(
        listOf(Contact("Ana", listOf(ContactPhone("3001234567", null))).copy(id = "7")),
    )
    private val saved = mutableListOf<Int>()
    private val deleted = mutableListOf<UiMessage>()

    @Test
    fun theListAddsTheSimContactsWhenTheyAreRead() = runTest(UnconfinedTestDispatcher()) {
        val coordinator = coordinator()
        assertEquals(listOf("Ana"), coordinator.contacts.value.map(Contact::name))

        coordinator.refresh()

        assertEquals(listOf("Ana", "Beto"), coordinator.contacts.value.map(Contact::name))
        assertEquals(coordinator.contacts.value, coordinator.currentContacts())
    }

    @Test
    fun savingToThePhoneReplacesTheSimCopy() = runTest(UnconfinedTestDispatcher()) {
        val coordinator = coordinator()
        coordinator.refresh()

        phoneContacts.value += Contact("Beto", listOf(ContactPhone("3007654321", null))).copy(id = "8")

        assertEquals(listOf("7", "8"), coordinator.contacts.value.map(Contact::id))
    }

    @Test
    fun reportsWhatWasSavedOrChanged() = runTest(UnconfinedTestDispatcher()) {
        val coordinator = coordinator()
        coordinator.refresh()
        val account = SimContactPolicy.account(sim)
        val results = mutableListOf<SimSaveResult>()

        coordinator.save(null, account, "Carla", "3005550199", results::add)
        phonebook.nextResult = SimWriteResult.SIM_FULL
        coordinator.save(null, account, "Diana", "3005550198", results::add)
        coordinator.save("sim:1:99", account, "Eva", "3005550197", results::add)

        assertTrue(results.first() is SimSaveResult.Saved)
        assertEquals(SimSaveResult.Rejected(SimWriteResult.SIM_FULL), results[1])
        assertEquals(listOf(R.string.sim_contact_added, R.string.sim_contact_changed), saved)
    }

    @Test
    fun reportsTheContactsThatCouldNotBeDeleted() = runTest(UnconfinedTestDispatcher()) {
        val coordinator = coordinator()
        coordinator.refresh()
        val ids = setOf(SimContactPolicy.contactId(sim, beto))
        phonebook.nextResult = SimWriteResult.FAILED
        val results = mutableListOf<Boolean>()

        coordinator.delete(ids, results::add)
        phonebook.nextResult = SimWriteResult.SAVED
        coordinator.delete(ids, results::add)

        assertEquals(listOf(false, true), results)
        assertEquals(
            listOf(R.plurals.sim_contacts_delete_failed, R.plurals.sim_contacts_deleted),
            deleted.map(UiMessage::pluralRes),
        )
        assertFalse(coordinator.deleting.value)
        assertEquals(listOf("Ana"), coordinator.contacts.value.map(Contact::name))
    }

    private fun TestScope.coordinator() = ContactSimCoordinator(
        directory = SimContactDirectory(phonebook),
        scope = backgroundScope,
        phoneContacts = phoneContacts,
        onSaved = { messageRes, _ -> saved += messageRes },
        onDeleted = deleted::add,
        mergeDispatcher = UnconfinedTestDispatcher(testScheduler),
    )
}

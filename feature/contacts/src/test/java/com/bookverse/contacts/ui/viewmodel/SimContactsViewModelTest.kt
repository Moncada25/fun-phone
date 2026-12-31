package com.bookverse.contacts.ui.viewmodel

import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactAccount
import com.bookverse.contacts.data.model.ContactPhone
import com.bookverse.contacts.data.sim.FakeSimPhonebook
import com.bookverse.contacts.domain.contacts.sim.SimCard
import com.bookverse.contacts.domain.contacts.sim.SimContact
import com.bookverse.contacts.domain.contacts.vcard.VCardImportSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SimContactsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val account = ContactAccount.LOCAL_ACCOUNT
    private val simOne = SimCard(id = 1, slotIndex = 0, capacity = 250)
    private val simTwo = SimCard(id = 2, slotIndex = 1, capacity = 250)
    private val ana = SimContact(1, "Ana", "3001234567")
    private val beto = SimContact(2, "Beto", "3007654321")
    private val phonebook = FakeSimPhonebook(listOf(simOne, simTwo), 1 to emptyList(), 2 to emptyList())
    private val inserted = mutableListOf<Contact>()
    private var insertSucceeds = true
    private var phoneContacts = emptyList<Contact>()
    private var phoneContactsReadable = true
    private lateinit var viewModel: SimContactsViewModel

    private val state get() = viewModel.uiState.value

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        viewModel = SimContactsViewModel(
            phonebook = phonebook,
            readPhoneContacts = { if (phoneContactsReadable) phoneContacts else error("unreadable") },
            insertContact = { contact, _ ->
                if (insertSucceeds) inserted += contact
                insertSucceeds
            },
            workerDispatcher = dispatcher,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadShowsTheFirstSimInOrderAndMarksWhatIsOnThePhone() = runTest(dispatcher) {
        phonebook.records[1] = mutableListOf(beto, ana)
        viewModel.onPhoneContactsChanged(listOf(Contact("Ana", listOf(ContactPhone("3001234567", null)))))
        load()

        assertEquals(SimContactsStatus.READY, state.status)
        assertEquals(listOf(ana, beto), state.contacts)
        assertEquals(setOf(1L), state.storedOnPhone)
        assertEquals(listOf(beto), state.pendingImport)
    }

    @Test
    fun missingAndUnreadableSimsAreDifferentStates() = runTest(dispatcher) {
        phonebook.cards = emptyList()
        load()
        assertEquals(SimContactsStatus.NO_SIM, state.status)

        phonebook.cards = null
        load()
        assertEquals(SimContactsStatus.ERROR, state.status)

        phonebook.cards = listOf(simOne)
        phonebook.records.remove(1)
        load()
        assertEquals(SimContactsStatus.ERROR, state.status)
    }

    @Test
    fun switchingSimsReadsTheOtherCardAndDropsTheSelection() = runTest(dispatcher) {
        phonebook.records[1] = mutableListOf(ana)
        phonebook.records[2] = mutableListOf(beto)
        load()
        viewModel.toggleSelection(ana)

        viewModel.selectCard(simTwo)
        advanceUntilIdle()

        assertEquals(simTwo, state.selectedCard)
        assertEquals(listOf(beto), state.contacts)
        assertTrue(state.selectedIds.isEmpty())
    }

    @Test
    fun importReportsSkippedAndFailedContacts() = runTest(dispatcher) {
        phonebook.records[1] = mutableListOf(ana, beto)
        phoneContacts = listOf(Contact("Ana", listOf(ContactPhone("3001234567", null))))
        load()
        var refreshed = 0

        viewModel.import(state.contacts, account) { refreshed++ }
        advanceUntilIdle()
        assertEquals(VCardImportSummary(1, 1, 0), state.importSummary)
        assertEquals(listOf("Beto"), inserted.map(Contact::name))

        insertSucceeds = false
        viewModel.import(listOf(beto), account) { refreshed++ }
        advanceUntilIdle()
        assertEquals(VCardImportSummary(0, 0, 1), state.importSummary)
        assertEquals(1, refreshed)
        assertFalse(state.importing)
    }

    @Test
    fun importingAgainBeforeTheListRefreshesAddsNoDuplicates() = runTest(dispatcher) {
        phonebook.records[1] = mutableListOf(ana)
        load()

        viewModel.import(listOf(ana), account) {}
        advanceUntilIdle()
        phoneContacts = inserted.toList()
        viewModel.import(listOf(ana), account) {}
        advanceUntilIdle()

        assertEquals(VCardImportSummary(0, 1, 0), state.importSummary)
        assertEquals(1, inserted.size)
    }

    @Test
    fun importUsesTheKnownContactsWhenThePhoneCannotBeRead() = runTest(dispatcher) {
        phonebook.records[1] = mutableListOf(ana)
        viewModel.onPhoneContactsChanged(listOf(Contact("Ana", listOf(ContactPhone("3001234567", null)))))
        phoneContactsReadable = false
        load()

        viewModel.import(listOf(ana), account) {}
        advanceUntilIdle()

        assertEquals(VCardImportSummary(0, 1, 0), state.importSummary)
    }

    private fun TestScope.load() {
        viewModel.load()
        advanceUntilIdle()
    }
}

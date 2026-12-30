package com.bookverse.contacts.ui.viewmodel

import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactAccount
import com.bookverse.contacts.data.model.ContactPhone
import com.bookverse.contacts.domain.contacts.sim.SimCard
import com.bookverse.contacts.domain.contacts.sim.SimContact
import com.bookverse.contacts.domain.contacts.sim.SimPhonebook
import com.bookverse.contacts.domain.contacts.sim.SimWriteResult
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
    private val phonebook = FakePhonebook()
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
        assertNull(state.work)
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

    @Test
    fun switchingSimsClearsTheErrorOfTheOtherCard() = runTest(dispatcher) {
        load()
        viewModel.openNewContact("Ana", "300")
        phonebook.nextResult = SimWriteResult.SIM_FULL
        viewModel.save("Ana", "300")
        advanceUntilIdle()

        viewModel.selectCard(simTwo)
        advanceUntilIdle()

        assertNotNull(state.form)
        assertNull(state.form?.error)
    }

    @Test
    fun savingCleansTheInputAndKeepsTheFormOpenWhenItFails() = runTest(dispatcher) {
        load()
        viewModel.openNewContact("Ana", "300")
        phonebook.nextResult = SimWriteResult.SIM_FULL
        viewModel.save(" Ana ", "300 123-4567")
        advanceUntilIdle()
        assertEquals(SimWriteResult.SIM_FULL, state.form?.error)

        phonebook.nextResult = SimWriteResult.SAVED
        viewModel.save(" Ana ", "300 123-4567")
        advanceUntilIdle()
        assertNull(state.form)
        assertEquals(listOf("Ana" to "3001234567"), state.contacts.map { it.name to it.number })
    }

    @Test
    fun aContactChangedOnTheSimClosesTheFormAndReloads() = runTest(dispatcher) {
        phonebook.records[1] = mutableListOf(ana)
        load()
        viewModel.openContact(ana)
        phonebook.records[1] = mutableListOf(ana.copy(name = "Andrea"))
        phonebook.nextResult = SimWriteResult.CONTACT_CHANGED

        viewModel.save("Ana Ruiz", ana.number)
        advanceUntilIdle()

        assertNull(state.form)
        assertEquals("Andrea", state.contacts.single().name)
    }

    @Test
    fun deletingRemovesTheRecordsAndClearsTheSelection() = runTest(dispatcher) {
        phonebook.records[1] = mutableListOf(ana, beto)
        load()
        viewModel.selectAll()
        assertEquals(2, state.selectedIds.size)

        viewModel.delete(listOf(ana))
        advanceUntilIdle()

        assertEquals(listOf(beto), state.contacts)
        assertTrue(state.selectedIds.isEmpty())
    }

    @Test
    fun aFormPreparedBeforeLoadingSurvivesTheLoad() = runTest(dispatcher) {
        viewModel.openNewContact("Ana", "3001234567")
        load()

        assertNotNull(state.form)
        assertEquals("Ana", state.form?.initialName)
    }

    private fun TestScope.load() {
        viewModel.load()
        advanceUntilIdle()
    }

    private inner class FakePhonebook : SimPhonebook {
        var cards: List<SimCard>? = listOf(simOne, simTwo)
        val records = mutableMapOf(1 to mutableListOf<SimContact>(), 2 to mutableListOf())
        var nextResult = SimWriteResult.SAVED

        override suspend fun cards() = cards

        override suspend fun contacts(card: SimCard) = records[card.id]?.toList()

        override suspend fun insert(card: SimCard, name: String, number: String): SimWriteResult {
            if (nextResult == SimWriteResult.SAVED) records.getValue(card.id) += SimContact(9, name, number)
            return nextResult
        }

        override suspend fun update(card: SimCard, original: SimContact, name: String, number: String) = nextResult

        override suspend fun delete(card: SimCard, contact: SimContact): SimWriteResult {
            records.getValue(card.id) -= contact
            return nextResult
        }

        override suspend fun accountTypes() = emptySet<String>()
    }
}

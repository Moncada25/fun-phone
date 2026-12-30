package com.bookverse.contacts.data.sim

import com.bookverse.contacts.domain.contacts.sim.SimCard
import com.bookverse.contacts.domain.contacts.sim.SimContact
import com.bookverse.contacts.domain.contacts.sim.SimContactPolicy
import com.bookverse.contacts.domain.contacts.sim.SimWriteResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SimContactDirectoryTest {
    private val simOne = SimCard(id = 1, slotIndex = 0, carrierName = "Tigo")
    private val simTwo = SimCard(id = 2, slotIndex = 1)
    private val ana = SimContact(1, "Ana", "3001234567")
    private val beto = SimContact(2, "Beto", "3007654321")
    private val phonebook = FakeSimPhonebook(listOf(simOne, simTwo), 1 to listOf(ana), 2 to listOf(beto))
    private val directory = SimContactDirectory(phonebook)
    private val accountOne = SimContactPolicy.account(simOne)

    @Test
    fun readsEveryCardOnceUntilItIsRefreshed() = runTest {
        assertEquals(listOf("Ana", "Beto"), directory.contacts().map { it.name })
        directory.contacts()
        assertEquals(1, phonebook.reads)

        directory.refresh()
        assertEquals(2, phonebook.reads)
        assertEquals(listOf("SIM 1 · Tigo", "SIM 2"), directory.state.value.accounts.map { it.displayName })
    }

    @Test
    fun aFailedReadKeepsWhatWasKnownAndAMissingSimClearsIt() = runTest {
        directory.refresh()
        phonebook.cards = null
        directory.refresh()
        assertEquals(2, directory.contacts().size)

        phonebook.cards = emptyList()
        directory.refresh()
        assertTrue(directory.contacts().isEmpty())
    }

    @Test
    fun savingReturnsTheContactAsItWasStored() = runTest {
        directory.refresh()

        val added = directory.save(null, accountOne, " Carla ", "300 555-0199") as SimSaveResult.Saved
        assertEquals("Carla", added.contact.name)
        assertEquals("3005550199", added.contact.phones.single().number)
        assertTrue(SimContactPolicy.isSimContact(added.contact))

        val edited = directory.save(added.contact.id, accountOne, "Carla R", "3005550199") as SimSaveResult.Saved
        assertEquals(added.contact.id, edited.contact.id)
        assertEquals("Carla R", edited.contact.name)
    }

    @Test
    fun rejectedWritesKeepTheReasonAndTheContacts() = runTest {
        directory.refresh()
        phonebook.nextResult = SimWriteResult.SIM_FULL

        assertEquals(
            SimSaveResult.Rejected(SimWriteResult.SIM_FULL),
            directory.save(null, accountOne, "Carla", "3005550199"),
        )
        assertEquals(2, directory.contacts().size)
    }

    @Test
    fun aContactThatIsNoLongerOnTheSimIsNotOverwritten() = runTest {
        directory.refresh()

        assertEquals(
            SimSaveResult.Rejected(SimWriteResult.CONTACT_CHANGED),
            directory.save("sim:1:99", accountOne, "Carla", "3005550199"),
        )
    }

    @Test
    fun deletesOnlyTheChosenContactsOfEachCard() = runTest {
        directory.refresh()
        val ids = setOf(SimContactPolicy.contactId(simTwo, beto))

        assertEquals(1, directory.delete(ids))
        assertEquals(listOf("Ana"), directory.contacts().map { it.name })
    }
}

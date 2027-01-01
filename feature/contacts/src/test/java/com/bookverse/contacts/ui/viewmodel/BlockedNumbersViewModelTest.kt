package com.bookverse.contacts.ui.viewmodel

import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactPhone
import com.bookverse.contacts.data.repository.BlockedNumberInfo
import com.bookverse.contacts.data.repository.BlockedNumbersGateway
import com.bookverse.contacts.data.repository.BlockedNumbersStore
import com.bookverse.contacts.data.repository.ContactBlockState
import com.bookverse.contacts.feature.contacts.R
import com.bookverse.contacts.ui.components.SnackbarType
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BlockedNumbersViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun blockingAContactShowsItBlockedWhileTheCallRunsAndAfterRefresh() = runTest(dispatcher) {
        val gateway = FakeGateway()
        val release = CompletableDeferred<Unit>()
        gateway.beforeChange = { release.await() }
        val store = BlockedNumbersStore(gateway)
        val viewModel = BlockedNumbersViewModel(store, ::text)
        val events = mutableListOf<ContactSnackEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events += it } }

        viewModel.blockContact(ANA)
        advanceUntilIdle()
        assertEquals(true, store.state.value.isBlocked(ANA.id))
        assertTrue(store.state.value.applyTo(ANA).isBlocked)

        release.complete(Unit)
        advanceUntilIdle()

        assertTrue(store.state.value.pending.isEmpty())
        assertEquals(listOf("5550101"), viewModel.blockedNumbers.value.map { it.displayNumber })
        assertEquals(true, store.state.value.isBlocked(ANA.id))
        assertEquals(ContactSnackEvent("block_success:Ana", SnackbarType.Success), events.single())
    }

    @Test
    fun aFailedBlockRevertsAndReportsTheError() = runTest(dispatcher) {
        val gateway = FakeGateway().apply { succeed = false }
        val store = BlockedNumbersStore(gateway)
        val viewModel = BlockedNumbersViewModel(store, ::text)
        val events = mutableListOf<ContactSnackEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events += it } }

        viewModel.blockContact(ANA)
        advanceUntilIdle()

        assertNull(store.state.value.isBlocked(ANA.id))
        assertFalse(store.state.value.applyTo(ANA).isBlocked)
        assertEquals(ContactSnackEvent("block_error", SnackbarType.Error), events.single())
    }

    @Test
    fun unblockingANumberRefreshesTheList() = runTest(dispatcher) {
        val gateway = FakeGateway().apply { blocked += info("5550199", null) }
        val store = BlockedNumbersStore(gateway)
        val viewModel = BlockedNumbersViewModel(store, ::text)
        val events = mutableListOf<ContactSnackEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events += it } }
        store.refresh()
        advanceUntilIdle()
        assertEquals(1, viewModel.blockedNumbers.value.size)

        viewModel.unblockNumber("5550199")
        advanceUntilIdle()

        assertTrue(viewModel.blockedNumbers.value.isEmpty())
        assertEquals(ContactSnackEvent("unblocked", SnackbarType.Success), events.single())
    }

    @Test
    fun onlyASuccessfulBlockReportsTheNumbersItBlocked() = runTest(dispatcher) {
        val gateway = FakeGateway()
        val reported = mutableListOf<List<String>>()
        val store = BlockedNumbersStore(gateway, onBlocked = { reported += it })

        store.blockNumber("5550199")
        store.setContactBlocked(ANA, blocked = true)
        store.setContactBlocked(ANA, blocked = false)
        gateway.succeed = false
        store.blockNumber("5550198")

        assertEquals(listOf(listOf("5550199"), ANA.phones.map { it.number }), reported)
    }

    @Test
    fun beforeTheFirstLoadContactsKeepTheirOwnFlag() {
        val blockedAna = ANA.copy(isBlocked = true)

        assertEquals(blockedAna, ContactBlockState().applyTo(blockedAna))
        assertFalse(ContactBlockState(loaded = true).applyTo(blockedAna).isBlocked)
    }

    private fun text(resourceId: Int, args: Array<out Any>): String {
        val key = when (resourceId) {
            R.string.contact_block_success -> "block_success"
            R.string.contact_block_error -> "block_error"
            R.string.contact_unblock_success -> "unblock_success"
            R.string.contact_unblock_error -> "unblock_error"
            R.string.blocked_number_added -> "added"
            R.string.blocked_number_add_error -> "add_error"
            R.string.blocked_number_unblocked -> "unblocked"
            R.string.blocked_number_unblock_error -> "unblock_number_error"
            else -> "unknown"
        }
        return (listOf(key) + args.map { it.toString() }).joinToString(":")
    }

    private class FakeGateway : BlockedNumbersGateway {
        val blocked = mutableListOf<BlockedNumberInfo>()
        var succeed = true
        var beforeChange: suspend () -> Unit = {}

        override suspend fun blockedNumbers(): List<BlockedNumberInfo> = blocked.toList()

        override suspend fun blockContact(contact: Contact): Boolean {
            beforeChange()
            if (succeed) blocked += info(contact.phones.first().number, contact)
            return succeed
        }

        override suspend fun unblockContact(contact: Contact): Boolean {
            beforeChange()
            if (succeed) blocked.removeAll { it.contact?.id == contact.id }
            return succeed
        }

        override suspend fun blockNumber(number: String): Boolean {
            if (succeed) blocked += info(number, null)
            return succeed
        }

        override suspend fun unblockNumber(number: String): Boolean {
            if (succeed) blocked.removeAll { it.displayNumber == number }
            return succeed
        }
    }

    private companion object {
        val ANA = Contact(id = "1", name = "Ana Diaz", phones = listOf(ContactPhone("5550101", null)))

        fun info(number: String, contact: Contact?) =
            BlockedNumberInfo(id = number.hashCode().toLong(), displayNumber = number, normalizedNumber = number, contact = contact)
    }
}

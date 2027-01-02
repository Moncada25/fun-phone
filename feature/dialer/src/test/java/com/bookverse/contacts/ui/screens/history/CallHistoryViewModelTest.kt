package com.bookverse.contacts.ui.screens.history

import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactPhone
import com.bookverse.contacts.data.model.RecentOperation
import com.bookverse.contacts.data.model.RecentOperationSource
import com.bookverse.contacts.data.model.RecentType
import com.bookverse.contacts.data.model.ScreeningNote
import com.bookverse.contacts.domain.call.CallScreeningVerdict
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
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
class CallHistoryViewModelTest {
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
    fun firstPageResolvesNamesAndFallsBackToUnknown() = runTest(dispatcher) {
        val callLog = FakeCallLog(entry(1, "555 0101", 300), entry(2, null, 200), entry(3, "555 0199", 100))
        val names = FakeNames(mapOf("555 0101" to contact("1", "Ana")))
        val viewModel = viewModel(callLog, names = names, pageSize = 5)
        advanceUntilIdle()

        val logs = viewModel.uiState.value.callLogs
        assertEquals(listOf("Ana", UNKNOWN, UNKNOWN), logs.map { it.contact.name })
        assertEquals(listOf("555 0101", UNKNOWN, "555 0199"), logs.map { it.target })
        assertTrue(logs.all { it.source == RecentOperationSource.CALL_LOG })
        assertEquals(setOf("555 0101", "555 0199"), names.requested.single())
        assertFalse(viewModel.uiState.value.hasMore)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun eachCallKeepsTheSimItUsed() = runTest(dispatcher) {
        val callLog = FakeCallLog(
            entry(1, "555 0101", 300).copy(simLabel = "SIM 1 · Claro"),
            entry(2, "555 0101", 200).copy(simLabel = "SIM 2 · Movistar"),
            entry(3, "555 0101", 100),
        )
        val viewModel = viewModel(callLog, pageSize = 5)
        advanceUntilIdle()

        assertEquals(
            listOf("SIM 1 · Claro", "SIM 2 · Movistar", null),
            viewModel.uiState.value.callLogs.map { it.simLabel },
        )
    }

    @Test
    fun loadMoreAppendsOlderPageUntilTheLogEnds() = runTest(dispatcher) {
        val callLog = FakeCallLog(*(1L..5L).map { entry(it, "55500$it", 1_000 - it) }.toTypedArray())
        val viewModel = viewModel(callLog)
        advanceUntilIdle()
        assertEquals(listOf(1L, 2L), viewModel.uiState.value.callLogs.map { it.id })
        assertTrue(viewModel.uiState.value.hasMore)

        viewModel.loadMore()
        advanceUntilIdle()
        assertEquals(listOf(1L, 2L, 3L, 4L), viewModel.uiState.value.callLogs.map { it.id })
        assertEquals(998L, callLog.anchors.last())

        viewModel.loadMore()
        advanceUntilIdle()
        assertEquals(listOf(1L, 2L, 3L, 4L, 5L), viewModel.uiState.value.callLogs.map { it.id })
        assertFalse(viewModel.uiState.value.hasMore)

        val pagesBefore = callLog.anchors.size
        viewModel.loadMore()
        advanceUntilIdle()
        assertEquals(pagesBefore, callLog.anchors.size)
    }

    @Test
    fun localHistoryGrowsByPagesWithLoadMore() = runTest(dispatcher) {
        val local = FakeLocalHistory((1L..3L).map { local(it, 100 - it) })
        val viewModel = viewModel(FakeCallLog(), local = local)
        advanceUntilIdle()
        assertEquals(listOf(1L, 2L), viewModel.uiState.value.localOperations.map { it.id })
        assertTrue(viewModel.uiState.value.hasMore)

        viewModel.loadMore()
        advanceUntilIdle()
        assertEquals(listOf(1L, 2L, 3L), viewModel.uiState.value.localOperations.map { it.id })
        assertFalse(viewModel.uiState.value.hasMore)
    }

    @Test
    fun deleteRemovesFromBothSourcesAndClearsSelection() = runTest(dispatcher) {
        val callLog = FakeCallLog(entry(10, "5550110", 500))
        val local = FakeLocalHistory(listOf(local(1, 400), local(2, 300)))
        val viewModel = viewModel(callLog, local = local)
        advanceUntilIdle()
        val state = viewModel.uiState.value
        viewModel.toggleSelection(state.callLogs.single())
        viewModel.toggleSelection(state.localOperations.first { it.id == 1L })
        assertEquals(2, viewModel.uiState.value.selectedKeys.size)

        viewModel.deleteSelected()
        advanceUntilIdle()

        assertEquals(listOf(10L), callLog.deleted)
        assertEquals(listOf(1L), local.deleted)
        assertTrue(viewModel.uiState.value.callLogs.isEmpty())
        assertEquals(listOf(2L), viewModel.uiState.value.localOperations.map { it.id })
        assertTrue(viewModel.uiState.value.selectedKeys.isEmpty())
    }

    @Test
    fun refreshOnResumeReplacesTheFirstPage() = runTest(dispatcher) {
        val callLog = FakeCallLog(entry(1, "5550101", 100))
        val viewModel = viewModel(callLog)
        advanceUntilIdle()

        callLog.entries.add(0, entry(2, "5550102", 200))
        viewModel.refresh()
        advanceUntilIdle()

        assertEquals(listOf(2L, 1L), viewModel.uiState.value.callLogs.map { it.id })
    }

    @Test
    fun loadedCallsGetTheNamesThatAppearLater() = runTest(dispatcher) {
        val names = FakeNames(emptyMap())
        val viewModel = viewModel(FakeCallLog(entry(1, "5550101", 100)), names = names)
        advanceUntilIdle()
        assertEquals(UNKNOWN, viewModel.uiState.value.callLogs.single().contact.name)

        names.known = mapOf("5550101" to contact("sim:1:1", "Ana SIM"))
        names.changes.emit(Unit)
        advanceUntilIdle()

        assertEquals("Ana SIM", viewModel.uiState.value.callLogs.single().contact.name)
    }

    @Test
    fun withoutCallLogPermissionOnlyLocalHistoryShows() = runTest(dispatcher) {
        val callLog = FakeCallLog(entry(1, "5550101", 100)).apply { readable = false }
        val viewModel = viewModel(callLog, local = FakeLocalHistory(listOf(local(1, 50))))
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.callLogs.isEmpty())
        assertEquals(1, viewModel.uiState.value.localOperations.size)
        assertTrue(callLog.anchors.isEmpty())
    }

    @Test
    fun addOperationStoresItLocallyWithTheCurrentTime() = runTest(dispatcher) {
        val local = FakeLocalHistory(emptyList())
        val viewModel = viewModel(FakeCallLog(), local = local)
        advanceUntilIdle()

        viewModel.addOperation(contact("7", "Beto"), RecentType.WHATSAPP_OPEN, "5550107")
        advanceUntilIdle()

        val stored = viewModel.uiState.value.localOperations.single()
        assertEquals("Beto", stored.contact.name)
        assertEquals(NOW, stored.date)
        assertEquals(RecentType.WHATSAPP_OPEN, stored.type)
    }

    @Test
    fun selectAllAndClearSelection() = runTest(dispatcher) {
        val viewModel = viewModel(FakeCallLog(), local = FakeLocalHistory(listOf(local(1, 2), local(2, 1))))
        advanceUntilIdle()

        viewModel.selectAll(viewModel.uiState.value.localOperations)
        assertEquals(setOf("local:1", "local:2"), viewModel.uiState.value.selectedKeys)
        viewModel.clearSelection()
        assertTrue(viewModel.uiState.value.selectedKeys.isEmpty())
    }

    @Test
    fun filteredCallsSayWhichRuleActed() = runTest(dispatcher) {
        val callLog = FakeCallLog(
            entry(1, "555010001", 500_000),
            entry(2, "555010002", 300_000).copy(systemReason = CallScreeningVerdict.BLOCK_LISTED),
            entry(3, "555010003", 100_000),
        )
        val reasons = FakeReasons(record(7, "555010001", 500_400, CallScreeningVerdict.BLOCK_PREFIX))
        val viewModel = viewModel(callLog, pageSize = 5, reasons = reasons)
        advanceUntilIdle()

        assertEquals(
            listOf(ScreeningNote("prefix", true), ScreeningNote("blocked_list", false), null),
            viewModel.uiState.value.callLogs.map { it.screening },
        )
    }

    @Test
    fun theHistoryStillLoadsWhenTheReasonsCannotBeRead() = runTest(dispatcher) {
        val reasons = FakeReasons().apply { readable = false }
        val viewModel = viewModel(FakeCallLog(entry(1, "555010001", 100)), reasons = reasons)
        advanceUntilIdle()

        assertEquals(listOf(1L), viewModel.uiState.value.callLogs.map { it.id })
    }

    @Test
    fun deletingACallForgetsOnlyItsReason() = runTest(dispatcher) {
        val callLog = FakeCallLog(entry(1, "555010001", 500_000), entry(2, "555010001", 300_000))
        val reasons = FakeReasons(
            record(7, "555010001", 500_000, CallScreeningVerdict.BLOCK_PREFIX),
            record(8, "555010001", 300_000, CallScreeningVerdict.BLOCK_PREFIX),
        )
        val viewModel = viewModel(callLog, pageSize = 5, reasons = reasons)
        advanceUntilIdle()

        viewModel.deleteOperations(viewModel.uiState.value.callLogs.filter { it.id == 1L })
        advanceUntilIdle()

        assertEquals(listOf(8L), reasons.saved.map { it.id })
    }

    @Test
    fun aLocalBlockIsExplainedAndItsReasonIsDeletedWithIt() = runTest(dispatcher) {
        val blocked = local(1, 500_900).copy(type = RecentType.CALL_BLOCKED, target = "555010001")
        val reasons = FakeReasons(record(7, "555010001", 500_000, CallScreeningVerdict.BLOCK_LISTED))
        val viewModel = viewModel(FakeCallLog(), local = FakeLocalHistory(listOf(blocked)), reasons = reasons)
        advanceUntilIdle()
        val shown = viewModel.uiState.value.localOperations
        assertEquals(listOf(ScreeningNote("blocked_list", true)), shown.map { it.screening })

        viewModel.deleteOperations(shown)
        advanceUntilIdle()

        assertTrue(reasons.saved.isEmpty())
    }

    @Test
    fun allowedNumbersReachTheScreen() = runTest(dispatcher) {
        val viewModel = viewModel(FakeCallLog())
        val results = mutableListOf<Boolean>()

        viewModel.allowNumber("555010001", results::add)
        advanceUntilIdle()
        assertEquals(listOf(true), results)
        assertEquals(listOf("555010001"), viewModel.uiState.value.allowedNumbers)

        viewModel.stopAllowingNumber("555010001")
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.allowedNumbers.isEmpty())
    }

    private fun viewModel(
        callLog: FakeCallLog,
        local: FakeLocalHistory = FakeLocalHistory(emptyList()),
        names: FakeNames = FakeNames(emptyMap()),
        pageSize: Int = 2,
        reasons: FakeReasons = FakeReasons(),
        allowed: FakeAllowedNumbers = FakeAllowedNumbers(),
    ) = CallHistoryViewModel(callLog, local, names, reasons, allowed, pageSize = pageSize, now = { NOW })

    private class FakeReasons(vararg initial: ScreenedCallRecord) : ScreeningReasonSource {
        val saved = initial.toMutableList()
        var readable = true

        override suspend fun records(): List<ScreenedCallRecord> {
            check(readable) { "database closed" }
            return saved.toList()
        }

        override suspend fun delete(ids: Collection<Long>) {
            saved.removeAll { it.id in ids }
        }
    }

    private class FakeAllowedNumbers : AllowedNumbersSource {
        override val numbers = MutableStateFlow(emptyList<String>())

        override suspend fun add(number: String): Boolean {
            numbers.value = numbers.value + number
            return true
        }

        override suspend fun remove(number: String) {
            numbers.value = numbers.value - number
        }
    }

    private class FakeCallLog(vararg initial: CallLogEntry) : CallLogSource {
        val entries = initial.toMutableList()
        val anchors = mutableListOf<Long?>()
        val deleted = mutableListOf<Long>()
        var readable = true

        override fun canRead(): Boolean = readable

        override suspend fun page(limit: Int, olderThan: Long?): List<CallLogEntry> {
            anchors += olderThan
            return entries.sortedByDescending { it.date }
                .filter { olderThan == null || it.date < olderThan }
                .take(limit)
        }

        override suspend fun delete(ids: List<Long>) {
            deleted += ids
            entries.removeAll { it.id in ids }
        }
    }

    private class FakeLocalHistory(initial: List<RecentOperation>) : LocalHistorySource {
        private val operations = MutableStateFlow(initial)
        val deleted = mutableListOf<Long>()

        override fun observe(limit: Int): Flow<List<RecentOperation>> =
            operations.map { list -> list.sortedByDescending { it.date }.take(limit) }

        override suspend fun add(operation: RecentOperation) {
            operations.value = operations.value + operation.copy(id = operations.value.size + 100L)
        }

        override suspend fun delete(ids: List<Long>) {
            deleted += ids
            operations.value = operations.value.filterNot { it.id in ids }
        }
    }

    private class FakeNames(var known: Map<String, Contact>) : HistoryContactNames {
        override val changes = MutableSharedFlow<Unit>()
        val requested = mutableListOf<Set<String>>()

        override suspend fun resolve(numbers: Collection<String>): Map<String, Contact> {
            requested += numbers.toSet()
            return known.filterKeys { it in numbers }
        }

        override fun unknownName(): String = UNKNOWN
    }

    private companion object {
        const val UNKNOWN = "Unknown"
        const val NOW = 1_800_000_000_000L

        fun entry(id: Long, number: String?, date: Long) =
            CallLogEntry(id = id, number = number, date = date, duration = 30, type = RecentType.CALL_RECEIVED)

        fun record(id: Long, number: String, startedAt: Long, verdict: CallScreeningVerdict) =
            ScreenedCallRecord(id, number, startedAt, verdict)

        fun contact(id: String, name: String) = Contact(id = id, name = name, phones = listOf(ContactPhone("555", null)))

        fun local(id: Long, date: Long) = RecentOperation(
            id = id,
            contact = contact("c$id", "Local $id"),
            date = date,
            type = RecentType.WHATSAPP_OPEN,
            target = "555",
        )
    }
}

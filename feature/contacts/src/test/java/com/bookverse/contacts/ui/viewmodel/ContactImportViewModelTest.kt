package com.bookverse.contacts.ui.viewmodel

import com.bookverse.contacts.feature.contacts.R
import com.bookverse.contacts.ui.components.SnackbarType
import com.bookverse.contacts.ui.feedback.UiMessage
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
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ContactImportViewModelTest {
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
    fun successfulImportExposesTheCountUntilCleared() = runTest(dispatcher) {
        val viewModel = ContactImportViewModel { _, _ -> error("unused") }

        viewModel.runImport { 3 }
        advanceUntilIdle()

        assertEquals(3, viewModel.importResult.value)
        assertFalse(viewModel.isImporting.value)
        viewModel.clearImportResult()
        assertNull(viewModel.importResult.value)
    }

    @Test
    fun unreadableFileSendsAnErrorMessage() = runTest(dispatcher) {
        val viewModel = ContactImportViewModel { _, _ -> error("unused") }
        val messages = mutableListOf<UiMessage>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.messages.collect { messages += it } }

        viewModel.runImport { null }
        advanceUntilIdle()

        assertNull(viewModel.importResult.value)
        assertEquals(UiMessage(messageRes = R.string.json_import_error, type = SnackbarType.Error), messages.single())
    }

    @Test
    fun failureReportsZeroImported() = runTest(dispatcher) {
        val viewModel = ContactImportViewModel { _, _ -> error("unused") }

        viewModel.runImport { error("broken file") }
        advanceUntilIdle()

        assertEquals(0, viewModel.importResult.value)
        assertFalse(viewModel.isImporting.value)
    }
}

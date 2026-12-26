package com.bookverse.contacts.ui.viewmodel.calls

import com.bookverse.contacts.domain.call.CallScreen
import com.bookverse.contacts.domain.call.CallState
import com.bookverse.contacts.domain.call.UiCall
import com.bookverse.contacts.service.DefaultCallRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CallScreenViewModelTest {
    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        clearCalls()
    }

    @After
    fun tearDown() {
        clearCalls()
        Dispatchers.resetMain()
    }

    @Test
    fun answeringMovesToTheInCallScreenAtOnceAndEndingKeepsTheLastFrame() {
        update("a", CallState.RINGING)
        val viewModel = open("a")
        assertEquals(CallScreen.Incoming("a"), viewModel.screen.value)

        viewModel.onAnswered()
        assertEquals(CallScreen.InCall("a"), viewModel.screen.value)

        update("a", CallState.ACTIVE)
        assertEquals(CallScreen.InCall("a"), viewModel.screen.value)

        update("a", CallState.DISCONNECTED)
        assertEquals(CallScreen.Closed, viewModel.screen.value)
        assertEquals(CallScreen.InCall("a"), viewModel.shownScreen.value)
    }

    @Test
    fun aSecondCallRingsBeforeItIsAnsweredEvenIfTheFirstOneWasAnswered() {
        update("a", CallState.RINGING)
        val viewModel = open("a")
        viewModel.onAnswered()
        update("a", CallState.ACTIVE)

        update("b", CallState.RINGING)
        viewModel.open("b")
        assertEquals(CallScreen.Incoming("b"), viewModel.screen.value)

        DefaultCallRepository.remove("b")
        assertEquals(CallScreen.InCall("a"), viewModel.screen.value)
        assertTrue(viewModel.hostsCall)
    }

    @Test
    fun reopeningTheSameCallKeepsItAnswered() {
        update("a", CallState.RINGING)
        val viewModel = open("a")
        viewModel.onAnswered()

        viewModel.open("a")

        assertEquals(CallScreen.InCall("a"), viewModel.screen.value)
    }

    @Test
    fun aRejectedCallNeverHostsTheInCallScreen() {
        update("a", CallState.RINGING)
        val viewModel = open("a")

        DefaultCallRepository.remove("a")

        assertEquals(CallScreen.Closed, viewModel.screen.value)
        assertFalse(viewModel.hostsCall)
    }

    @Test
    fun anOutgoingCallGoesStraightToTheInCallScreenAndClosesWhenItEnds() {
        update("a", CallState.DIALING)
        val viewModel = open("a")
        assertEquals(CallScreen.InCall("a"), viewModel.screen.value)

        update("a", CallState.DISCONNECTED)
        assertEquals(CallScreen.Closed, viewModel.screen.value)
    }

    @Test
    fun withoutACallIdItFollowsTheLiveCall() {
        update("a", CallState.RINGING)

        assertEquals(CallScreen.Incoming("a"), open(null).screen.value)
    }

    private fun open(callId: String?) = CallScreenViewModel(DefaultCallRepository).apply { open(callId) }

    private fun update(id: String, state: CallState) =
        DefaultCallRepository.upsert(id, UiCall(id = id, number = "+57300", state = state))

    private fun clearCalls() {
        DefaultCallRepository.calls.value.forEach { DefaultCallRepository.remove(it.id) }
    }
}

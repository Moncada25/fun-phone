package com.bookverse.contacts.ui.viewmodel.calls

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bookverse.contacts.domain.call.CallScreen
import com.bookverse.contacts.domain.call.CallScreenPolicy
import com.bookverse.contacts.domain.call.CallState
import com.bookverse.contacts.service.CallRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CallScreenViewModel(
    private val callRepository: CallRepository,
) : ViewModel() {
    var requestedCallId: String? = null
        private set
    private var answered = false
    var hostsCall = false
        private set

    private val _screen = MutableStateFlow<CallScreen>(CallScreen.Closed)
    val screen: StateFlow<CallScreen> = _screen.asStateFlow()

    private val _shownScreen = MutableStateFlow<CallScreen>(CallScreen.Closed)
    val shownScreen: StateFlow<CallScreen> = _shownScreen.asStateFlow()

    init {
        viewModelScope.launch {
            callRepository.calls.collect { refresh() }
        }
    }

    fun open(callId: String?) {
        val target = callId
            ?: callRepository.calls.value.firstOrNull { it.state != CallState.DISCONNECTED }?.id
        if (target != requestedCallId) {
            requestedCallId = target
            answered = false
        }
        refresh()
    }

    fun onAnswered() {
        answered = true
        refresh()
    }

    private fun refresh() {
        val next = CallScreenPolicy.resolve(
            requestedCallId = requestedCallId,
            answered = answered,
            hostsCall = hostsCall,
            calls = callRepository.calls.value,
        )
        if (next is CallScreen.InCall) hostsCall = true
        if (next is CallScreen.InCall || next is CallScreen.Incoming) _shownScreen.value = next
        _screen.value = next
    }

    companion object {
        fun provideFactory(callRepository: CallRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    @Suppress("UNCHECKED_CAST")
                    return CallScreenViewModel(callRepository) as T
                }
            }
    }
}

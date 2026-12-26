package com.bookverse.contacts.ui.viewmodel.calls

import com.bookverse.contacts.domain.call.CallContactLookup
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CallerNameCache(private val scope: CoroutineScope) {
    private val _names = MutableStateFlow<Map<String, String>>(emptyMap())
    val names: StateFlow<Map<String, String>> = _names.asStateFlow()

    private val requested = mutableSetOf<String>()

    fun resolve(numbers: Collection<String>, lookup: CallContactLookup) {
        numbers.filter { it.isNotBlank() && requested.add(it) }.forEach { number ->
            scope.launch {
                lookup.findByPhoneNumber(number)?.name?.let { name ->
                    _names.update { it + (number to name) }
                }
            }
        }
    }
}

package com.bookverse.contacts.ui.viewmodel.calls

import android.graphics.Bitmap
import com.bookverse.contacts.domain.call.CallContactLookup
import com.bookverse.contacts.domain.call.CallContactPresentation
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CallContactResolver(private val scope: CoroutineScope) {
    private val _number = MutableStateFlow<String?>(null)
    val number: StateFlow<String?> = _number.asStateFlow()

    private val _contact = MutableStateFlow<CallContactPresentation?>(null)
    val contact: StateFlow<CallContactPresentation?> = _contact.asStateFlow()

    private val _photo = MutableStateFlow<Bitmap?>(null)
    val photo: StateFlow<Bitmap?> = _photo.asStateFlow()

    private val _settled = MutableStateFlow(false)
    val settled: StateFlow<Boolean> = _settled.asStateFlow()

    private var job: Job? = null

    fun resolve(number: String?, lookup: CallContactLookup) {
        if (number.isNullOrBlank()) {
            if (_number.value == null) _settled.value = true
            return
        }
        if (number == _number.value) {
            if (_contact.value != null || job?.isActive == true) return
        } else {
            _number.value = number
            _settled.value = false
            _contact.value = null
            _photo.value = null
        }
        job?.cancel()
        job = scope.launch {
            val found = lookup.findByPhoneNumber(number)
            _contact.value = found
            _settled.value = true
            _photo.value = found?.photoUri?.let { lookup.loadPhoto(it) }
        }
    }

    fun reset() {
        job?.cancel()
        job = null
        _settled.value = false
        _number.value = null
        _contact.value = null
        _photo.value = null
    }
}

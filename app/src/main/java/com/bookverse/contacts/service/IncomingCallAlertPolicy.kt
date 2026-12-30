package com.bookverse.contacts.service

import com.bookverse.contacts.utils.AppVisibility
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

internal object IncomingCallAlertPolicy {
    const val SCREEN_DEADLINE_MILLIS = 1_500L

    fun startsQuiet(fullScreen: Boolean, deviceLocked: Boolean): Boolean = fullScreen && !deviceLocked

    fun needsPopUp(stillRinging: Boolean, callScreenVisible: Boolean, appInForeground: Boolean): Boolean =
        stillRinging && !callScreenVisible && !appInForeground

    fun popUpAfterLeaving(
        closing: Boolean,
        screenOn: Boolean,
        deviceLocked: Boolean,
    ): Boolean = !closing && screenOn && !deviceLocked
}

internal object IncomingCallScreenVisibility {
    private val _visible = MutableStateFlow(false)
    val visible: StateFlow<Boolean> = _visible.asStateFlow()

    var isVisible: Boolean
        get() = _visible.value
        set(value) {
            _visible.value = value
        }

    val isAnyCallScreenInFront: Boolean
        get() = isVisible || AppVisibility.isForeground
}

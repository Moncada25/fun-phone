package com.bookverse.contacts.service

import com.bookverse.contacts.utils.AppVisibility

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
    @Volatile
    var isVisible: Boolean = false

    val isAnyCallScreenInFront: Boolean
        get() = isVisible || AppVisibility.isForeground
}

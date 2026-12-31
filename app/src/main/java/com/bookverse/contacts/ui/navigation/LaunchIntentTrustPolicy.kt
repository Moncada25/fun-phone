package com.bookverse.contacts.ui.navigation

internal sealed interface MissedCallRequest {
    data object Ignore : MissedCallRequest
    data object ClearOnly : MissedCallRequest
    data class Call(val number: String) : MissedCallRequest
    data class Message(val number: String) : MissedCallRequest
    data class Remind(val number: String) : MissedCallRequest
}

internal fun isInternalNotificationEntry(
    appPackageName: String,
    componentPackageName: String?,
    componentClassName: String?,
): Boolean = componentPackageName == appPackageName &&
    componentClassName == INTERNAL_NOTIFICATION_ENTRY_CLASS_NAME

internal fun resolveMissedCallRequest(
    trustedSender: Boolean,
    clearRequested: Boolean,
    action: String?,
    number: String?,
): MissedCallRequest = when {
    !trustedSender || !clearRequested -> MissedCallRequest.Ignore
    number.isNullOrBlank() -> MissedCallRequest.ClearOnly
    action == MISSED_CALL_ACTION_CALL -> MissedCallRequest.Call(number)
    action == MISSED_CALL_ACTION_MESSAGE -> MissedCallRequest.Message(number)
    action == MISSED_CALL_ACTION_REMIND -> MissedCallRequest.Remind(number)
    else -> MissedCallRequest.ClearOnly
}

internal fun shouldHonorIncomingSurfaceExtras(hasLiveCall: Boolean): Boolean = hasLiveCall

internal fun shouldHonorInCallSurfaceExtras(
    hasLiveCall: Boolean,
    requestedByApp: Boolean,
): Boolean = hasLiveCall || requestedByApp

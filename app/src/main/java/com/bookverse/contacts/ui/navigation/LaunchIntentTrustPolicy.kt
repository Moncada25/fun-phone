package com.bookverse.contacts.ui.navigation

internal const val INTERNAL_NOTIFICATION_ENTRY_CLASS_NAME = "com.bookverse.contacts.InternalNotificationEntry"
internal const val MISSED_CALL_ACTION_CALL = "call"
internal const val MISSED_CALL_ACTION_MESSAGE = "message"
internal const val CALL_SURFACE_REQUEST_WINDOW_MS = 15_000L

internal sealed interface MissedCallRequest {
    data object Ignore : MissedCallRequest
    data object ClearOnly : MissedCallRequest
    data class Call(val number: String) : MissedCallRequest
    data class Message(val number: String) : MissedCallRequest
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
    else -> MissedCallRequest.ClearOnly
}

internal fun isCallSurfaceRequestFresh(
    requestedAtElapsedMs: Long?,
    nowElapsedMs: Long,
    windowMs: Long = CALL_SURFACE_REQUEST_WINDOW_MS,
): Boolean = requestedAtElapsedMs != null && nowElapsedMs - requestedAtElapsedMs in 0..windowMs

internal fun shouldHonorIncomingSurfaceExtras(hasLiveCall: Boolean): Boolean = hasLiveCall

internal fun shouldHonorInCallSurfaceExtras(
    hasLiveCall: Boolean,
    requestedByApp: Boolean,
): Boolean = hasLiveCall || requestedByApp

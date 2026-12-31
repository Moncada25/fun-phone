package com.bookverse.contacts.ui.navigation

const val INTERNAL_NOTIFICATION_ENTRY_CLASS_NAME = "com.bookverse.contacts.InternalNotificationEntry"
const val EXTRA_ADD_CALL = "incall_add_call"
const val MISSED_CALL_ACTION_CALL = "call"
const val MISSED_CALL_ACTION_MESSAGE = "message"
const val MISSED_CALL_ACTION_REMIND = "remind"
const val CALL_SURFACE_REQUEST_WINDOW_MS = 15_000L

fun isCallSurfaceRequestFresh(
    requestedAtElapsedMs: Long?,
    nowElapsedMs: Long,
    windowMs: Long = CALL_SURFACE_REQUEST_WINDOW_MS,
): Boolean = requestedAtElapsedMs != null && nowElapsedMs - requestedAtElapsedMs in 0..windowMs

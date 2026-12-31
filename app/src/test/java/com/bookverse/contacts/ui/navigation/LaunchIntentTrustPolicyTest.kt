package com.bookverse.contacts.ui.navigation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LaunchIntentTrustPolicyTest {
    private val appPackage = "com.bookverse.contacts"

    @Test
    fun internalAliasFromOwnPackage_isTrusted() {
        assertTrue(isInternalNotificationEntry(appPackage, appPackage, INTERNAL_NOTIFICATION_ENTRY_CLASS_NAME))
    }

    @Test
    fun mainActivityComponent_isNotTrusted() {
        assertFalse(isInternalNotificationEntry(appPackage, appPackage, "com.bookverse.contacts.MainActivity"))
    }

    @Test
    fun launcherAliasOrMissingComponent_isNotTrusted() {
        assertFalse(isInternalNotificationEntry(appPackage, appPackage, "com.bookverse.contacts.LauncherIconClassic"))
        assertFalse(isInternalNotificationEntry(appPackage, null, null))
    }

    @Test
    fun aliasNameFromAnotherPackage_isNotTrusted() {
        assertFalse(isInternalNotificationEntry(appPackage, "com.evil.app", INTERNAL_NOTIFICATION_ENTRY_CLASS_NAME))
    }

    @Test
    fun untrustedSender_neverClearsNorCalls() {
        assertEquals(
            MissedCallRequest.Ignore,
            resolveMissedCallRequest(
                trustedSender = false,
                clearRequested = true,
                action = MISSED_CALL_ACTION_CALL,
                number = "+573001112233",
            ),
        )
    }

    @Test
    fun trustedSenderWithoutClearFlag_isIgnored() {
        assertEquals(
            MissedCallRequest.Ignore,
            resolveMissedCallRequest(
                trustedSender = true,
                clearRequested = false,
                action = MISSED_CALL_ACTION_CALL,
                number = "+573001112233",
            ),
        )
    }

    @Test
    fun trustedCallBack_dialsTheNumber() {
        assertEquals(
            MissedCallRequest.Call("+573001112233"),
            resolveMissedCallRequest(true, true, MISSED_CALL_ACTION_CALL, "+573001112233"),
        )
    }

    @Test
    fun trustedMessage_opensMessaging() {
        assertEquals(
            MissedCallRequest.Message("+573001112233"),
            resolveMissedCallRequest(true, true, MISSED_CALL_ACTION_MESSAGE, "+573001112233"),
        )
        assertEquals(
            MissedCallRequest.Remind("+573001112233"),
            resolveMissedCallRequest(true, true, MISSED_CALL_ACTION_REMIND, "+573001112233"),
        )
        assertEquals(
            MissedCallRequest.Ignore,
            resolveMissedCallRequest(false, true, MISSED_CALL_ACTION_REMIND, "+573001112233"),
        )
    }

    @Test
    fun trustedContentTapOrBlankNumber_onlyClears() {
        assertEquals(MissedCallRequest.ClearOnly, resolveMissedCallRequest(true, true, null, null))
        assertEquals(MissedCallRequest.ClearOnly, resolveMissedCallRequest(true, true, MISSED_CALL_ACTION_CALL, " "))
        assertEquals(MissedCallRequest.ClearOnly, resolveMissedCallRequest(true, true, "other", "123"))
    }

    @Test
    fun callSurfaceRequest_isFreshOnlyInsideTheWindow() {
        assertFalse(isCallSurfaceRequestFresh(null, 1_000L))
        assertTrue(isCallSurfaceRequestFresh(1_000L, 1_000L))
        assertTrue(isCallSurfaceRequestFresh(1_000L, 1_000L + CALL_SURFACE_REQUEST_WINDOW_MS))
        assertFalse(isCallSurfaceRequestFresh(1_000L, 1_001L + CALL_SURFACE_REQUEST_WINDOW_MS))
        assertFalse(isCallSurfaceRequestFresh(2_000L, 1_000L))
    }

    @Test
    fun incomingSurfaceExtras_needALiveCall() {
        assertTrue(shouldHonorIncomingSurfaceExtras(hasLiveCall = true))
        assertFalse(shouldHonorIncomingSurfaceExtras(hasLiveCall = false))
    }

    @Test
    fun inCallSurfaceExtras_needALiveCallOrAnOwnRequest() {
        assertTrue(shouldHonorInCallSurfaceExtras(hasLiveCall = true, requestedByApp = false))
        assertTrue(shouldHonorInCallSurfaceExtras(hasLiveCall = false, requestedByApp = true))
        assertFalse(shouldHonorInCallSurfaceExtras(hasLiveCall = false, requestedByApp = false))
    }
}

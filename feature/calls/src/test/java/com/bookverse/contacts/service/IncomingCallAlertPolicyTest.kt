package com.bookverse.contacts.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IncomingCallAlertPolicyTest {
    @Test
    fun onlyAnUnlockedFullScreenCallStartsWithoutPopUp() {
        assertTrue(IncomingCallAlertPolicy.startsQuiet(fullScreen = true, deviceLocked = false))
        assertFalse(IncomingCallAlertPolicy.startsQuiet(fullScreen = true, deviceLocked = true))
        assertFalse(IncomingCallAlertPolicy.startsQuiet(fullScreen = false, deviceLocked = false))
    }

    @Test
    fun thePopUpIsTheFallbackWhenNoCallScreenIsVisible() {
        assertTrue(needsPopUp())
        assertFalse(needsPopUp(stillRinging = false))
        assertFalse(needsPopUp(callScreenVisible = true))
        assertFalse(needsPopUp(appInForeground = true))
    }

    @Test
    fun leavingTheCallScreenBringsThePopUpUnlessThePhoneWasLockedOrTheScreenTurnedOff() {
        assertTrue(popUpAfterLeaving())
        assertFalse(popUpAfterLeaving(closing = true))
        assertFalse(popUpAfterLeaving(screenOn = false))
        assertFalse(popUpAfterLeaving(deviceLocked = true))
    }

    private fun needsPopUp(
        stillRinging: Boolean = true,
        callScreenVisible: Boolean = false,
        appInForeground: Boolean = false,
    ) = IncomingCallAlertPolicy.needsPopUp(stillRinging, callScreenVisible, appInForeground)

    private fun popUpAfterLeaving(
        closing: Boolean = false,
        screenOn: Boolean = true,
        deviceLocked: Boolean = false,
    ) = IncomingCallAlertPolicy.popUpAfterLeaving(closing, screenOn, deviceLocked)
}

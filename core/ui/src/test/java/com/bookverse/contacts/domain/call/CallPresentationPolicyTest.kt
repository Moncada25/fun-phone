package com.bookverse.contacts.domain.call

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallPresentationPolicyTest {
    private fun call(
        id: String,
        state: CallState,
        isOnHold: Boolean = false,
        parentId: String? = null,
    ) = UiCall(
        id = id,
        number = "redacted-$id",
        state = state,
        isOnHold = isOnHold,
        parentId = parentId,
    )

    @Test
    fun statusFollowsTheCallLifecycle() {
        assertEquals(CallStatus.Connecting, CallPresentationPolicy.status(null, 0))
        assertEquals(CallStatus.Dialing, CallPresentationPolicy.status(call("a", CallState.DIALING), 0))
        assertEquals(CallStatus.Ringing, CallPresentationPolicy.status(call("a", CallState.RINGING), 0))
        assertEquals(CallStatus.Elapsed(42), CallPresentationPolicy.status(call("a", CallState.ACTIVE), 42))
        assertEquals(CallStatus.Ended, CallPresentationPolicy.status(call("a", CallState.DISCONNECTED), 9))
    }

    @Test
    fun aCallThatWasAlreadyShownEndsInsteadOfConnectingAgain() {
        assertEquals(CallStatus.Ended, CallPresentationPolicy.status(null, 0, callSeen = true))
        assertEquals(CallStatus.Dialing, CallPresentationPolicy.status(call("b", CallState.DIALING), 0, callSeen = true))
    }

    @Test
    fun holdWinsOverTheTimerAndNegativeDurationsClampToZero() {
        assertEquals(
            CallStatus.OnHold,
            CallPresentationPolicy.status(call("a", CallState.ACTIVE, isOnHold = true), 30),
        )
        assertEquals(CallStatus.OnHold, CallPresentationPolicy.status(call("a", CallState.ON_HOLD), 30))
        assertEquals(CallStatus.Elapsed(0), CallPresentationPolicy.status(call("a", CallState.ACTIVE), -4))
    }

    @Test
    fun durationAddsHoursOnlyForLongCalls() {
        assertEquals("0:00", CallPresentationPolicy.formatDuration(0))
        assertEquals("1:05", CallPresentationPolicy.formatDuration(65))
        assertEquals("59:59", CallPresentationPolicy.formatDuration(3599))
        assertEquals("1:00:00", CallPresentationPolicy.formatDuration(3600))
        assertEquals("2:03:04", CallPresentationPolicy.formatDuration(7384))
        assertEquals("0:00", CallPresentationPolicy.formatDuration(-5))
    }

    @Test
    fun numberShowsBelowANameBeforeTheContactLookupFinishes() {
        assertEquals("+1 310 555 0101", CallPresentationPolicy.numberBelowName("Ana", "+1 310 555 0101"))
    }

    @Test
    fun numberIsNotRepeatedWhenItIsAlreadyTheTitle() {
        assertNull(CallPresentationPolicy.numberBelowName("+13105550101", "+13105550101"))
        assertNull(CallPresentationPolicy.numberBelowName("+1 310-555-0101", "+13105550101"))
        assertNull(CallPresentationPolicy.numberBelowName("Unknown", ""))
        assertEquals("*86", CallPresentationPolicy.numberBelowName("Voicemail", "*86"))
    }

    @Test
    fun matchingPhonePrefersAnExactDigitMatchOverASuffix() {
        val home = CallPhonePresentation("+57 310 555 0101", CallPhoneType.HOME)
        val mobile = CallPhonePresentation("310 555 0101", CallPhoneType.MOBILE)

        assertEquals(mobile, CallPresentationPolicy.matchingPhone(listOf(home, mobile), "3105550101"))
        assertEquals(home, CallPresentationPolicy.matchingPhone(listOf(home), "3105550101"))
    }

    @Test
    fun matchingPhoneNeverPicksAnUnrelatedOrTooShortNumber() {
        val work = CallPhonePresentation("+1 650 555 0199", CallPhoneType.WORK)
        val shortCode = CallPhonePresentation("101", CallPhoneType.OTHER)

        assertNull(CallPresentationPolicy.matchingPhone(listOf(work), "3105550101"))
        assertNull(CallPresentationPolicy.matchingPhone(listOf(shortCode), "3105550101"))
        assertNull(CallPresentationPolicy.matchingPhone(listOf(work), ""))
        assertEquals(shortCode, CallPresentationPolicy.matchingPhone(listOf(shortCode), "101"))
    }

    @Test
    fun heldCallIsTheOtherTopLevelCallOnHold() {
        val active = call("active", CallState.ACTIVE)
        val held = call("held", CallState.ON_HOLD)
        val participant = call("child", CallState.ON_HOLD, parentId = "active")

        assertEquals(held, CallPresentationPolicy.heldCall(listOf(active, held), active))
        assertNull(CallPresentationPolicy.heldCall(listOf(active, participant), active))
        assertNull(CallPresentationPolicy.heldCall(listOf(held), held))
        assertNull(CallPresentationPolicy.heldCall(listOf(active, held), null))
    }

    @Test
    fun hangingUpWaitsForTheCallToEndUnlessThereIsNoCallOrAnotherOneRings() {
        val active = call("active", CallState.ACTIVE)
        val held = call("held", CallState.ON_HOLD)
        val ringing = call("ringing", CallState.RINGING)

        assertFalse(CallPresentationPolicy.closesOnHangUp(active, listOf(active, held)))
        assertTrue(CallPresentationPolicy.closesOnHangUp(null, emptyList()))
        assertTrue(CallPresentationPolicy.closesOnHangUp(active, listOf(active, ringing)))
    }
}

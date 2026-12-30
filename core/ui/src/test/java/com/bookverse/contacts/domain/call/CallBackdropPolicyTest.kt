package com.bookverse.contacts.domain.call

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CallBackdropPolicyTest {
    private val global = ResolvedCallBackground<String>(image = null, preset = CallBackgroundPreset.OCEAN)
    private val contact = ResolvedCallBackground("contact", null)

    @Test
    fun theFirstKnownBackgroundShowsWithoutWaitingForTheCaller() {
        assertEquals(global, CallBackdropPolicy.next(shown = null, requested = global, callerSettled = false))
        assertNull(CallBackdropPolicy.next<String>(shown = null, requested = null, callerSettled = false))
    }

    @Test
    fun theShownBackgroundStaysWhileTheCallerIsLookedUp() {
        assertEquals(contact, CallBackdropPolicy.next(shown = contact, requested = global, callerSettled = false))
        assertEquals(contact, CallBackdropPolicy.next(shown = contact, requested = null, callerSettled = true))
    }

    @Test
    fun theCallersBackgroundReplacesTheGlobalOneOnceItIsKnown() {
        assertEquals(contact, CallBackdropPolicy.next(shown = global, requested = contact, callerSettled = true))
    }
}

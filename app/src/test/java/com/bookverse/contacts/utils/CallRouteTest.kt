package com.bookverse.contacts.utils

import org.junit.Assert.assertEquals
import org.junit.Test

class CallRouteTest {
    @Test
    fun theDefaultDialerPlacesEveryCallItself() {
        assertEquals(CallRoute.PLACE, resolveCallRoute(isDefaultDialer = true, isEmergency = false))
        assertEquals(CallRoute.PLACE, resolveCallRoute(isDefaultDialer = true, isEmergency = true))
    }

    @Test
    fun withoutTheRoleAnEmergencyNumberGoesToTheSystemDialerInsteadOfTheRolePrompt() {
        assertEquals(CallRoute.HAND_OFF_TO_SYSTEM, resolveCallRoute(isDefaultDialer = false, isEmergency = true))
        assertEquals(CallRoute.REQUEST_ROLE, resolveCallRoute(isDefaultDialer = false, isEmergency = false))
    }
}

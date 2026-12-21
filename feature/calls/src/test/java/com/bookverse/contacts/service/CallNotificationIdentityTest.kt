package com.bookverse.contacts.service

import org.junit.Assert.assertEquals
import org.junit.Test

class CallNotificationIdentityTest {
    @Test
    fun aCallerWithoutNameOrNumberIsShownAsUnknown() {
        assertEquals("Unknown", incomingCallDisplayName(null, null, "", "Unknown"))
        assertEquals("Unknown", incomingCallDisplayName("  ", "", "", "Unknown"))
    }

    @Test
    fun theFirstNonBlankOfTelecomNameContactNameAndNumberWins() {
        assertEquals("Ada", incomingCallDisplayName("Ada", "Contact", "+123", "Unknown"))
        assertEquals("Contact", incomingCallDisplayName(null, "Contact", "+123", "Unknown"))
        assertEquals("+123", incomingCallDisplayName("", null, "+123", "Unknown"))
    }

    @Test
    fun missedCallIntentsOfNeighbouringNumbersNeverShareAnIdentity() {
        val identities = listOf("missed:5550004", "missed:5550005").flatMap { tag ->
            listOf(null, CallNotificationManager.MISSED_ACTION_CALL, CallNotificationManager.MISSED_ACTION_MESSAGE).map { action ->
                missedCallIntentIdentity(tag, action)
            }
        }

        assertEquals(identities.size, identities.toSet().size)
    }
}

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
    fun theNotificationSaysWhichSimReceivesTheCall() {
        assertEquals("Incoming call · SIM 1 · Claro", incomingCallText("SIM 1 · Claro", emptyList(), "Incoming call"))
        assertEquals(
            "SIM 1 · Claro · No previous calls",
            incomingCallText("SIM 1 · Claro", listOf("No previous calls."), "Incoming call"),
        )
    }

    @Test
    fun withoutASimLabelTheNotificationStaysAsBefore() {
        assertEquals("Incoming call", incomingCallText(null, emptyList(), "Incoming call"))
        assertEquals("You called · Verified", incomingCallText(null, listOf("You called.", "Verified"), "Incoming call"))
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

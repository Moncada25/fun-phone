package com.bookverse.contacts.domain.call

import org.junit.Assert.assertEquals
import org.junit.Test

class SimLabelPolicyTest {
    @Test
    fun aPhoneWithOneActiveSimShowsNoLabel() {
        assertEquals(emptyMap<String, String>(), labels())
        assertEquals(emptyMap<String, String>(), labels(SimLine("a", 0, "Claro")))
    }

    @Test
    fun eachSimShowsItsSlotAndItsName() {
        assertEquals(
            mapOf("a" to "SIM 1 · Claro", "b" to "SIM 2 · Movistar"),
            labels(SimLine("a", 0, "Claro"), SimLine("b", 1, "Movistar")),
        )
    }

    @Test
    fun theNumberComesFromTheSlotAndNotFromTheOrder() {
        assertEquals(
            mapOf("b" to "SIM 2 · Movistar", "a" to "SIM 1 · Claro"),
            labels(SimLine("b", 1, "Movistar"), SimLine("a", 0, "Claro")),
        )
    }

    @Test
    fun aNameThatAlreadySaysTheSlotIsNotRepeated() {
        assertEquals(
            mapOf("a" to "SIM 1", "b" to "Sim 2 Work"),
            labels(SimLine("a", 0, "sim 1"), SimLine("b", 1, "Sim 2 Work")),
        )
    }

    @Test
    fun withoutANameTheSlotIsEnough() {
        assertEquals(
            mapOf("a" to "SIM 1", "b" to "SIM 2"),
            labels(SimLine("a", 0, null), SimLine("b", 1, "  ")),
        )
    }

    @Test
    fun withoutASlotOnlyTheNameIsShown() {
        assertEquals(
            mapOf("a" to "Claro", "b" to "Movistar"),
            labels(SimLine("a", null, "Claro"), SimLine("b", -1, "Movistar")),
        )
    }

    @Test
    fun labelsThatDoNotTellTheSimsApartAreNotShown() {
        assertEquals(emptyMap<String, String>(), labels(SimLine("a", null, "Claro"), SimLine("b", null, "Claro")))
    }

    @Test
    fun aSimWithoutSlotOrNameHasNoLabel() {
        assertEquals(mapOf("a" to "SIM 1"), labels(SimLine("a", 0, null), SimLine("b", null, null)))
    }

    private fun labels(vararg lines: SimLine) = SimLabelPolicy.labels(lines.toList()) { number -> "SIM $number" }
}

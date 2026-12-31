package com.bookverse.contacts.domain.call

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CallPrefixPolicyTest {
    private fun matches(prefix: String, number: String, home: String? = "+57") =
        CallPrefixPolicy.matches(listOf(checkNotNull(CallPrefixPolicy.normalize(prefix))), number, home)

    @Test
    fun normalizesWhatPeopleType() {
        assertEquals("+57", CallPrefixPolicy.normalize(" +57 "))
        assertEquals("+57601", CallPrefixPolicy.normalize("00 57 (601)"))
        assertEquals("601", CallPrefixPolicy.normalize("6-01"))
        assertEquals("0800", CallPrefixPolicy.normalize("0800"))
        for (invalid in listOf("", "+", "00", "6", "+0", "60a", "+57#", "1234567890123")) {
            assertNull(invalid, CallPrefixPolicy.normalize(invalid))
        }
    }

    @Test
    fun aCountryMatchesOnlyItsNumbers() {
        assertTrue(matches("+44", "+442071234567"))
        assertTrue(matches("+44", "00442071234567"))
        assertFalse(matches("+44", "+573001234567"))
        assertFalse(matches("+44", "4421234567"))
        assertFalse(matches("+44", "3004412345"))
    }

    @Test
    fun aNationalPrefixMatchesWithAndWithoutTheCountryCode() {
        assertTrue(matches("601", "6011234567"))
        assertTrue(matches("601", "+576011234567"))
        assertTrue(matches("601", "00576011234567"))
        assertTrue(matches("601", "576011234567"))
        assertFalse(matches("601", "+16011234567"))
        assertFalse(matches("601", "3006011234"))
    }

    @Test
    fun aPrefixWithCountryCodeMatchesTheLocalForm() {
        assertTrue(matches("+57601", "6011234567"))
        assertTrue(matches("+57601", "+576011234567"))
        assertFalse(matches("+57601", "6021234567"))
        assertFalse(matches("+57601", "6011234567", home = "+1"))
        assertFalse(matches("+57601", "6011234567", home = null))
    }

    @Test
    fun theTrunkZeroIsOptional() {
        assertTrue(matches("020", "+442071234567", home = "+44"))
        assertTrue(matches("20", "02071234567", home = "+44"))
        assertTrue(matches("+4420", "02071234567", home = "+44"))
        assertTrue(matches("06", "+390612345678", home = "+39"))
        assertTrue(matches("+3906", "0612345678", home = "+39"))
    }

    @Test
    fun aNumberEqualToThePrefixOrShorterIsNotBlocked() {
        assertFalse(matches("123", "123"))
        assertFalse(matches("601", "60"))
        assertFalse(CallPrefixPolicy.matches(emptyList(), "6011234567", "+57"))
    }

    @Test
    fun warnsAboutTheOwnCountryAndDropsDamagedEntries() {
        assertTrue(CallPrefixPolicy.coversHomeCountry("+57", "+57"))
        assertTrue(CallPrefixPolicy.coversHomeCountry("+5", "+57"))
        assertFalse(CallPrefixPolicy.coversHomeCountry("+57601", "+57"))
        assertFalse(CallPrefixPolicy.coversHomeCountry("57", "+57"))
        assertEquals(listOf("+57", "601"), CallPrefixPolicy.decode(setOf("601", "+57", "0057", "x")))
        assertEquals(emptyList<String>(), CallPrefixPolicy.decode(null))
    }
}

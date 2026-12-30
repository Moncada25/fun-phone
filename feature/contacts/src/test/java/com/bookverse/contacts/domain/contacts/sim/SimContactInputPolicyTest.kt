package com.bookverse.contacts.domain.contacts.sim

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SimContactInputPolicyTest {
    private val card = SimCard(id = 1, slotIndex = 0, capacity = 250, nameMaxLength = 8, numberMaxLength = 12)

    @Test
    fun numbersKeepOnlyWhatTheSimCanDial() {
        assertEquals("+573001234567", SimContactInputPolicy.normalizeNumber(" +57 (300) 123-4567 "))
        assertEquals("*123#", SimContactInputPolicy.normalizeNumber("*123#"))
        assertEquals("6015550100,22", SimContactInputPolicy.normalizeNumber("601 555 0100,22"))
        assertEquals("3001", SimContactInputPolicy.normalizeNumber("30+01"))
        assertEquals("", SimContactInputPolicy.normalizeNumber("abc"))
    }

    @Test
    fun namesLoseExtraSpaces() {
        assertEquals("Ana Ruiz", SimContactInputPolicy.normalizeName("  Ana \n Ruiz "))
    }

    @Test
    fun limitsUseTheEncodedLengthOfTheName() {
        assertNull(check("Ana", "3001234567"))
        assertNull(check("", "3001234567"))
        assertEquals(SimWriteResult.INVALID_NUMBER, check("Ana", "+"))
        assertEquals(SimWriteResult.NUMBER_TOO_LONG, check("Ana", "1234567890123"))
        assertEquals(SimWriteResult.NAME_TOO_LONG, check("Ana Maria", "3001234567"))
        assertEquals(
            SimWriteResult.NAME_TOO_LONG,
            SimContactInputPolicy.check(card, "Íñigo", "3001234567") { it.length * 2 + 1 },
        )
    }

    @Test
    fun namesTheSimCannotStoreAreRejected() {
        assertEquals(
            SimWriteResult.NAME_UNSUPPORTED,
            SimContactInputPolicy.check(card, "Ана", "3001234567") {
                SimContactInputPolicy.UNSUPPORTED_NAME_LENGTH
            },
        )
    }

    @Test
    fun oldPhonesGetPlainLettersInsteadOfLostAccents() {
        assertEquals("Mama Ruiz", SimContactInputPolicy.toGsmName("Mamá Ruíz"))
        assertEquals("Íñigo".replace('Í', 'I'), SimContactInputPolicy.toGsmName("Íñigo"))
        assertEquals("José $5", SimContactInputPolicy.toGsmName("José $5"))
        assertNull(SimContactInputPolicy.toGsmName("Ана"))
    }

    @Test
    fun cardsWithoutKnownLimitsOnlyNeedANumber() {
        val unknown = SimCard(id = 1, slotIndex = 0)

        assertNull(SimContactInputPolicy.check(unknown, "A".repeat(60), "1".repeat(40)) { null })
    }

    private fun check(name: String, number: String) =
        SimContactInputPolicy.check(card, name, number) { null }

    @Test
    fun theCountryCodeIsAddedOnlyToNumbersThatNeedIt() {
        assertEquals("+573005550199", SimContactInputPolicy.numberWithCountry("300 555-0199", "+57"))
        assertEquals("+13005550199", SimContactInputPolicy.numberWithCountry("+1 300 555 0199", "57"))
        assertEquals("*611", SimContactInputPolicy.numberWithCountry("*611", "57"))
        assertEquals("3005550199", SimContactInputPolicy.numberWithCountry("3005550199", null))
    }
}

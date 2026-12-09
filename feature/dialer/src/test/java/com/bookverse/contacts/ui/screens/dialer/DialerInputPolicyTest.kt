package com.bookverse.contacts.ui.screens.dialer

import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactPhone
import org.junit.Assert.assertEquals
import org.junit.Test

class DialerInputPolicyTest {
    @Test
    fun pasteRemovesFormattingAndKeepsTheLogicalCursor() {
        assertEquals(
            DialerEditValue(text = "+15550199", selectionStart = 7),
            sanitizePastedDialerText(
                rawText = "+1 (555) 01-99 ext",
                rawCursor = 11,
            ),
        )
    }

    @Test
    fun internationalNumbersKeepTheirPrefixDuringEditingAndCalling() {
        assertEquals("+1555010099", sanitizeDialerText(" +1 (555) 010-099"))
        assertEquals("+1555010099", sanitizeDialerText("++1 (555)+010-099"))
        assertEquals(
            DialerEditValue("+15550100997", 12),
            insertDialerText(DialerEditValue("+1555010099", 11), "7"),
        )
        assertEquals(
            DialerActionResolution.Execute("+1555010099"),
            resolveDialerAction("+1555010099", null, "+57", "CO", fakeFormatter),
        )
        assertEquals(
            DialerActionResolution.RestoreLastDialed("+1555010099"),
            resolveDialerAction("", "+1555010099", "+57", "CO", fakeFormatter),
        )
    }

    @Test
    fun insertReplacesTheSelectedRangeAndRejectsOverflow() {
        assertEquals(
            DialerEditValue(text = "12*#56", selectionStart = 4),
            insertDialerText(
                current = DialerEditValue("123456", selectionStart = 2, selectionEnd = 4),
                insertedText = "*#",
            ),
        )
        assertEquals(
            DialerEditValue("1234", selectionStart = 4),
            insertDialerText(
                current = DialerEditValue("1234", selectionStart = 4),
                insertedText = "5",
                maxLength = 4,
            ),
        )
    }

    @Test
    fun deleteHandlesSelectionCursorAndLongPressClear() {
        assertEquals(
            DialerEditValue("145", selectionStart = 1),
            deleteDialerText(DialerEditValue("12345", 1, 3)),
        )
        assertEquals(
            DialerEditValue("145", selectionStart = 1),
            deleteDialerText(DialerEditValue("1245", 2)),
        )
        assertEquals(
            DialerEditValue("", selectionStart = 0),
            deleteDialerText(DialerEditValue("145", 3), deleteAll = true),
        )
    }

    @Test
    fun actionRestoresLastNumberBeforeExecutingAndPrefixesOrdinaryCalls() {
        assertEquals(
            DialerActionResolution.RestoreLastDialed("5550100"),
            resolveDialerAction("", "555-0100", "+57", "CO", fakeFormatter),
        )
        assertEquals(
            DialerActionResolution.Execute("+575550100"),
            resolveDialerAction("555-0100", "ignored", "+57", "CO", fakeFormatter),
        )
        assertEquals(
            DialerActionResolution.Execute("*123#"),
            resolveDialerAction("*123#", null, "+57", "CO", fakeFormatter),
        )
        assertEquals(
            DialerActionResolution.Empty,
            resolveDialerAction("", null, "+57", "CO", fakeFormatter),
        )
    }

    @Test
    fun callingCodeIsShownOnlyWhenItWillBeDialed() {
        assertEquals("+57", dialerCallingCodePrefix("", "+57"))
        assertEquals("+57", dialerCallingCodePrefix("310 555 0101", "+57"))
        assertEquals(null, dialerCallingCodePrefix("+13105550101", "+57"))
        assertEquals(null, dialerCallingCodePrefix("*123#", "+57"))
        assertEquals(null, dialerCallingCodePrefix("#31#", "+57"))
        assertEquals(null, dialerCallingCodePrefix("3105550101", null))
        assertEquals(null, dialerCallingCodePrefix("3105550101", " "))
        assertEquals("+573105550101", buildDialerTarget("310 555 0101", "+57", "CO", fakeFormatter))
        assertEquals("+13105550101", buildDialerTarget("+13105550101", "+57", "CO", fakeFormatter))
    }

    @Test
    fun shortNumbersAreDialedWithoutCallingCode() {
        assertEquals(null, dialerCallingCodePrefix("123", "+57"))
        assertEquals(null, dialerCallingCodePrefix("555 010", "+57"))
        assertEquals("+57", dialerCallingCodePrefix("555 0101", "+57"))
        assertEquals("123", buildDialerTarget("123", "+57", "CO", fakeFormatter))
        assertEquals("+575550101", buildDialerTarget("555 0101", "+57", "CO", fakeFormatter))
    }

    @Test
    fun exactContactMatchAcceptsFormattingAndCountryCodeDifferences() {
        val codes = setOf("57", "1", "44")
        val maria = dialerContact("Maria", "+57 310 555 0101")
        val bruno = dialerContact("Bruno", "(320) 555-0199")
        val contacts = listOf(maria, bruno)

        assertEquals(maria, findExactDialerContact("3105550101", contacts, codes))
        assertEquals(maria, findExactDialerContact("+573105550101", contacts, codes))
        assertEquals(bruno, findExactDialerContact("+13205550199", contacts, codes))
        assertEquals(bruno, findExactDialerContact("3205550199", contacts, codes))
    }

    @Test
    fun partialNumbersAndServiceCodesNeverMatchAContact() {
        val codes = setOf("57", "1")
        val contacts = listOf(
            dialerContact("Maria", "+57 310 555 0101"),
            dialerContact("Service", "123"),
        )

        assertEquals(null, findExactDialerContact("310555", contacts, codes))
        assertEquals(null, findExactDialerContact("5550101", contacts, codes))
        assertEquals(null, findExactDialerContact("+993105550101", contacts, codes))
        assertEquals(null, findExactDialerContact("*123#", contacts, codes))
        assertEquals(null, findExactDialerContact("", contacts, codes))
        assertEquals("Service", findExactDialerContact("123", contacts, codes)?.name)
    }

    @Test
    fun aCallingCodeIsNeverStrippedFromAShortNumber() {
        val codes = setOf("57", "30")
        val contacts = listOf(dialerContact("Service", "122"))

        assertEquals(null, findExactDialerContact("30122", contacts, codes))
        assertEquals(null, findExactDialerContact("+30122", contacts, codes))
        assertEquals(false, areDialerNumbersEquivalent("57122", "122", codes))
        assertEquals("Service", findExactDialerContact("122", contacts, codes)?.name)
    }

    @Test
    fun nationalNumbersAreFormattedForTheSelectedCountry() {
        assertEquals("+3215666666", buildDialerTarget("015 66 66 66", "+32", "be", fakeFormatter))
        assertEquals("+3215666666", buildDialerTarget("0032 15 66 66 66", "+32", "BE", fakeFormatter))
        assertEquals("+390612345678", buildDialerTarget("06 1234 5678", "+39", "IT", fakeFormatter))
        assertEquals(
            DialerActionResolution.Execute("+3215666666"),
            resolveDialerAction("015666666", null, "+32", "BE", fakeFormatter),
        )
    }

    @Test
    fun numbersTheFormatterRejectsAreDialedAsTyped() {
        assertEquals("015999999", buildDialerTarget("015 99 99 99", "+32", "BE", fakeFormatter))
        assertEquals("015666666", buildDialerTarget("015 66 66 66", "+32", null, fakeFormatter))
        assertEquals("015666666", buildDialerTarget("015 66 66 66", "+32", " ", fakeFormatter))
        assertEquals("015666666", buildDialerTarget("015 66 66 66", "+32", "BE") { _, _ -> "15666666" })
    }

    @Test
    fun exactContactMatchAcceptsANationalTrunkPrefix() {
        val codes = setOf("32", "39")
        val belgian = dialerContact("Jan", "015 66 66 66")
        val international = dialerContact("Els", "+32 15 77 77 77")

        assertEquals(belgian, findExactDialerContact("+3215666666", listOf(belgian), codes))
        assertEquals(international, findExactDialerContact("015777777", listOf(international), codes))
        assertEquals(null, findExactDialerContact("+4415666666", listOf(belgian), codes))
        assertEquals(false, areDialerNumbersEquivalent("3215666", "015666", codes))
    }

    private val fakeFormatter = DialerE164Formatter { number, iso ->
        mapOf(
            ("3105550101" to "CO") to "+573105550101",
            ("5550101" to "CO") to "+575550101",
            ("5550100" to "CO") to "+575550100",
            ("015666666" to "BE") to "+3215666666",
            ("003215666666" to "BE") to "+3215666666",
            ("0612345678" to "IT") to "+390612345678",
        )[number to iso]
    }

    private fun dialerContact(name: String, number: String) = Contact(
        id = name,
        name = name,
        phones = listOf(ContactPhone(number = number, type = null)),
    )
}

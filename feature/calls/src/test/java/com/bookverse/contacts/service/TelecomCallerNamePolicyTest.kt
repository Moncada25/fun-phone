package com.bookverse.contacts.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TelecomCallerNamePolicyTest {
    @Test
    fun shouldUseTheTrimmedContactName() {
        assertEquals("Ada Lovelace", TelecomCallerNamePolicy.usableName("  Ada Lovelace ", "+15550100"))
    }

    @Test
    fun shouldIgnoreAMissingOrBlankName() {
        assertNull(TelecomCallerNamePolicy.usableName(null, "+15550100"))
        assertNull(TelecomCallerNamePolicy.usableName("   ", "+15550100"))
    }

    @Test
    fun shouldIgnoreANameThatOnlyRepeatsTheNumber() {
        assertNull(TelecomCallerNamePolicy.usableName("+1 555-0100", "+15550100"))
        assertNull(TelecomCallerNamePolicy.usableName("15550100", "+15550100"))
    }

    @Test
    fun shouldKeepANameThatContainsDigits() {
        assertEquals("Taxi 15550100", TelecomCallerNamePolicy.usableName("Taxi 15550100", "+15550100"))
        assertEquals("Ada 2", TelecomCallerNamePolicy.usableName("Ada 2", "+15550100"))
    }
}

package com.bookverse.contacts.settings

import androidx.datastore.preferences.core.mutablePreferencesOf
import com.bookverse.contacts.domain.call.CallScreeningOption
import org.junit.Assert.assertEquals
import org.junit.Test

class CallScreeningDefaultsTest {
    private val prefs = mutablePreferencesOf()

    private fun set(option: CallScreeningOption, enabled: Boolean) =
        CallPreferences.applyScreeningOption(prefs, option, enabled)

    private fun exceptions() = CallPreferences.screeningSettingsFrom(prefs)
        .let { it.allowRecentlyDialed to it.allowRepeatedCalls }

    @Test
    fun blockingUnknownNumbersForTheFirstTimeTurnsOnBothExceptions() {
        set(CallScreeningOption.BLOCK_NOT_IN_CONTACTS, true)

        assertEquals(true to true, exceptions())
    }

    @Test
    fun anExceptionThatWasTurnedOffStaysOff() {
        set(CallScreeningOption.BLOCK_NOT_IN_CONTACTS, true)
        set(CallScreeningOption.ALLOW_REPEATED_CALLS, false)
        set(CallScreeningOption.BLOCK_NOT_IN_CONTACTS, false)
        set(CallScreeningOption.BLOCK_NOT_IN_CONTACTS, true)

        assertEquals(true to false, exceptions())
    }

    @Test
    fun otherRulesLeaveTheExceptionsAlone() {
        set(CallScreeningOption.BLOCK_HIDDEN, true)
        set(CallScreeningOption.BLOCK_NOT_IN_CONTACTS, false)

        assertEquals(false to false, exceptions())
    }
}

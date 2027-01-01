package com.bookverse.contacts.ui.screens.history

import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.RecentOperation
import com.bookverse.contacts.data.model.RecentType
import com.bookverse.contacts.data.model.ScreeningNote
import com.bookverse.contacts.domain.call.CallScreeningVerdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class HistoryScreeningPolicyTest {
    @Test
    fun aCallStoppedByARuleOfTheAppCanBeAllowed() {
        assertEquals(
            AllowableCall(NUMBER, needsSpoofingWarning = false),
            allowableCall(listOf(operation(null), operation(CallScreeningVerdict.BLOCK_PREFIX))),
        )
        assertEquals(
            AllowableCall(NUMBER, needsSpoofingWarning = false),
            allowableCall(listOf(operation(CallScreeningVerdict.SILENCE_NOT_IN_CONTACTS))),
        )
    }

    @Test
    fun anyCallThatFailedTheVerificationAsksFirst() {
        val operations = listOf(
            operation(CallScreeningVerdict.BLOCK_PREFIX),
            operation(CallScreeningVerdict.BLOCK_FAILED_VERIFICATION),
        )

        assertEquals(true, allowableCall(operations)?.needsSpoofingWarning)
    }

    @Test
    fun blockedHiddenAndSystemFilteredCallsCannotBeAllowed() {
        assertNull(allowableCall(emptyList()))
        assertNull(allowableCall(listOf(operation(CallScreeningVerdict.BLOCK_LISTED))))
        assertNull(allowableCall(listOf(operation(CallScreeningVerdict.BLOCK_HIDDEN))))
        assertNull(
            allowableCall(listOf(operation(CallScreeningVerdict.BLOCK_NOT_IN_CONTACTS, recordedByApp = false))),
        )
    }

    private fun operation(verdict: CallScreeningVerdict?, recordedByApp: Boolean = true) = RecentOperation(
        contact = Contact(id = "", name = NUMBER, phones = emptyList()),
        date = 1L,
        type = RecentType.CALL_BLOCKED,
        target = NUMBER,
        screening = verdict?.storedReason?.let { ScreeningNote(it, recordedByApp) },
    )

    private companion object {
        const val NUMBER = "+573005550100"
    }
}

package com.bookverse.contacts.domain.call

import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.RecentOperation
import com.bookverse.contacts.data.model.RecentOperationSource
import com.bookverse.contacts.data.model.RecentType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CallNotePolicyTest {
    @Test
    fun aCallIsKeyedByItsSubscriberDigitsAndDate() {
        val key = CallNotePolicy.keyFor(operation("+57 (300) 555-0108", RecentType.CALL_RECEIVED, 9000))

        assertEquals(CallNoteKey("3005550108", 9000), key)
    }

    @Test
    fun theSameNumberWrittenDifferentlyGetsTheSameKey() {
        val local = CallNotePolicy.keyFor(operation("300 555 0108", RecentType.CALL_SENT, 9000))
        val international = CallNotePolicy.keyFor(operation("+573005550108", RecentType.CALL_SENT, 9000))

        assertEquals(local, international)
    }

    @Test
    fun everyCallTypeCanCarryANoteButOtherOperationsCannot() {
        RecentType.entries.filter { it != RecentType.WHATSAPP_OPEN }.forEach { type ->
            assertEquals(type.name, "5550108", CallNotePolicy.keyFor(operation("5550108", type, 1))?.number)
        }
        assertNull(CallNotePolicy.keyFor(operation("5550108", RecentType.WHATSAPP_OPEN, 1)))
    }

    @Test
    fun callsWithoutANumberOrDateGetNoKey() {
        assertNull(CallNotePolicy.keyFor(operation("Unknown", RecentType.CALL_MISSED, 9000)))
        assertNull(CallNotePolicy.keyFor(operation("5550108", RecentType.CALL_MISSED, 0)))
    }

    @Test
    fun textIsTrimmedAndCapped() {
        assertEquals("call back", CallNotePolicy.cleanText("  call back \n"))
        assertEquals(CallNotePolicy.MAX_LENGTH, CallNotePolicy.cleanText("x".repeat(5_000)).length)
    }

    private fun operation(target: String, type: RecentType, date: Long) = RecentOperation(
        id = 1,
        contact = Contact(id = "", name = "", phones = emptyList()),
        date = date,
        type = type,
        target = target,
        source = RecentOperationSource.CALL_LOG,
    )
}

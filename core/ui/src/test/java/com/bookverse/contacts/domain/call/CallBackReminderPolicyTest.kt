package com.bookverse.contacts.domain.call

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class CallBackReminderPolicyTest {
    private val zone = ZoneId.of("America/Bogota")

    private fun millis(at: String) = LocalDateTime.parse(at).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun suggestsAnHourLaterRoundedUpToFiveMinutes() {
        assertEquals(millis("2027-01-01T11:05"), CallBackReminderPolicy.suggestedTime(millis("2027-01-01T10:01:30"), zone))
        assertEquals(millis("2027-01-01T11:00"), CallBackReminderPolicy.suggestedTime(millis("2027-01-01T10:00:59"), zone))
        assertEquals(millis("2027-01-02T00:00"), CallBackReminderPolicy.suggestedTime(millis("2027-01-01T22:58"), zone))
    }

    @Test
    fun recognizesOnlyAMessageThatIsJustANumber() {
        assertEquals("+57 (601) 123-4567", CallBackReminderPolicy.numberIn(" +57 (601) 123-4567 "))
        for (text in listOf(null, "", "12", "Call 6011234567", "6011234567\n6021234567", "1".repeat(18))) {
            assertNull(text, CallBackReminderPolicy.numberIn(text))
        }
    }
}

package com.bookverse.contacts.domain.holidays

import android.provider.CalendarContract

object CalendarEventSelection {
    fun forCalendars(calendarCount: Int): String {
        require(calendarCount > 0)
        val status = CalendarContract.Events.STATUS
        val selfStatus = CalendarContract.Events.SELF_ATTENDEE_STATUS
        return buildString {
            append("${CalendarContract.Events.CALENDAR_ID} IN (")
            append(List(calendarCount) { "?" }.joinToString(","))
            append(") AND ${CalendarContract.Events.DELETED} = 0")
            append(" AND ($status IS NULL OR $status != ${CalendarContract.Events.STATUS_CANCELED})")
            append(" AND ($selfStatus IS NULL OR $selfStatus != ${CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED})")
        }
    }
}

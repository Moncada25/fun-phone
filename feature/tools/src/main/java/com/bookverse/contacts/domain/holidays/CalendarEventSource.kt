package com.bookverse.contacts.domain.holidays

import com.bookverse.contacts.data.model.CalendarEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

data class CalendarSource(
    val id: Long,
    val name: String,
    val accountName: String,
    val accountType: String,
    val isPrimary: Boolean = false,
    val isSynced: Boolean = true,
)

data class CalendarAccount(
    val name: String,
    val type: String,
)

interface CalendarEventSource {
    suspend fun getCalendarEvents(
        calendarIds: Set<Long>,
        startDate: Long,
        endDate: Long,
    ): List<CalendarEvent>

    suspend fun getCalendars(): List<CalendarSource>

    fun requestSync(accounts: Set<CalendarAccount>): Boolean = false

    fun changes(): Flow<Unit> = emptyFlow()
}

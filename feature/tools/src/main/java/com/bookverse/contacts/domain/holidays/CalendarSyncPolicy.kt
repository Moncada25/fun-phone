package com.bookverse.contacts.domain.holidays

object CalendarSyncPolicy {
    const val LOCAL_ACCOUNT_TYPE = "LOCAL"

    fun accountsToSync(
        sources: List<CalendarSource>,
        selectedCalendarIds: Set<Long>,
    ): Set<CalendarAccount> = sources
        .asSequence()
        .filter { it.id in selectedCalendarIds }
        .filter { it.accountName.isNotBlank() && it.accountType.isNotBlank() }
        .filterNot { it.accountType.equals(LOCAL_ACCOUNT_TYPE, ignoreCase = true) }
        .map { CalendarAccount(name = it.accountName, type = it.accountType) }
        .toSet()
}

package com.bookverse.contacts.domain.holidays

object CalendarSourcePolicy {
    fun isSynced(accountType: String, syncEvents: Boolean, deleted: Boolean): Boolean =
        !deleted && (syncEvents || accountType.equals(CalendarSyncPolicy.LOCAL_ACCOUNT_TYPE, ignoreCase = true))

    fun canonical(calendars: List<CalendarSource>): List<CalendarSource> =
        calendars
            .filter(CalendarSource::isSynced)
            .groupBy(::identity)
            .values
            .map { duplicates -> duplicates.maxBy(CalendarSource::id) }

    fun resolveSelection(
        calendars: List<CalendarSource>,
        canonical: List<CalendarSource>,
        selectedIds: Set<Long>,
    ): Set<Long> {
        val canonicalByIdentity = canonical.associateBy(::identity)
        return calendars
            .filter { it.id in selectedIds }
            .mapNotNullTo(mutableSetOf()) { canonicalByIdentity[identity(it)]?.id }
    }

    private fun identity(calendar: CalendarSource): Triple<String, String, String> = Triple(
        calendar.name.trim(),
        calendar.accountName.trim(),
        calendar.accountType.trim(),
    )
}

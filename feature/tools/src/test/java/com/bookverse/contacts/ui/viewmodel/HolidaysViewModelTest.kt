package com.bookverse.contacts.ui.viewmodel

import com.bookverse.contacts.data.model.CalendarAttendee
import com.bookverse.contacts.data.model.CalendarEvent
import com.bookverse.contacts.data.model.PublicHoliday
import com.bookverse.contacts.domain.holidays.CalendarAccount
import com.bookverse.contacts.domain.holidays.CalendarEventSource
import com.bookverse.contacts.domain.holidays.CalendarSource
import com.bookverse.contacts.domain.holidays.HolidayPreferences
import com.bookverse.contacts.domain.holidays.HolidaySource
import com.bookverse.contacts.settings.Country
import com.bookverse.contacts.ui.state.HolidaysUiError
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class HolidaysViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun shouldLoadHolidaysWhenSourceIsOnline() = runTest(dispatcher) {
        val source = FakeHolidaySource(isOnline = true)
        val viewModel = viewModel(source = source)

        viewModel.performInitialLoad()
        advanceUntilIdle()

        assertEquals(listOf(source.holiday), viewModel.uiState.value.holidays)
        assertEquals(2026, source.requestedYear)
        assertEquals("CO", source.requestedCountry)
        assertEquals(null, viewModel.uiState.value.holidaysError)
    }

    @Test
    fun shouldShowCachedHolidaysWithoutAnErrorWhenOffline() = runTest(dispatcher) {
        val source = FakeHolidaySource(isOnline = false, hasCache = true)
        val viewModel = viewModel(source = source)

        viewModel.performInitialLoad()
        advanceUntilIdle()

        assertEquals(listOf(source.holiday), viewModel.uiState.value.holidays)
        assertEquals(null, viewModel.uiState.value.holidaysError)
        assertEquals(null, source.requestedYear)
    }

    @Test
    fun shouldDropThePreviousCountryHolidaysWhenTheCountryChanges() = runTest(dispatcher) {
        val viewModel = viewModel(source = FakeHolidaySource(isOnline = true))
        viewModel.performInitialLoad()
        advanceUntilIdle()

        viewModel.selectCountry(null)

        assertEquals(emptyList<PublicHoliday>(), viewModel.uiState.value.holidays)
    }

    @Test
    fun shouldStartOnProvidedCurrentMonth() {
        val currentMonth = YearMonth.of(2026, 8)

        val viewModel = viewModel(initialMonth = currentMonth)

        assertEquals(currentMonth, viewModel.uiState.value.selectedMonth)
    }

    @Test
    fun shouldExposeNoInternetWithoutCallingHolidaySource() = runTest(dispatcher) {
        val source = FakeHolidaySource(isOnline = false)
        val viewModel = viewModel(source = source)

        viewModel.performInitialLoad()
        advanceUntilIdle()

        assertEquals(HolidaysUiError.NoInternet, viewModel.uiState.value.holidaysError)
        assertTrue(source.requestedYear == null)
    }

    @Test
    fun previousMonthCrossesIntoThePreviousYearAndReloadsHolidays() = runTest(dispatcher) {
        val source = FakeHolidaySource(isOnline = true)
        val viewModel = viewModel(source = source)

        viewModel.previousMonth()
        advanceUntilIdle()

        assertEquals(2025, viewModel.uiState.value.selectedMonth.year)
        assertEquals(12, viewModel.uiState.value.selectedMonth.monthValue)
        assertEquals(2025, source.requestedYear)
    }

    @Test
    fun shouldPersistSelectedCalendarsAndLoadTheirEvents() = runTest(dispatcher) {
        val preferences = FakeHolidayPreferences()
        val calendarSource = FakeCalendarEventSource()
        val viewModel = viewModel(
            calendarEventSource = calendarSource,
            preferences = preferences,
        )

        viewModel.applyCalendarSelection(setOf(11L, 12L))
        advanceUntilIdle()

        assertEquals(setOf(11L, 12L), preferences.savedCalendarIds)
        assertEquals(setOf(11L, 12L), calendarSource.requestedCalendarIds)
        assertEquals(listOf(calendarSource.event), viewModel.uiState.value.calendarEvents)
    }

    @Test
    fun shouldMigrateEveryCalendarMatchingLegacyAccounts() = runTest(dispatcher) {
        val preferences = FakeHolidayPreferences(
            legacyAccounts = setOf("ada@example.com"),
        )
        val calendarSource = FakeCalendarEventSource()
        val viewModel = viewModel(calendarEventSource = calendarSource, preferences = preferences)

        viewModel.refreshCalendarSources()
        advanceUntilIdle()

        assertEquals(setOf(11L, 12L), viewModel.uiState.value.selectedCalendarIds)
        assertEquals(setOf(11L, 12L), preferences.savedCalendarIds)
        assertTrue(preferences.legacyCleared)
    }

    @Test
    fun aSavedStaleCalendarMovesToItsLiveDuplicate() = runTest(dispatcher) {
        val preferences = FakeHolidayPreferences(savedCalendarIds = setOf(5L))
        val calendarSource = FakeCalendarEventSource(
            extraCalendars = listOf(CalendarSource(5L, "Personal", "ada@example.com", "com.google")),
        )
        val viewModel = viewModel(calendarEventSource = calendarSource, preferences = preferences)

        viewModel.refreshCalendarSources()
        advanceUntilIdle()

        assertEquals(setOf(11L), viewModel.uiState.value.selectedCalendarIds)
        assertEquals(setOf(11L), preferences.savedCalendarIds)
        assertEquals(setOf(11L), calendarSource.requestedCalendarIds)
        assertEquals(listOf(11L, 12L, 13L), viewModel.uiState.value.calendarSources.map(CalendarSource::id))
    }

    @Test
    fun aCalendarExcludedFromSyncIsNotOffered() = runTest(dispatcher) {
        val preferences = FakeHolidayPreferences(savedCalendarIds = setOf(20L))
        val calendarSource = FakeCalendarEventSource(
            extraCalendars = listOf(
                CalendarSource(20L, "Old", "ada@example.com", "com.google", isSynced = false),
            ),
        )
        val viewModel = viewModel(calendarEventSource = calendarSource, preferences = preferences)

        viewModel.refreshCalendarSources()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.selectedCalendarIds.isEmpty())
        assertTrue(viewModel.uiState.value.calendarSources.none { it.id == 20L })
    }

    @Test
    fun syncRequestsTheAccountsOfTheSelectedCalendarsAndShowsProgress() = runTest(dispatcher) {
        val calendarSource = FakeCalendarEventSource()
        val viewModel = viewModel(
            calendarEventSource = calendarSource,
            preferences = FakeHolidayPreferences(savedCalendarIds = setOf(11L, 12L)),
        )
        viewModel.refreshCalendarSources()
        advanceUntilIdle()

        viewModel.syncCalendars()

        assertEquals(setOf(CalendarAccount("ada@example.com", "com.google")), calendarSource.syncedAccounts)
        assertTrue(viewModel.uiState.value.isSyncingCalendars)
    }

    @Test
    fun aCalendarChangeReloadsEventsAndEndsTheSync() = runTest(dispatcher) {
        val calendarSource = FakeCalendarEventSource()
        val viewModel = viewModel(
            calendarEventSource = calendarSource,
            preferences = FakeHolidayPreferences(savedCalendarIds = setOf(11L)),
        )
        viewModel.refreshCalendarSources()
        advanceUntilIdle()
        viewModel.syncCalendars()
        advanceTimeBy(100)
        val loadsBefore = calendarSource.eventLoads

        calendarSource.changes.emit(Unit)
        advanceTimeBy(600)

        assertFalse(viewModel.uiState.value.isSyncingCalendars)
        assertTrue(calendarSource.eventLoads > loadsBefore)
        assertFalse(viewModel.uiState.value.showSyncSettingsHint)
    }

    @Test
    fun theSyncIndicatorStopsAfterATimeoutWithoutChanges() = runTest(dispatcher) {
        val calendarSource = FakeCalendarEventSource()
        val viewModel = viewModel(
            calendarEventSource = calendarSource,
            preferences = FakeHolidayPreferences(savedCalendarIds = setOf(11L)),
        )
        viewModel.refreshCalendarSources()
        advanceUntilIdle()
        viewModel.syncCalendars()

        advanceTimeBy(15_001)

        assertFalse(viewModel.uiState.value.isSyncingCalendars)
        assertTrue(viewModel.uiState.value.showSyncSettingsHint)

        viewModel.dismissSyncSettingsHint()

        assertFalse(viewModel.uiState.value.showSyncSettingsHint)
    }

    @Test
    fun localCalendarsOnlyReloadWithoutRequestingASync() = runTest(dispatcher) {
        val calendarSource = FakeCalendarEventSource()
        val viewModel = viewModel(
            calendarEventSource = calendarSource,
            preferences = FakeHolidayPreferences(savedCalendarIds = setOf(13L)),
        )
        viewModel.refreshCalendarSources()
        advanceUntilIdle()

        viewModel.syncCalendars()
        advanceTimeBy(100)

        assertTrue(calendarSource.syncedAccounts.isEmpty())
        assertFalse(viewModel.uiState.value.isSyncingCalendars)
    }

    private fun viewModel(
        source: HolidaySource = FakeHolidaySource(isOnline = true),
        calendarEventSource: CalendarEventSource = FakeCalendarEventSource(),
        preferences: HolidayPreferences = FakeHolidayPreferences(),
        initialMonth: YearMonth = YearMonth.of(2026, 1),
    ) = HolidaysViewModel(
        holidaySource = source,
        calendarEventSource = calendarEventSource,
        holidayPreferences = preferences,
        initialCountry = Country(
            name = "Colombia",
            code = "+57",
            flag = "CO",
            countryCode = "CO",
        ),
        initialMonth = initialMonth,
    )

    private class FakeHolidaySource(
        private val isOnline: Boolean,
        private val hasCache: Boolean = false,
    ) : HolidaySource {
        override fun cachedHolidays(year: Int, countryCode: String): List<PublicHoliday>? =
            listOf(holiday).takeIf { hasCache }

        val holiday = PublicHoliday(
            date = "2026-07-20",
            localName = "Día de la Independencia",
            name = "Independence Day",
            countryCode = "CO",
            fixed = true,
            global = true,
            counties = null,
            launchYear = null,
            types = listOf("Public"),
        )
        var requestedYear: Int? = null
        var requestedCountry: String? = null

        override fun hasInternetConnection(): Boolean = isOnline

        override suspend fun getHolidays(
            year: Int,
            countryCode: String,
        ): Result<List<PublicHoliday>> {
            requestedYear = year
            requestedCountry = countryCode
            return Result.success(listOf(holiday))
        }
    }

    private class FakeCalendarEventSource(
        private val extraCalendars: List<CalendarSource> = emptyList(),
    ) : CalendarEventSource {
        val event = CalendarEvent(
            id = "event-1",
            title = "Calendar event",
            description = null,
            location = null,
            startDate = JANUARY_15_2026_UTC,
            endDate = JANUARY_15_2026_UTC + DAY_MILLIS,
            calendarId = "calendar-1",
            calendarName = "Personal",
            accountName = "ada@example.com",
            allDay = true,
            attendees = listOf<CalendarAttendee>(),
        )
        private val calendars = listOfNotNull(
            CalendarSource(11L, "Personal", "ada@example.com", "com.google"),
            CalendarSource(
                12L,
                "Work",
                "ada@example.com",
                "com.google",
            ),
            CalendarSource(13L, "Other", "grace@example.com", "local"),
        )
        var requestedCalendarIds: Set<Long> = emptySet()
        var eventLoads = 0
        var syncedAccounts: Set<CalendarAccount> = emptySet()
        val changes = MutableSharedFlow<Unit>()

        override suspend fun getCalendarEvents(
            calendarIds: Set<Long>,
            startDate: Long,
            endDate: Long,
        ): List<CalendarEvent> {
            requestedCalendarIds = calendarIds
            eventLoads++
            return listOf(event)
        }

        override suspend fun getCalendars(): List<CalendarSource> = calendars + extraCalendars

        override fun requestSync(accounts: Set<CalendarAccount>): Boolean {
            syncedAccounts = accounts
            return accounts.isNotEmpty()
        }

        override fun changes(): Flow<Unit> = changes
    }

    private class FakeHolidayPreferences(
        private var disclosureAccepted: Boolean = true,
        private val legacyAccounts: Set<String> = emptySet(),
        var savedCalendarIds: Set<Long> = emptySet(),
    ) : HolidayPreferences {
        var legacyCleared = false

        override fun isNetworkDisclosureAccepted(): Boolean = disclosureAccepted

        override fun setNetworkDisclosureAccepted(accepted: Boolean) {
            disclosureAccepted = accepted
        }

        override fun loadSelectedCalendarIds(): Set<Long> = savedCalendarIds

        override fun saveSelectedCalendarIds(calendarIds: Set<Long>) {
            savedCalendarIds = calendarIds
        }

        override fun loadLegacySelectedAccounts(): Set<String> = legacyAccounts

        override fun clearLegacySelectedAccounts() {
            legacyCleared = true
        }
    }
}

private const val JANUARY_15_2026_UTC = 1_768_435_200_000L
private const val DAY_MILLIS = 86_400_000L

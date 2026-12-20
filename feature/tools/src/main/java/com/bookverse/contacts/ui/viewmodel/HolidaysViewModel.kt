package com.bookverse.contacts.ui.viewmodel

import com.bookverse.contacts.ui.screens.tools.HolidayAgendaPolicy
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bookverse.contacts.data.model.CalendarEvent
import com.bookverse.contacts.data.model.PublicHoliday
import com.bookverse.contacts.domain.holidays.CalendarEventSource
import com.bookverse.contacts.domain.holidays.CalendarSource
import com.bookverse.contacts.domain.holidays.CalendarSourcePolicy
import com.bookverse.contacts.domain.holidays.CalendarSyncPolicy
import com.bookverse.contacts.domain.holidays.HolidayPreferences
import com.bookverse.contacts.domain.holidays.HolidaySource
import com.bookverse.contacts.domain.holidays.HolidaySourceException
import com.bookverse.contacts.settings.Country
import com.bookverse.contacts.ui.state.HolidaysUiError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.YearMonth
import java.time.ZoneId

data class HolidaysUiState(
    val selectedCountry: Country?,
    val selectedMonth: YearMonth,
    val holidays: List<PublicHoliday> = emptyList(),
    val calendarSources: List<CalendarSource> = emptyList(),
    val selectedCalendarIds: Set<Long> = emptySet(),
    val calendarEvents: List<CalendarEvent> = emptyList(),
    val isNetworkDisclosureAccepted: Boolean = false,
    val isLoadingHolidays: Boolean = false,
    val isLoadingCalendarSources: Boolean = false,
    val isLoadingCalendarEvents: Boolean = false,
    val holidaysError: HolidaysUiError? = null,
    val calendarError: Boolean = false,
    val isSyncingCalendars: Boolean = false,
    val showSyncSettingsHint: Boolean = false,
)

class HolidaysViewModel(
    private val holidaySource: HolidaySource,
    private val calendarEventSource: CalendarEventSource,
    private val holidayPreferences: HolidayPreferences,
    initialCountry: Country?,
    initialMonth: YearMonth,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        HolidaysUiState(
            selectedCountry = initialCountry,
            selectedMonth = initialMonth,
            selectedCalendarIds = holidayPreferences.loadSelectedCalendarIds(),
            isNetworkDisclosureAccepted = holidayPreferences.isNetworkDisclosureAccepted(),
        ),
    )
    val uiState: StateFlow<HolidaysUiState> = _uiState.asStateFlow()

    private var holidayLoadJob: Job? = null
    private var calendarLoadJob: Job? = null
    private var calendarSourcesJob: Job? = null
    private var syncIndicatorJob: Job? = null
    private var calendarChangesJob: Job? = null
    private var hasInitialLoad = false
    private var syncHintShown = false

    fun performInitialLoad() {
        if (hasInitialLoad || !_uiState.value.isNetworkDisclosureAccepted) return
        hasInitialLoad = true
        loadHolidays()
    }

    fun acceptNetworkDisclosure() {
        holidayPreferences.setNetworkDisclosureAccepted(true)
        _uiState.update { it.copy(isNetworkDisclosureAccepted = true) }
        performInitialLoad()
    }

    fun selectCountry(country: Country?) {
        if (_uiState.value.selectedCountry?.countryCode == country?.countryCode) return
        _uiState.update { it.copy(selectedCountry = country, holidays = emptyList()) }
        loadHolidays()
    }

    fun selectMonth(month: YearMonth) {
        val previous = _uiState.value.selectedMonth
        if (previous == month) return
        val yearChanged = previous.year != month.year
        _uiState.update {
            it.copy(selectedMonth = month, holidays = if (yearChanged) emptyList() else it.holidays)
        }
        if (yearChanged) loadHolidays()
        loadCalendarEvents()
    }

    fun selectYear(year: Int) {
        selectMonth(_uiState.value.selectedMonth.withYear(year))
    }

    fun previousMonth() = selectMonth(_uiState.value.selectedMonth.minusMonths(1))

    fun nextMonth() = selectMonth(_uiState.value.selectedMonth.plusMonths(1))

    fun goToToday() = selectMonth(YearMonth.now())

    fun retryHolidays() = loadHolidays()

    fun clearHolidaysError() {
        _uiState.update { it.copy(holidaysError = null) }
    }

    fun refreshCalendarSources() = loadCalendarSources(showLoading = true)

    private fun loadCalendarSources(showLoading: Boolean) {
        if (showLoading) {
            _uiState.update { it.copy(isLoadingCalendarSources = true, calendarError = false) }
        }
        calendarSourcesJob?.cancel()
        calendarSourcesJob = viewModelScope.launch {
            try {
                val calendars = calendarEventSource.getCalendars()
                val sources = CalendarSourcePolicy.canonical(calendars)
                val savedIds = migrateLegacyAccounts(sources) ?: _uiState.value.selectedCalendarIds
                val selectedIds = CalendarSourcePolicy.resolveSelection(calendars, sources, savedIds)
                if (selectedIds != _uiState.value.selectedCalendarIds) {
                    holidayPreferences.saveSelectedCalendarIds(selectedIds)
                }
                _uiState.update {
                    it.copy(
                        calendarSources = sources,
                        selectedCalendarIds = selectedIds,
                        isLoadingCalendarSources = false,
                    )
                }
                loadCalendarEvents()
                observeCalendarChanges()
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(isLoadingCalendarSources = false, calendarError = showLoading || it.calendarError)
                }
            }
        }
    }

    fun applyCalendarSelection(calendarIds: Set<Long>) {
        _uiState.update { it.copy(selectedCalendarIds = calendarIds, calendarError = false) }
        holidayPreferences.saveSelectedCalendarIds(calendarIds)
        loadCalendarEvents()
    }

    fun refreshCalendarEvents() = loadCalendarEvents()

    fun syncCalendars() {
        val state = _uiState.value
        loadCalendarSources(showLoading = false)
        val accounts = CalendarSyncPolicy.accountsToSync(state.calendarSources, state.selectedCalendarIds)
        if (accounts.isEmpty()) return
        val requested = try {
            calendarEventSource.requestSync(accounts)
        } catch (_: Exception) {
            false
        }
        if (!requested) return
        _uiState.update { it.copy(isSyncingCalendars = true, showSyncSettingsHint = false) }
        syncIndicatorJob?.cancel()
        syncIndicatorJob = viewModelScope.launch {
            delay(SYNC_INDICATOR_TIMEOUT_MS)
            loadCalendarSources(showLoading = false)
            _uiState.update { it.copy(isSyncingCalendars = false, showSyncSettingsHint = !syncHintShown) }
            syncHintShown = true
        }
    }

    fun dismissSyncSettingsHint() {
        _uiState.update { it.copy(showSyncSettingsHint = false) }
    }

    @OptIn(FlowPreview::class)
    private fun observeCalendarChanges() {
        if (calendarChangesJob != null) return
        calendarChangesJob = viewModelScope.launch {
            try {
                calendarEventSource.changes()
                    .debounce(CALENDAR_CHANGE_DEBOUNCE_MS)
                    .collect {
                        syncIndicatorJob?.cancel()
                        _uiState.update { it.copy(isSyncingCalendars = false) }
                        loadCalendarSources(showLoading = false)
                    }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                calendarChangesJob = null
            }
        }
    }

    private fun migrateLegacyAccounts(sources: List<CalendarSource>): Set<Long>? {
        if (_uiState.value.selectedCalendarIds.isNotEmpty()) return null
        val legacyAccounts = holidayPreferences.loadLegacySelectedAccounts()
        if (legacyAccounts.isEmpty()) return null
        val migrated = sources
            .filter { it.accountName in legacyAccounts }
            .mapTo(mutableSetOf(), CalendarSource::id)
        holidayPreferences.saveSelectedCalendarIds(migrated)
        holidayPreferences.clearLegacySelectedAccounts()
        return migrated
    }

    private fun loadHolidays() {
        val state = _uiState.value
        if (!state.isNetworkDisclosureAccepted) return
        val country = state.selectedCountry ?: return
        val year = state.selectedMonth.year

        holidayLoadJob?.cancel()
        holidayLoadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingHolidays = true, holidaysError = null) }
            if (!holidaySource.hasInternetConnection()) {
                val cached = holidaySource.cachedHolidays(year, country.countryCode)
                _uiState.update {
                    it.copy(
                        holidays = cached?.sortedBy(PublicHoliday::date) ?: it.holidays,
                        isLoadingHolidays = false,
                        holidaysError = HolidaysUiError.NoInternet.takeIf { cached == null },
                    )
                }
                return@launch
            }

            try {
                holidaySource.getHolidays(year, country.countryCode)
                    .onSuccess { holidays ->
                        _uiState.update {
                            it.copy(
                                holidays = holidays.sortedBy(PublicHoliday::date),
                                isLoadingHolidays = false,
                            )
                        }
                    }
                    .onFailure { throwable ->
                        _uiState.update {
                            it.copy(
                                isLoadingHolidays = false,
                                holidaysError = mapErrorToUi(throwable),
                            )
                        }
                    }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                _uiState.update {
                    it.copy(
                        isLoadingHolidays = false,
                        holidaysError = mapErrorToUi(error),
                    )
                }
            }
        }
    }

    private fun loadCalendarEvents() {
        val state = _uiState.value
        val selectedIds = state.selectedCalendarIds
        if (selectedIds.isEmpty()) {
            calendarLoadJob?.cancel()
            _uiState.update {
                it.copy(calendarEvents = emptyList(), isLoadingCalendarEvents = false)
            }
            return
        }

        val zone = ZoneId.systemDefault()
        val startDate = state.selectedMonth.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val endDate = state.selectedMonth.plusMonths(1)
            .atDay(1)
            .atStartOfDay(zone)
            .toInstant()
            .toEpochMilli() - 1L

        calendarLoadJob?.cancel()
        calendarLoadJob = viewModelScope.launch {
            _uiState.update {
                it.copy(isLoadingCalendarEvents = true, calendarError = false)
            }
            try {
                val events = calendarEventSource.getCalendarEvents(selectedIds, startDate, endDate)
                _uiState.update {
                    it.copy(
                        calendarEvents = events
                            .filter { event -> HolidayAgendaPolicy.occursInMonth(event, state.selectedMonth) }
                            .sortedBy(CalendarEvent::startDate),
                        isLoadingCalendarEvents = false,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(isLoadingCalendarEvents = false, calendarError = true)
                }
            }
        }
    }

    private fun mapErrorToUi(throwable: Throwable): HolidaysUiError = when (throwable) {
        is HolidaySourceException.ClientError -> HolidaysUiError.Client(throwable.code)
        is HolidaySourceException.ServerError -> HolidaysUiError.Server(throwable.code)
        is HolidaySourceException.Unknown -> HolidaysUiError.Unknown(throwable.message)
        else -> HolidaysUiError.Unknown(throwable.message)
    }
}

private const val SYNC_INDICATOR_TIMEOUT_MS = 15_000L
private const val CALENDAR_CHANGE_DEBOUNCE_MS = 500L

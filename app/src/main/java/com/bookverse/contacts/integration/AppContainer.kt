package com.bookverse.contacts.integration

import android.app.Activity
import android.content.Context
import com.bookverse.contacts.BuildConfig
import com.bookverse.contacts.data.backup.AppBackupManager
import com.bookverse.contacts.data.contacts.ContactRecycleBin
import com.bookverse.contacts.data.db.AppDatabase
import com.bookverse.contacts.data.repository.BlockedNumbersStore
import com.bookverse.contacts.data.repository.CalendarRepository
import com.bookverse.contacts.data.repository.ContactCacheRepository
import com.bookverse.contacts.data.repository.ContactRecycleBinRepository
import com.bookverse.contacts.data.repository.ContactRepository
import com.bookverse.contacts.data.repository.DataStoreGameStatsRepository
import com.bookverse.contacts.data.repository.HolidaysRepository
import com.bookverse.contacts.data.repository.RepositoryBlockedNumbersGateway
import com.bookverse.contacts.data.repository.ScreenedCallsRepository
import com.bookverse.contacts.data.sim.SimContactDirectory
import com.bookverse.contacts.data.sim.SimPhonebooks
import com.bookverse.contacts.domain.contacts.BlockedNumberMatchPolicy
import com.bookverse.contacts.domain.telemetry.FunnelTelemetry
import com.bookverse.contacts.domain.holidays.CalendarEventSource
import com.bookverse.contacts.domain.holidays.HolidayPreferences
import com.bookverse.contacts.domain.holidays.HolidaySource
import com.bookverse.contacts.service.CallRepository
import com.bookverse.contacts.service.DefaultCallRepository
import com.bookverse.contacts.service.MissedCallContactLookup
import com.bookverse.contacts.service.ScreenedCallRecorder
import com.bookverse.contacts.settings.AppSettingsStore
import com.bookverse.contacts.settings.CallPreferences
import com.bookverse.contacts.settings.Countries
import com.bookverse.contacts.settings.DataStoreAppSettingsStore
import com.bookverse.contacts.utils.ConnectivityChecker
import java.time.YearMonth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

interface IntegrityProvider {
    suspend fun initialize()
}

interface ReviewPromptLauncher {
    suspend fun launch(activity: Activity): Boolean
}

class AppContainer(
    context: Context,
    val telemetry: Telemetry,
    val integrityProvider: IntegrityProvider,
    val reviewPromptLauncher: ReviewPromptLauncher,
) {
    private val appContext = context.applicationContext
    private val application = appContext as android.app.Application

    val callRepository: CallRepository = DefaultCallRepository
    val settingsStore: AppSettingsStore = DataStoreAppSettingsStore
    private val simPhonebook by lazy { SimPhonebooks.create(appContext) }
    val simContactDirectory by lazy { SimContactDirectory(simPhonebook) }
    val contactRepository: ContactRepository by lazy { ContactRepository(appContext, simContactDirectory) }
    val contactRecycleBin: ContactRecycleBin by lazy {
        ContactRecycleBinRepository(appContext, contactRepository)
    }
    val callContactLookupFactory: CallContactLookupFactory by lazy {
        CallContactLookupFactory(contactRepository)
    }
    val missedCallContactLookup: MissedCallContactLookup by lazy {
        RepositoryMissedCallContactLookup(contactRepository)
    }
    private val screenedCallsRepository by lazy {
        ScreenedCallsRepository { AppDatabase.getInstance(appContext).screenedCallDao() }
    }
    val screenedCallRecorder by lazy {
        ScreenedCallRecorder(
            store = screenedCallsRepository,
            processScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        )
    }
    val holidaySource: HolidaySource by lazy {
        RepositoryHolidaySource(
            repository = HolidaysRepository(),
            connectivityChecker = ConnectivityChecker(appContext),
        )
    }
    val calendarEventSource: CalendarEventSource by lazy { CalendarRepository(appContext) }
    val gameStatsRepository by lazy { DataStoreGameStatsRepository.create(appContext) }
    val appBackupManager by lazy {
        AppBackupManager(appContext, gameStatsRepository, BuildConfig.VERSION_NAME, contactRepository)
    }
    val holidayPreferences: HolidayPreferences by lazy {
        SharedPreferencesHolidayPreferences(appContext)
    }
    val funnelTelemetry: FunnelTelemetry by lazy { FunnelTelemetry(telemetry) }

    val appSettingsViewModelFactory by lazy {
        AppSettingsViewModelFactory(settingsStore)
    }
    val blockedNumbersStore: BlockedNumbersStore by lazy {
        BlockedNumbersStore(
            gateway = RepositoryBlockedNumbersGateway(contactRepository, ContactCacheRepository(appContext)),
            onBlocked = { numbers ->
                CallPreferences.removeAllowedNumbers(appContext) { allowed ->
                    numbers.any { BlockedNumberMatchPolicy.isSameSubscriber(allowed, it) }
                }
            },
        )
    }
    val contactsViewModelFactory by lazy {
        ContactsViewModelFactory(
            application,
            contactRepository,
            contactRecycleBin,
            funnelTelemetry,
            blockedNumbersStore,
            simContactDirectory,
        )
    }
    val blockedNumbersViewModelFactory by lazy {
        BlockedNumbersViewModelFactory(application, blockedNumbersStore)
    }
    val contactImportViewModelFactory by lazy {
        ContactImportViewModelFactory(application, contactRepository)
    }
    val callHistoryViewModelFactory by lazy {
        CallHistoryViewModelFactory(application, contactRepository, simContactDirectory, screenedCallsRepository)
    }
    val contactRecycleBinViewModelFactory by lazy {
        ContactRecycleBinViewModelFactory(contactRecycleBin)
    }
    val simContactsViewModelFactory by lazy {
        SimContactsViewModelFactory(simPhonebook, contactRepository)
    }
    val contactTagViewModelFactory by lazy {
        ContactTagViewModelFactory(appContext)
    }
    val duplicateContactsViewModelFactory by lazy {
        DuplicateContactsViewModelFactory(appContext)
    }
    val qrHistoryViewModelFactory by lazy {
        QRHistoryViewModelFactory(appContext)
    }
    val holidaysViewModelFactory by lazy {
        HolidaysViewModelFactory(
            holidaySource = holidaySource,
            calendarEventSource = calendarEventSource,
            holidayPreferences = holidayPreferences,
            initialCountry = Countries.getDefaultCountry(appContext),
            initialMonth = YearMonth.now(),
        )
    }
    val snakeViewModelFactory by lazy {
        SnakeViewModelFactory(gameStatsRepository)
    }
    val breakoutViewModelFactory by lazy {
        BreakoutViewModelFactory(gameStatsRepository)
    }
}

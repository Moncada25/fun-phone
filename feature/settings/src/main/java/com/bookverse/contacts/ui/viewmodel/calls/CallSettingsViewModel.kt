package com.bookverse.contacts.ui.viewmodel.calls

import android.net.Uri
import com.bookverse.contacts.domain.call.CallBackgroundChoice
import com.bookverse.contacts.domain.call.CallRingtoneSettings
import com.bookverse.contacts.domain.call.ContactRingtone
import com.bookverse.contacts.domain.call.IncludedRingtone
import com.bookverse.contacts.domain.call.PlaylistRingtone
import com.bookverse.contacts.domain.call.RingtonePlaylistPolicy
import com.bookverse.contacts.settings.GlobalCallBackgroundStore
import com.bookverse.contacts.settings.OwnRingtoneStore
import android.app.Application
import android.hardware.Sensor
import android.hardware.SensorManager
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.bookverse.contacts.data.repository.ProfilePhoneNumbers
import com.bookverse.contacts.domain.call.CallScreeningOption
import com.bookverse.contacts.domain.call.CallScreeningSchedule
import com.bookverse.contacts.domain.call.CallScreeningSettings
import com.bookverse.contacts.domain.call.SimAccount
import com.bookverse.contacts.domain.call.SimPreference
import com.bookverse.contacts.domain.call.SimSelectionPolicy
import com.bookverse.contacts.service.CallScreeningRole
import com.bookverse.contacts.service.PhoneAccountDirectory
import com.bookverse.contacts.settings.CallPreferences
import com.bookverse.contacts.settings.Countries
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Immutable
data class CallSettingsUiState(
    val simAccounts: List<SimAccount> = emptyList(),
    val simPreference: SimPreference = SimPreference.AskEveryTime,
    val screeningSettings: CallScreeningSettings = CallScreeningSettings(),
    val screeningRoleActive: Boolean = false,
    val screeningRoleAvailable: Boolean = false,
    val hasProfileNumber: Boolean = false,
    val quickReplies: List<String>? = null,
    val callBackground: CallBackgroundChoice = CallBackgroundChoice.None,
    val callRingtone: CallRingtoneSettings = CallRingtoneSettings(),
    val addingRingtones: Boolean = false,
    val homeCallingCode: String? = null,
    val flipToSilence: Boolean = false,
    val flipToSilenceAvailable: Boolean = false,
) {
    val hasMultipleSims: Boolean
        get() = simAccounts.size > 1

    val effectiveSimPreference: SimPreference
        get() = SimSelectionPolicy.effectivePreference(simAccounts, simPreference)
}

enum class AddRingtonesResult { ADDED, SOME_INVALID, LIMIT_REACHED }

class CallSettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(CallSettingsUiState())
    val uiState: StateFlow<CallSettingsUiState> = _uiState.asStateFlow()
    private val callBackgroundStore = GlobalCallBackgroundStore(application)
    private val ownRingtoneStore = OwnRingtoneStore(application)

    init {
        viewModelScope.launch {
            CallPreferences.simPreference(application).collect { preference ->
                _uiState.update { it.copy(simPreference = preference) }
            }
        }
        viewModelScope.launch {
            CallPreferences.screeningSettings(application).collect { settings ->
                _uiState.update { it.copy(screeningSettings = settings) }
            }
        }
        viewModelScope.launch {
            CallPreferences.quickReplies(application).collect { replies ->
                _uiState.update { it.copy(quickReplies = replies) }
            }
        }
        viewModelScope.launch {
            CallPreferences.callBackground(application).collect { choice ->
                _uiState.update { it.copy(callBackground = choice) }
            }
        }
        viewModelScope.launch {
            CallPreferences.callRingtoneSettings(application).collect { settings ->
                _uiState.update { it.copy(callRingtone = settings) }
            }
        }
        viewModelScope.launch {
            CallPreferences.flipToSilence(application).collect { enabled ->
                _uiState.update { it.copy(flipToSilence = enabled) }
            }
        }
        refreshDeviceState()
    }

    fun addBlockedPrefix(prefix: String) {
        viewModelScope.launch { CallPreferences.addBlockedPrefix(getApplication(), prefix) }
    }

    fun removeBlockedPrefix(prefix: String) {
        viewModelScope.launch { CallPreferences.removeBlockedPrefix(getApplication(), prefix) }
    }

    fun removeAllowedNumber(number: String) {
        viewModelScope.launch { CallPreferences.removeAllowedNumbers(getApplication()) { it == number } }
    }

    fun setScreeningSchedule(schedule: CallScreeningSchedule) {
        viewModelScope.launch { CallPreferences.setScreeningSchedule(getApplication(), schedule) }
    }

    fun setFlipToSilence(enabled: Boolean) {
        viewModelScope.launch { CallPreferences.setFlipToSilence(getApplication(), enabled) }
    }

    fun setCallRingtone(ringtone: ContactRingtone) {
        viewModelScope.launch { CallPreferences.setCallRingtone(getApplication(), ringtone) }
    }

    fun setRandomRingtone() {
        viewModelScope.launch { CallPreferences.setRandomRingtone(getApplication()) }
    }

    fun setIncludedRingtone(ringtone: IncludedRingtone, playable: Boolean) {
        viewModelScope.launch { CallPreferences.setIncludedRingtone(getApplication(), ringtone, playable) }
    }

    fun addOwnRingtones(sources: List<Uri>, fallbackName: String, onResult: (AddRingtonesResult) -> Unit) {
        if (sources.isEmpty() || _uiState.value.addingRingtones) return
        _uiState.update { it.copy(addingRingtones = true) }
        viewModelScope.launch {
            val result = try {
                storeOwnRingtones(sources, fallbackName)
            } finally {
                _uiState.update { it.copy(addingRingtones = false) }
            }
            onResult(result)
        }
    }

    private suspend fun storeOwnRingtones(sources: List<Uri>, fallbackName: String): AddRingtonesResult {
        val context = getApplication<Application>()
        val own = CallPreferences.callRingtoneSettings(context).first().playlist.own
        ownRingtoneStore.removeAllExcept(own)
        val accepted = sources.take(RingtonePlaylistPolicy.remainingSlots(own))
        val added = accepted.count { source ->
            val ringtone = ownRingtoneStore.add(source, fallbackName)
            if (ringtone != null) CallPreferences.addOwnRingtone(context, ringtone)
            ringtone != null
        }
        return when {
            added < accepted.size -> AddRingtonesResult.SOME_INVALID
            accepted.size < sources.size -> AddRingtonesResult.LIMIT_REACHED
            else -> AddRingtonesResult.ADDED
        }
    }

    fun removeOwnRingtone(ringtone: PlaylistRingtone.Own) {
        viewModelScope.launch {
            CallPreferences.removeOwnRingtone(getApplication(), ringtone)
            ownRingtoneStore.remove(ringtone)
        }
    }

    fun setQuickReplies(replies: List<String>?) {
        viewModelScope.launch { CallPreferences.setQuickReplies(getApplication(), replies) }
    }

    fun setCallBackground(choice: CallBackgroundChoice) {
        viewModelScope.launch { CallPreferences.setCallBackground(getApplication(), choice) }
    }

    fun setCallBackgroundImage(source: Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val stored = callBackgroundStore.replace(source)
            if (stored) CallPreferences.setCallBackground(getApplication(), CallBackgroundChoice.CustomImage)
            onResult(stored)
        }
    }

    fun refreshDeviceState() {
        viewModelScope.launch {
            val context = getApplication<Application>()
            val accounts = withContext(Dispatchers.IO) {
                PhoneAccountDirectory.callCapableAccounts(context)
            }
            val hasProfileNumber = withContext(Dispatchers.IO) {
                ProfilePhoneNumbers.read(context).isNotEmpty()
            }
            val homeCallingCode = withContext(Dispatchers.IO) { Countries.getDefaultCountry(context)?.code }
            val hasMotionSensor = context.getSystemService(SensorManager::class.java)
                ?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null
            val roleActive = CallScreeningRole.isActive(context)
            val roleAvailable = CallScreeningRole.isRoleAvailable(context)
            _uiState.update {
                it.copy(
                    simAccounts = accounts,
                    screeningRoleActive = roleActive,
                    screeningRoleAvailable = roleAvailable,
                    hasProfileNumber = hasProfileNumber,
                    homeCallingCode = homeCallingCode,
                    flipToSilenceAvailable = hasMotionSensor,
                )
            }
        }
    }

    fun setSimPreference(preference: SimPreference) {
        viewModelScope.launch { CallPreferences.setSimPreference(getApplication(), preference) }
    }

    fun setScreeningOption(option: CallScreeningOption, enabled: Boolean) {
        viewModelScope.launch { CallPreferences.setScreeningOption(getApplication(), option, enabled) }
    }

    companion object {
        fun provideFactory(application: Application): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    CallSettingsViewModel(application) as T
            }
    }
}

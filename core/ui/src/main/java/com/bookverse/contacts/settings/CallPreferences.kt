package com.bookverse.contacts.settings

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.bookverse.contacts.domain.call.AllowedNumbersPolicy
import com.bookverse.contacts.domain.call.CallBackgroundChoice
import com.bookverse.contacts.domain.call.CallRingtone
import com.bookverse.contacts.domain.call.CallRingtoneSettings
import com.bookverse.contacts.domain.call.CallPrefixPolicy
import com.bookverse.contacts.domain.call.CallScreeningOption
import com.bookverse.contacts.domain.call.CallScreeningSchedule
import com.bookverse.contacts.domain.call.CallScreeningSchedulePolicy
import com.bookverse.contacts.domain.call.CallScreeningSettings
import com.bookverse.contacts.domain.call.ContactRingtone
import com.bookverse.contacts.domain.call.IncludedRingtone
import com.bookverse.contacts.domain.call.PlaylistRingtone
import com.bookverse.contacts.domain.call.QuickReplyPolicy
import com.bookverse.contacts.domain.call.RingtonePlaylist
import com.bookverse.contacts.domain.call.RingtonePlaylistPolicy
import com.bookverse.contacts.domain.call.SimPreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

object CallPreferences {
    private val simAccountKey = stringPreferencesKey("call_sim_account")
    private val blockListedKey = booleanPreferencesKey("call_screening_blocked_list")
    private val blockHiddenKey = booleanPreferencesKey("call_screening_hidden_numbers")
    private val blockNotInContactsKey = booleanPreferencesKey("call_screening_not_in_contacts")
    private val blockFailedVerificationKey = booleanPreferencesKey("call_screening_failed_verification")
    private val blockNeighborNumbersKey = booleanPreferencesKey("call_screening_neighbor_numbers")
    private val silenceNotInContactsKey = booleanPreferencesKey("call_screening_silence_not_in_contacts")
    private val allowRecentlyDialedKey = booleanPreferencesKey("call_screening_allow_recently_dialed")
    private val allowRepeatedCallsKey = booleanPreferencesKey("call_screening_allow_repeated_calls")

    private val blockPrefixesKey = booleanPreferencesKey("call_screening_prefixes_enabled")
    private val prefixesKey = stringSetPreferencesKey("call_screening_prefixes")
    private val scheduleEnabledKey = booleanPreferencesKey("call_screening_schedule_enabled")
    private val scheduleWindowsKey = stringPreferencesKey("call_screening_schedule_windows")
    private val allowedNumbersKey = stringSetPreferencesKey("call_screening_allowed_numbers")
    private val flipToSilenceKey = booleanPreferencesKey("call_flip_to_silence")

    private val quickRepliesKey = stringPreferencesKey("reject_quick_replies")
    private val callBackgroundKey = stringPreferencesKey("call_background")
    private val callRingtoneKey = stringPreferencesKey("call_ringtone")
    private val randomRingtoneKey = booleanPreferencesKey("call_ringtone_random")
    private val includedRingtonesKey = stringSetPreferencesKey("call_ringtone_included")
    private val ownRingtonesKey = stringPreferencesKey("call_ringtone_own")
    private val lastRingtoneKey = stringPreferencesKey("call_ringtone_last")

    fun quickReplies(context: Context): Flow<List<String>?> =
        AppDataStore.getDataStore(context.applicationContext).data
            .map { prefs -> QuickReplyPolicy.decode(prefs[quickRepliesKey]) }
            .distinctUntilChanged()

    suspend fun setQuickReplies(context: Context, replies: List<String>?) {
        AppDataStore.getDataStore(context.applicationContext).edit { prefs ->
            if (replies == null) {
                prefs.remove(quickRepliesKey)
            } else {
                prefs[quickRepliesKey] = QuickReplyPolicy.encode(replies)
            }
        }
    }

    fun callBackground(context: Context): Flow<CallBackgroundChoice> =
        AppDataStore.getDataStore(context.applicationContext).data
            .map { prefs -> CallBackgroundChoice.fromStoredValue(prefs[callBackgroundKey]) }
            .distinctUntilChanged()

    suspend fun setCallBackground(context: Context, choice: CallBackgroundChoice) {
        AppDataStore.getDataStore(context.applicationContext).edit { prefs ->
            val stored = choice.toStoredValue()
            if (stored == null) prefs.remove(callBackgroundKey) else prefs[callBackgroundKey] = stored
        }
    }

    fun callRingtoneSettings(context: Context): Flow<CallRingtoneSettings> =
        AppDataStore.getDataStore(context.applicationContext).data
            .map(::callRingtoneSettingsFrom)
            .distinctUntilChanged()

    suspend fun ringtoneForCall(context: Context, contactRingtone: ContactRingtone): CallRingtone {
        val prefs = AppDataStore.getDataStore(context.applicationContext).data.first()
        return RingtonePlaylistPolicy.forCall(callRingtoneSettingsFrom(prefs), contactRingtone, prefs[lastRingtoneKey])
    }

    suspend fun setLastRandomRingtone(context: Context, ringtone: PlaylistRingtone) {
        AppDataStore.getDataStore(context.applicationContext).edit { it[lastRingtoneKey] = ringtone.key }
    }

    suspend fun setCallRingtone(context: Context, ringtone: ContactRingtone) {
        AppDataStore.getDataStore(context.applicationContext).edit { prefs -> applyCallRingtone(prefs, ringtone) }
    }

    suspend fun setRandomRingtone(context: Context) {
        AppDataStore.getDataStore(context.applicationContext).edit(::applyRandomRingtone)
    }

    suspend fun setIncludedRingtone(context: Context, ringtone: IncludedRingtone, playable: Boolean) {
        AppDataStore.getDataStore(context.applicationContext).edit { prefs ->
            applyIncludedRingtone(prefs, ringtone, playable)
        }
    }

    suspend fun addOwnRingtone(context: Context, ringtone: PlaylistRingtone.Own) {
        AppDataStore.getDataStore(context.applicationContext).edit { prefs ->
            val own = RingtonePlaylistPolicy.decodeOwn(prefs[ownRingtonesKey])
            prefs[ownRingtonesKey] = RingtonePlaylistPolicy.encodeOwn(own + ringtone)
        }
    }

    suspend fun removeOwnRingtone(context: Context, ringtone: PlaylistRingtone.Own) {
        AppDataStore.getDataStore(context.applicationContext).edit { prefs ->
            val own = RingtonePlaylistPolicy.decodeOwn(prefs[ownRingtonesKey])
            prefs[ownRingtonesKey] = RingtonePlaylistPolicy.encodeOwn(own.filter { it.id != ringtone.id })
        }
    }

    internal fun applyCallRingtone(prefs: MutablePreferences, ringtone: ContactRingtone) {
        prefs[randomRingtoneKey] = false
        val stored = ringtone.toStoredValue()
        if (stored == null) prefs.remove(callRingtoneKey) else prefs[callRingtoneKey] = stored
    }

    internal fun applyRandomRingtone(prefs: MutablePreferences) {
        prefs[randomRingtoneKey] = true
    }

    internal fun applyIncludedRingtone(prefs: MutablePreferences, ringtone: IncludedRingtone, playable: Boolean) {
        val included = RingtonePlaylistPolicy.decodeIncluded(prefs[includedRingtonesKey])
        prefs[includedRingtonesKey] =
            RingtonePlaylistPolicy.encodeIncluded(if (playable) included + ringtone else included - ringtone)
    }

    internal fun callRingtoneSettingsFrom(prefs: Preferences) = CallRingtoneSettings(
        random = prefs[randomRingtoneKey] ?: false,
        fixed = ContactRingtone.fromStoredValue(prefs[callRingtoneKey]),
        playlist = RingtonePlaylist(
            included = RingtonePlaylistPolicy.decodeIncluded(prefs[includedRingtonesKey]),
            own = RingtonePlaylistPolicy.decodeOwn(prefs[ownRingtonesKey]),
        ),
    )

    fun simPreference(context: Context): Flow<SimPreference> =
        AppDataStore.getDataStore(context.applicationContext).data
            .map { prefs -> SimPreference.fromStoredValue(prefs[simAccountKey]) }
            .distinctUntilChanged()

    suspend fun currentSimPreference(context: Context): SimPreference = simPreference(context).first()

    suspend fun setSimPreference(context: Context, preference: SimPreference) {
        AppDataStore.getDataStore(context.applicationContext).edit { prefs ->
            val stored = preference.toStoredValue()
            if (stored == null) prefs.remove(simAccountKey) else prefs[simAccountKey] = stored
        }
    }

    fun screeningSettings(context: Context): Flow<CallScreeningSettings> =
        AppDataStore.getDataStore(context.applicationContext).data
            .map(::screeningSettingsFrom)
            .distinctUntilChanged()

    suspend fun currentScreeningSettings(context: Context): CallScreeningSettings =
        screeningSettings(context).first()

    suspend fun setScreeningOption(context: Context, option: CallScreeningOption, enabled: Boolean) {
        AppDataStore.getDataStore(context.applicationContext).edit { prefs ->
            applyScreeningOption(prefs, option, enabled)
        }
    }

    suspend fun addBlockedPrefix(context: Context, prefix: String) {
        AppDataStore.getDataStore(context.applicationContext).edit { prefs -> applyAddPrefix(prefs, prefix) }
    }

    suspend fun removeBlockedPrefix(context: Context, prefix: String) {
        AppDataStore.getDataStore(context.applicationContext).edit { prefs ->
            prefs[prefixesKey] = CallPrefixPolicy.decode(prefs[prefixesKey]).toSet() - prefix
        }
    }

    suspend fun setScreeningSchedule(context: Context, schedule: CallScreeningSchedule) {
        AppDataStore.getDataStore(context.applicationContext).edit { prefs -> applySchedule(prefs, schedule) }
    }

    fun allowedNumbers(context: Context): Flow<List<String>> =
        AppDataStore.getDataStore(context.applicationContext).data
            .map { prefs -> AllowedNumbersPolicy.decode(prefs[allowedNumbersKey]) }
            .distinctUntilChanged()

    suspend fun addAllowedNumber(context: Context, number: String): Boolean {
        var added = false
        AppDataStore.getDataStore(context.applicationContext).edit { prefs -> added = applyAllowNumber(prefs, number) }
        return added
    }

    suspend fun removeAllowedNumbers(context: Context, matches: (String) -> Boolean) {
        AppDataStore.getDataStore(context.applicationContext).edit { prefs ->
            applyRemoveAllowedNumbers(prefs, matches)
        }
    }

    fun flipToSilence(context: Context): Flow<Boolean> =
        AppDataStore.getDataStore(context.applicationContext).data
            .map { prefs -> prefs[flipToSilenceKey] ?: false }
            .distinctUntilChanged()

    suspend fun setFlipToSilence(context: Context, enabled: Boolean) {
        AppDataStore.getDataStore(context.applicationContext).edit { it[flipToSilenceKey] = enabled }
    }

    internal fun applyAddPrefix(prefs: MutablePreferences, prefix: String) {
        val normalized = CallPrefixPolicy.normalize(prefix) ?: return
        val current = CallPrefixPolicy.decode(prefs[prefixesKey])
        if (current.size >= CallPrefixPolicy.MAX_PREFIXES) return
        if (current.isEmpty()) prefs[blockPrefixesKey] = true
        prefs[prefixesKey] = current.toSet() + normalized
    }

    internal fun applyAllowNumber(prefs: MutablePreferences, number: String): Boolean {
        val normalized = AllowedNumbersPolicy.normalize(number) ?: return false
        val current = AllowedNumbersPolicy.decode(prefs[allowedNumbersKey])
        if (normalized in current) return true
        if (current.size >= AllowedNumbersPolicy.MAX_NUMBERS) return false
        prefs[allowedNumbersKey] = current.toSet() + normalized
        return true
    }

    internal fun applyRemoveAllowedNumbers(prefs: MutablePreferences, matches: (String) -> Boolean) {
        prefs[allowedNumbersKey] = AllowedNumbersPolicy.decode(prefs[allowedNumbersKey]).filterNot(matches).toSet()
    }

    internal fun applySchedule(prefs: MutablePreferences, schedule: CallScreeningSchedule) {
        prefs[scheduleEnabledKey] = schedule.enabled
        prefs[scheduleWindowsKey] = CallScreeningSchedulePolicy.encode(schedule)
    }

    internal fun applyScreeningOption(prefs: MutablePreferences, option: CallScreeningOption, enabled: Boolean) {
        prefs[keyFor(option)] = enabled
        if (option == CallScreeningOption.BLOCK_NOT_IN_CONTACTS && enabled) {
            if (prefs[allowRecentlyDialedKey] == null) prefs[allowRecentlyDialedKey] = true
            if (prefs[allowRepeatedCallsKey] == null) prefs[allowRepeatedCallsKey] = true
        }
    }

    private fun keyFor(option: CallScreeningOption): Preferences.Key<Boolean> = when (option) {
        CallScreeningOption.BLOCK_LISTED -> blockListedKey
        CallScreeningOption.BLOCK_HIDDEN -> blockHiddenKey
        CallScreeningOption.BLOCK_PREFIXES -> blockPrefixesKey
        CallScreeningOption.BLOCK_FAILED_VERIFICATION -> blockFailedVerificationKey
        CallScreeningOption.BLOCK_NEIGHBOR_NUMBERS -> blockNeighborNumbersKey
        CallScreeningOption.BLOCK_NOT_IN_CONTACTS -> blockNotInContactsKey
        CallScreeningOption.SILENCE_NOT_IN_CONTACTS -> silenceNotInContactsKey
        CallScreeningOption.ALLOW_RECENTLY_DIALED -> allowRecentlyDialedKey
        CallScreeningOption.ALLOW_REPEATED_CALLS -> allowRepeatedCallsKey
    }

    internal fun screeningSettingsFrom(prefs: Preferences) = CallScreeningSettings(
        blockListedNumbers = prefs[blockListedKey] ?: false,
        blockHiddenNumbers = prefs[blockHiddenKey] ?: false,
        blockNumbersNotInContacts = prefs[blockNotInContactsKey] ?: false,
        blockFailedVerification = prefs[blockFailedVerificationKey] ?: false,
        blockNeighborNumbers = prefs[blockNeighborNumbersKey] ?: false,
        silenceNumbersNotInContacts = prefs[silenceNotInContactsKey] ?: false,
        allowRecentlyDialed = prefs[allowRecentlyDialedKey] ?: false,
        allowRepeatedCalls = prefs[allowRepeatedCallsKey] ?: false,
        blockPrefixes = prefs[blockPrefixesKey] ?: false,
        blockedPrefixes = CallPrefixPolicy.decode(prefs[prefixesKey]),
        schedule = CallScreeningSchedule(
            enabled = prefs[scheduleEnabledKey] ?: false,
            windows = CallScreeningSchedulePolicy.decodeWindows(prefs[scheduleWindowsKey]),
        ),
        allowedNumbers = AllowedNumbersPolicy.decode(prefs[allowedNumbersKey]),
    )
}

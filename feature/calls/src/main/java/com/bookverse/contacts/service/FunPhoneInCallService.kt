package com.bookverse.contacts.service

import com.bookverse.contacts.navigation.AppEntryPoints
import android.annotation.SuppressLint
import android.app.KeyguardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.CallEndpoint
import android.telecom.DisconnectCause
import android.telecom.InCallService
import android.telecom.PhoneAccount
import android.telecom.PhoneAccountHandle
import androidx.annotation.RequiresApi
import androidx.core.os.BundleCompat
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.ContactPhone
import com.bookverse.contacts.data.model.RecentOperation
import com.bookverse.contacts.data.model.RecentType
import com.bookverse.contacts.data.repository.BlockedNumberLookup
import com.bookverse.contacts.data.repository.RecentOperationsRepository
import com.bookverse.contacts.diagnostics.DiagnosticEvent
import com.bookverse.contacts.diagnostics.DiagnosticLog
import com.bookverse.contacts.domain.call.AudioRoute
import com.bookverse.contacts.domain.call.CallRingtone
import com.bookverse.contacts.domain.call.CallScreeningVerdict
import com.bookverse.contacts.domain.call.CallState
import com.bookverse.contacts.domain.call.ContactRingtone
import com.bookverse.contacts.domain.call.IncomingCallDisplay
import com.bookverse.contacts.domain.call.PlaylistRingtone
import com.bookverse.contacts.domain.call.SimDecision
import com.bookverse.contacts.domain.call.SimPreference
import com.bookverse.contacts.domain.call.SimSelectionPolicy
import com.bookverse.contacts.domain.call.UiCall
import com.bookverse.contacts.settings.CallPreferences
import com.bookverse.contacts.utils.AppVisibility
import com.bookverse.contacts.utils.InCallNavigator
import com.bookverse.contacts.utils.PermissionUtils
import contacts.core.entities.PhoneEntity
import android.graphics.Bitmap
import com.bookverse.contacts.utils.ContactUtils
import java.io.ByteArrayOutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import androidx.core.graphics.scale
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel

class FunPhoneInCallService : InCallService(), CallEndpointSource {
    private var lastAudioState: CallAudioState? = null
    private val previousStates = mutableMapOf<String, Int>()
    private val incomingCallIds = mutableSetOf<String>()
    private val handledIncomingCallIds = mutableSetOf<String>()
    private val startedOutgoingCallIds = mutableSetOf<String>()
    private var openingCallScreenFor: String? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val callerHistory: CallerHistorySource by lazy { CallLogCallerHistory(this) }

    @Volatile
    private var availableEndpoints: List<CallEndpoint> = emptyList()

    override fun onAvailableCallEndpointsChanged(endpoints: List<CallEndpoint>) {
        availableEndpoints = endpoints
    }

    override fun getAvailableEndpointsSnapshot(): List<CallEndpoint> = availableEndpoints

    private val callback = object : Call.Callback() {
        @RequiresApi(Build.VERSION_CODES.R)
        override fun onStateChanged(call: Call, state: Int) {
            super.onStateChanged(call, state)
            val id = callId(call)
            val number = call.details.handle?.schemeSpecificPart ?: ""
            val prev = previousStates[id]
            if (prev == state) return
            previousStates[id] = state
            val existingCall = DefaultCallRepository.calls.value.firstOrNull { it.id == id }
            val currentAudioRoute = existingCall?.audioRoute ?: audioRouteFrom(lastAudioState)
            val currentAudioEndpoint = existingCall?.audioEndpoint
            val ui = UiCall(
                id = id,
                number = number,
                state = mapPlatformState(state),
                isMuted = lastAudioState?.isMuted ?: false,
                isOnHold = state == Call.STATE_HOLDING,
                connectTimeMillis = call.details.connectTimeMillis,
                audioRoute = currentAudioRoute,
                audioEndpoint = currentAudioEndpoint,
            ).withTelecomTraits(call)
            DefaultCallRepository.upsert(id, ui, call)
            when (state) {
                Call.STATE_SELECT_PHONE_ACCOUNT -> handlePhoneAccountSelection(call, id, number)

                Call.STATE_RINGING -> {
                    incomingCallIds.add(id)
                    if (handledIncomingCallIds.add(id)) {
                        handleIncomingCall(call, id, number)
                    }
                }

                Call.STATE_CONNECTING, Call.STATE_DIALING, Call.STATE_ACTIVE, Call.STATE_HOLDING -> {
                    incomingCallIds.remove(id)
                    endRinging(id)
                    val outgoingCallStarting = ui.state == CallState.DIALING && startedOutgoingCallIds.add(id)
                    if (outgoingCallStarting) resolveOutgoingCaller(call, id, number)

                    showCallSurface(id, number, ui.state, outgoingCallStarting)
                }

                Call.STATE_DISCONNECTED -> {
                    DefaultCallRepository.upsert(id, ui, call)
                    val wasTrackedIncoming = id in handledIncomingCallIds
                    val isIncomingCall =
                        call.details.callDirection == Call.Details.DIRECTION_INCOMING ||
                            wasTrackedIncoming
                    val wasMissed = isMissedCall(
                        isIncomingCall = isIncomingCall,
                        previousState = prev,
                        connectTimeMillis = call.details.connectTimeMillis,
                        disconnectCode = call.details.disconnectCause?.code ?: DisconnectCause.UNKNOWN,
                    )
                    if (call.details.connectTimeMillis > 0L) {
                        callDependencies.recordConnectedCall(this@FunPhoneInCallService)
                    }
                    if (wasMissed && PermissionUtils.hasNotificationPermission(this@FunPhoneInCallService)) {
                        try {
                            CallNotificationManager.showMissed(this@FunPhoneInCallService, number)
                        } catch (_: SecurityException) {
                            DiagnosticLog.error(DiagnosticEvent.CALL_MISSED_NOTIFICATION_FAILED)
                        }
                    }
                    updateOngoingNotificationAfterCallEnded(this@FunPhoneInCallService, id)
                    endRinging(id)
                    incomingCallIds.remove(id)
                    handledIncomingCallIds.remove(id)
                }

                else -> {}
            }
        }

        @RequiresApi(Build.VERSION_CODES.R)
        override fun onDetailsChanged(call: Call, details: Call.Details) {
            super.onDetailsChanged(call, details)
            val currentState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                call.details.state
            } else {
                @Suppress("DEPRECATION") call.state
            }
            val id = callId(call)
            val prev = previousStates[id]
            if (prev == currentState) {
                val existingCall = DefaultCallRepository.calls.value.firstOrNull { it.id == id }
                if (existingCall != null) {
                    val number = call.details.handle?.schemeSpecificPart ?: ""
                    val updated = existingCall.copy(
                        connectTimeMillis = call.details.connectTimeMillis,
                        number = number.ifEmpty { existingCall.number }
                    ).withTelecomTraits(call)
                    DefaultCallRepository.upsert(id, updated, call)
                }
                return
            }
            onStateChanged(call, currentState)
        }

        override fun onParentChanged(call: Call, parent: Call?) {
            super.onParentChanged(call, parent)
            refreshTelecomTraits(call)
        }

        override fun onChildrenChanged(call: Call, children: MutableList<Call>?) {
            super.onChildrenChanged(call, children)
            refreshTelecomTraits(call)
        }

        override fun onConferenceableCallsChanged(
            call: Call,
            conferenceableCalls: MutableList<Call>?,
        ) {
            super.onConferenceableCallsChanged(call, conferenceableCalls)
            refreshTelecomTraits(call)
        }

        override fun onCallDestroyed(call: Call) {
            super.onCallDestroyed(call)
            val id = callId(call)
            SimSelectionCoordinator.cancelForCall(id)
            DefaultCallRepository.remove(id)
            incomingCallIds.remove(id)
            handledIncomingCallIds.remove(id)
            endRinging(id)
            updateOngoingNotificationAfterCallEnded(this@FunPhoneInCallService, id)
        }
    }

    override fun onCreate() {
        super.onCreate()
        CallController.attach(this)
        serviceScope.launch { callDependencies.refreshSimContacts() }
    }

    override fun onDestroy() {
        CallRinger.stopAll()
        IncomingCallService.stop(this)
        IncomingCallService.cancelNotification(this)
        CallController.detach()
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onSilenceRinger() {
        super.onSilenceRinger()
        CallRinger.silence()
    }

    override fun onBringToForeground(showDialpad: Boolean) {
        super.onBringToForeground(showDialpad)
        val call = DefaultCallRepository.activeCall.value ?: return
        if (call.state == CallState.RINGING) {
            startIncomingCallActivity(call.id, call.number)
        } else if (!IncomingCallScreenVisibility.isVisible) {
            startInCallActivity(call.id, call.number)
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        DiagnosticLog.debug(DiagnosticEvent.CALL_ADDED)
        CallController.onNewCallStarted()
        call.registerCallback(callback)
        val currentState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            call.details.state
        } else {
            @Suppress("DEPRECATION") call.state
        }
        @SuppressLint("MissingPermission")
        callback.onStateChanged(call, currentState)
    }

    private fun showCallSurface(id: String, number: String, state: CallState, outgoingCallStarting: Boolean) {
        val anotherCallIsOngoing = DefaultCallRepository.calls.value.any { other ->
            other.id != id && other.state != CallState.RINGING && other.state != CallState.DISCONNECTED
        }
        val surface = resolveCallSurface(
            state = state,
            appInForeground = AppVisibility.isForeground,
            notificationAvailability = CallNotificationManager.availability(this),
            outgoingCallStarting = outgoingCallStarting,
            callScreenVisible = IncomingCallScreenVisibility.isVisible,
            appShowsOutgoingCalls = AppVisibility.isForeground ||
                InCallNavigator.wasRequestedRecently() ||
                anotherCallIsOngoing,
        )
        if (outgoingCallStarting) waitForCallScreen(id)
        when (surface) {
            CallSurface.IN_APP_ONGOING -> startInCallActivity(id, number)
            CallSurface.OUTGOING_CALL_SCREEN -> startIncomingCallActivity(id, number)
            CallSurface.ONGOING_NOTIFICATION -> if (openingCallScreenFor == null) {
                DiagnosticLog.debug(DiagnosticEvent.CALL_ONGOING_NOTIFICATION_SHOWN)
                CallNotificationManager.showOngoing(this, id, number)
            }
            CallSurface.NONE -> DiagnosticLog.warning(DiagnosticEvent.CALL_ONGOING_NOTIFICATION_UNAVAILABLE)
            else -> Unit
        }
    }

    private fun waitForCallScreen(id: String) {
        openingCallScreenFor = id
        serviceScope.launch(Dispatchers.Main) {
            delay(IncomingCallAlertPolicy.SCREEN_DEADLINE_MILLIS)
            if (openingCallScreenFor != id) return@launch
            openingCallScreenFor = null
            updateOngoingNotificationAfterCallEnded(this@FunPhoneInCallService, endedCallId = null)
        }
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        DiagnosticLog.debug(DiagnosticEvent.CALL_REMOVED)
        call.unregisterCallback(callback)
        val id = callId(call)
        SimSelectionCoordinator.cancelForCall(id)
        DefaultCallRepository.remove(id)
        previousStates.remove(id)
        incomingCallIds.remove(id)
        handledIncomingCallIds.remove(id)
        startedOutgoingCallIds.remove(id)
        endRinging(id)
        updateOngoingNotificationAfterCallEnded(this, id)
    }

    @Deprecated("Use onCallAudioStateChanged with explicit handling")
    override fun onCallAudioStateChanged(audioState: CallAudioState) {
        @Suppress("DEPRECATION")
        super.onCallAudioStateChanged(audioState)
        lastAudioState = audioState
        val resolvedRoute = audioRouteFrom(audioState)
        DiagnosticLog.debug(DiagnosticEvent.CALL_AUDIO_ROUTE_CHANGED)
        DefaultCallRepository.setMuted(audioState.isMuted)
        DefaultCallRepository.setAudioRoute(resolvedRoute)
        CallController.onSystemAudioStateChanged(resolvedRoute, audioState.isMuted)
        val activeCall = DefaultCallRepository.activeCall.value
        if (
            openingCallScreenFor == null &&
            !IncomingCallScreenVisibility.isAnyCallScreenInFront &&
            activeCall != null &&
            activeCall.state != CallState.RINGING
        ) {
            CallNotificationManager.showOngoing(this, activeCall.id, activeCall.number)
        }
    }

    private fun audioRouteFrom(audioState: CallAudioState?): AudioRoute =
        audioRouteFromPlatform(audioState?.route)

    private fun mapPlatformState(state: Int): CallState = when (state) {
        Call.STATE_RINGING -> CallState.RINGING
        Call.STATE_DIALING, Call.STATE_CONNECTING, Call.STATE_SELECT_PHONE_ACCOUNT -> CallState.DIALING
        Call.STATE_ACTIVE -> CallState.ACTIVE
        Call.STATE_HOLDING -> CallState.ON_HOLD
        Call.STATE_DISCONNECTED -> CallState.DISCONNECTED
        else -> CallState.DISCONNECTED
    }

    private fun startInCallActivity(callId: String, number: String) {
        try {
            val intent = AppEntryPoints.mainActivityIntent(this).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                putExtra("open_incall", true)
                putExtra("incall_call_id", callId)
                putExtra("incall_number", number)
            }
            startActivity(intent)
        } catch (_: Exception) {
            DiagnosticLog.error(DiagnosticEvent.CALL_ACTIVITY_START_FAILED)
        }
    }

    private fun callId(call: Call): String = System.identityHashCode(call).toString()

    private fun UiCall.withTelecomTraits(call: Call): UiCall {
        val details = call.details
        val isConference = details.hasProperty(Call.Details.PROPERTY_CONFERENCE)
        return copy(
            displayName = displayName
                ?: telecomContactName(details, number)
                ?: getString(R.string.conference_call).takeIf { isConference && number.isBlank() },
            isConference = isConference,
            parentId = call.parent?.let(::callId),
            canMerge = details.can(Call.Details.CAPABILITY_MERGE_CONFERENCE) ||
                call.conferenceableCalls.isNotEmpty(),
            canRespondViaText = details.can(Call.Details.CAPABILITY_RESPOND_VIA_TEXT),
        )
    }

    private fun telecomContactName(details: Call.Details, number: String): String? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return null
        return TelecomCallerNamePolicy.usableName(details.contactDisplayName, number)
    }

    private fun refreshTelecomTraits(call: Call) {
        val id = callId(call)
        val existing = DefaultCallRepository.calls.value.firstOrNull { it.id == id } ?: return
        val updated = existing.withTelecomTraits(call)
        if (updated != existing) DefaultCallRepository.upsert(id, updated, call)
    }

    private fun handlePhoneAccountSelection(call: Call, id: String, number: String) {
        val handles = call.details.intentExtras?.let { extras ->
            BundleCompat.getParcelableArrayList(
                extras,
                Call.AVAILABLE_PHONE_ACCOUNTS,
                PhoneAccountHandle::class.java,
            )
        }.orEmpty().ifEmpty {
            PhoneAccountDirectory.callCapableHandles(
                this,
                call.details.handle?.scheme ?: PhoneAccount.SCHEME_TEL,
            )
        }
        val accounts = PhoneAccountDirectory.describe(this, handles)
        if (accounts.isEmpty()) {
            call.disconnect()
            return
        }
        serviceScope.launch {
            val preference = runCatching {
                CallPreferences.currentSimPreference(this@FunPhoneInCallService)
            }.getOrDefault(SimPreference.AskEveryTime)
            val decision = SimSelectionPolicy.decide(accounts, preference)
            withContext(Dispatchers.Main) {
                val selectedId = when {
                    decision is SimDecision.Use -> decision.accountId
                    accounts.size == 1 -> accounts.first().id
                    else -> null
                }
                val selectedHandle = selectedId?.let { accountId ->
                    handles.firstOrNull { PhoneAccountDirectory.accountId(it) == accountId }
                }
                val stateNow = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    call.details.state
                } else {
                    @Suppress("DEPRECATION") call.state
                }
                if (stateNow != Call.STATE_SELECT_PHONE_ACCOUNT) return@withContext
                if (selectedHandle != null) {
                    call.phoneAccountSelected(selectedHandle, false)
                } else {
                    SimSelectionCoordinator.requestForExistingCall(id, number, accounts)
                    showCallSurface(id, number, CallState.DIALING, outgoingCallStarting = true)
                }
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private fun handleIncomingCall(call: Call, id: String, number: String) {
        serviceScope.launch {
            val callerLookup = async { findCaller(number) }
            val doNotDisturbCheck = serviceScope.async { DoNotDisturbAccess.letsThrough(applicationContext, number) }
            val blocked = try {
                isBlockedWithinDeadline(serviceScope, BLOCKED_LOOKUP_TIMEOUT_MILLIS) {
                    BlockedNumberLookup.isBlocked(applicationContext, number)
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                false
            }
            DiagnosticLog.debug(DiagnosticEvent.CALL_BLOCKED_LOOKUP_COMPLETED)

            if (blocked) {
                callerLookup.cancel()
                rejectBlockedCall(call, id, number)
                return@launch
            }

            serviceScope.launch { showReceivingSim(call, id) }

            val fullScreen = readIncomingCallSetting(fallback = false) {
                AppSettingsViewModel.incomingCallDisplay(applicationContext) == IncomingCallDisplay.FULL_SCREEN
            }
            val telecomName = withContext(Dispatchers.Main) { knownCallerName(id) }
            val caller = awaitCallerWithinDeadline(callerLookup, CALLER_LOOKUP_DEADLINE_MILLIS)
            val contactRingtone = ContactRingtone.fromStoredValue(caller?.ringtone?.toString())
            val ringtone = readIncomingCallSetting(fallback = CallRingtone(contactRingtone)) {
                CallPreferences.ringtoneForCall(applicationContext, contactRingtone)
            }
            val allowedInDoNotDisturb = readIncomingCallSetting(fallback = false) { doNotDisturbCheck.await() }
            val flipToSilence = readIncomingCallSetting(fallback = false) {
                CallPreferences.flipToSilence(applicationContext).first()
            }
            withContext(Dispatchers.Main) {
                caller?.let { applyCallerName(call, id, it.name) }
                presentIncomingCall(
                    id = id,
                    number = number,
                    displayName = telecomName ?: caller?.name,
                    fullScreen = fullScreen,
                    ringtone = ringtone,
                    allowedInDoNotDisturb = allowedInDoNotDisturb,
                    flipToSilence = flipToSilence,
                )
            }

            val knownCaller = callerLookup.await()
            enrichIncomingCall(call, id, knownCaller)
            if (knownCaller == null) showCallerFacts(call, id, number)
        }
    }

    private suspend fun showReceivingSim(call: Call, id: String) {
        val accountId = call.details.accountHandle?.let(PhoneAccountDirectory::accountId) ?: return
        val label = PhoneAccountDirectory.simLabels(this)[accountId] ?: return
        withContext(Dispatchers.Main) {
            val ringingCall = DefaultCallRepository.calls.value
                .firstOrNull { it.id == id && it.state == CallState.RINGING }
                ?: return@withContext
            DefaultCallRepository.upsert(id, ringingCall.copy(simLabel = label), call)
        }
    }

    private suspend fun showCallerFacts(call: Call, id: String, number: String) {
        try {
            if (withContext(Dispatchers.Main) { knownCallerName(id) } != null) return
            val facts = loadCallerFacts(number, callerVerification(call.details), callerHistory)
            if (facts.isEmpty()) return
            withContext(Dispatchers.Main) {
                val ringingCall = DefaultCallRepository.calls.value
                    .firstOrNull { it.id == id && it.state == CallState.RINGING && it.displayName == null }
                    ?: return@withContext
                DefaultCallRepository.upsert(id, ringingCall.copy(callerFacts = facts), call)
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            DiagnosticLog.warning(DiagnosticEvent.CALL_CALLER_FACTS_FAILED)
        }
    }

    private suspend fun <T> readIncomingCallSetting(fallback: T, read: suspend () -> T): T = try {
        withTimeoutOrNull(INCOMING_SETTING_TIMEOUT_MILLIS) { read() } ?: fallback
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: Exception) {
        fallback
    }

    private fun rememberRandomRingtone(ringtone: PlaylistRingtone) {
        serviceScope.launch {
            runCatching { CallPreferences.setLastRandomRingtone(applicationContext, ringtone) }
        }
    }

    @RequiresApi(Build.VERSION_CODES.R)
    private suspend fun rejectBlockedCall(call: Call, id: String, number: String) {
        DiagnosticLog.debug(DiagnosticEvent.CALL_BLOCKED_REJECTED)
        withContext(Dispatchers.Main) {
            try {
                call.reject(Call.REJECT_REASON_DECLINED)
            } catch (_: Throwable) {
                call.disconnect()
            }
        }
        callDependencies.screenedCallRecorder.record(
            number = number,
            startedAtMillis = call.details.creationTimeMillis,
            verdict = CallScreeningVerdict.BLOCK_LISTED,
        )

        try {
            val contactForLog = callDependencies.contactRepository.findContactByPhoneNumber(number)
                ?: createPlaceholderContact(number)
            RecentOperationsRepository(applicationContext).addRecentOperation(
                RecentOperation(
                    contact = contactForLog,
                    date = System.currentTimeMillis(),
                    type = RecentType.CALL_BLOCKED,
                    target = number,
                ),
            )
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            DiagnosticLog.warning(DiagnosticEvent.CALL_BLOCKED_LOG_FAILED)
        }

        withContext(Dispatchers.Main) {
            updateOngoingNotificationAfterCallEnded(this@FunPhoneInCallService, id)
            endRinging(id)
        }
    }

    private suspend fun findCaller(number: String): Contact? = try {
        callDependencies.contactRepository.findContactByPhoneNumber(number)
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: Exception) {
        DiagnosticLog.warning(DiagnosticEvent.CALL_CONTACT_LOOKUP_FAILED)
        null
    }

    private fun knownCallerName(id: String): String? =
        DefaultCallRepository.calls.value.firstOrNull { it.id == id }?.displayName

    private fun applyCallerName(call: Call, id: String, name: String) {
        val existingCall = DefaultCallRepository.calls.value.firstOrNull { it.id == id } ?: return
        if (existingCall.displayName != null) return
        DefaultCallRepository.upsert(id, existingCall.copy(displayName = name), call)
    }

    private fun resolveOutgoingCaller(call: Call, id: String, number: String) {
        if (number.isBlank()) return
        serviceScope.launch {
            val caller = findCaller(number) ?: return@launch
            withContext(Dispatchers.Main) { applyCallerName(call, id, caller.name) }
        }
    }

    private suspend fun enrichIncomingCall(call: Call, id: String, displayContact: Contact?) {
        try {
            if (displayContact == null) {
                DiagnosticLog.debug(DiagnosticEvent.CALL_CONTACT_LOOKUP_COMPLETED)
                return
            }
            val preloadedAvatarBytes = displayContact.photoUri?.let(::encodeCallAvatar)
            withContext(Dispatchers.Main) {
                val existingCall = DefaultCallRepository.calls.value.firstOrNull { it.id == id }
                    ?: return@withContext
                val enrichedCall = existingCall.copy(
                    displayName = displayContact.name,
                    photoUri = displayContact.photoUri?.toString() ?: existingCall.photoUri,
                    avatarBytes = preloadedAvatarBytes ?: existingCall.avatarBytes,
                )
                DefaultCallRepository.upsert(id, enrichedCall, call)
            }
            DiagnosticLog.debug(DiagnosticEvent.CALL_CONTACT_LOOKUP_COMPLETED)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            DiagnosticLog.warning(DiagnosticEvent.CALL_CONTACT_LOOKUP_FAILED)
        }
    }

    private fun encodeCallAvatar(uri: Uri): ByteArray? {
        return try {
            val bitmap = ContactUtils.uriToThumbnail(uri, applicationContext) ?: return null
            val scaled = if (bitmap.width > CALL_AVATAR_SIZE || bitmap.height > CALL_AVATAR_SIZE) {
                bitmap.scale(CALL_AVATAR_SIZE, CALL_AVATAR_SIZE)
            } else {
                bitmap
            }
            ByteArrayOutputStream().use { stream ->
                scaled.compress(Bitmap.CompressFormat.PNG, 90, stream)
                stream.toByteArray()
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun isStillRinging(id: String): Boolean = previousStates[id] == Call.STATE_RINGING

    private fun presentIncomingCall(
        id: String,
        number: String,
        displayName: String?,
        fullScreen: Boolean,
        ringtone: CallRingtone,
        allowedInDoNotDisturb: Boolean,
        flipToSilence: Boolean,
    ) {
        if (!isStillRinging(id)) return
        val callWaiting = DefaultCallRepository.calls.value.any { other ->
            other.id != id && other.state != CallState.RINGING && other.state != CallState.DISCONNECTED
        }
        CallRinger.start(
            context = this,
            callId = id,
            callWaiting = callWaiting,
            silenced = SilencedCalls.consume(number),
            ringtone = ringtone,
            allowedInDoNotDisturb = allowedInDoNotDisturb,
            flipToSilence = flipToSilence,
            onRandomRingtonePlayed = ::rememberRandomRingtone,
        )
        val keyguardManager = getSystemService(KeyguardManager::class.java)
        val deviceLocked = keyguardManager?.isKeyguardLocked == true
        val quiet = IncomingCallAlertPolicy.startsQuiet(fullScreen, deviceLocked)
        val notificationShown = CallNotificationManager.showIncoming(this, id, number, displayName, quiet = quiet)
        if (!notificationShown) {
            DiagnosticLog.warning(DiagnosticEvent.CALL_SURFACE_UNAVAILABLE)
        }
        val launchActivity = shouldLaunchIncomingCallActivity(
            fullScreen = fullScreen,
            deviceLocked = deviceLocked,
            appInForeground = AppVisibility.isForeground,
            notificationShown = notificationShown,
        )
        DiagnosticLog.debug(DiagnosticEvent.CALL_SURFACE_SELECTED)
        if (launchActivity) {
            runCatching { com.bookverse.contacts.utils.WakeUpHelper.wakeUp(applicationContext) }
            startIncomingCallActivity(id, number)
        }
        if (quiet) popUpIfTheScreenDoesNotOpen(id)
    }

    private fun popUpIfTheScreenDoesNotOpen(id: String) {
        serviceScope.launch {
            delay(IncomingCallAlertPolicy.SCREEN_DEADLINE_MILLIS)
            withContext(Dispatchers.Main) {
                val needsPopUp = IncomingCallAlertPolicy.needsPopUp(
                    stillRinging = isStillRinging(id),
                    callScreenVisible = IncomingCallScreenVisibility.isVisible,
                    appInForeground = AppVisibility.isForeground,
                )
                if (needsPopUp) CallNotificationManager.popUpIncoming(this@FunPhoneInCallService, id)
            }
        }
    }

    private fun endRinging(id: String) {
        CallRinger.stop(id)
        if (!CallRinger.isRinging() && !hasRingingCall(id)) {
            IncomingCallService.stop(this)
            IncomingCallService.cancelNotification(this)
        }
    }

    private fun hasRingingCall(excludedId: String): Boolean =
        previousStates.any { (callId, state) -> callId != excludedId && state == Call.STATE_RINGING }

    private fun startIncomingCallActivity(id: String, number: String) {
        try {
            val intent = Intent(
                this,
                com.bookverse.contacts.ui.activities.IncomingCallActivity::class.java
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK); addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP); addFlags(
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            ); addFlags(Intent.FLAG_ACTIVITY_NO_USER_ACTION); putExtra(
                "call_id",
                id
            ); putExtra("phone_number", number)
            }; startActivity(intent)
        } catch (_: Exception) {
            DiagnosticLog.error(DiagnosticEvent.CALL_INCOMING_ACTIVITY_START_FAILED)
        }
    }

    private fun createPlaceholderContact(number: String): Contact {
        return Contact(
            id = number,
            name = getString(R.string.blocked_numbers_unknown),
            phones = listOf(ContactPhone(number, PhoneEntity.Type.MOBILE)),
            accounts = emptyList()
        )
    }


    private companion object {
        const val BLOCKED_LOOKUP_TIMEOUT_MILLIS = 1_000L
        const val CALLER_LOOKUP_DEADLINE_MILLIS = 300L
        const val INCOMING_SETTING_TIMEOUT_MILLIS = 1_000L
        const val CALL_AVATAR_SIZE = 196
    }
}

internal fun isMissedCall(
    isIncomingCall: Boolean,
    previousState: Int?,
    connectTimeMillis: Long,
    disconnectCode: Int = DisconnectCause.UNKNOWN,
): Boolean = when (disconnectCode) {
    DisconnectCause.MISSED -> isIncomingCall
    DisconnectCause.REJECTED,
    DisconnectCause.LOCAL,
    DisconnectCause.ANSWERED_ELSEWHERE,
    DisconnectCause.CALL_PULLED,
    -> false
    else ->
        isIncomingCall &&
            (previousState == Call.STATE_RINGING || previousState == Call.STATE_CONNECTING) &&
            connectTimeMillis == 0L
}

internal fun shouldLaunchIncomingCallActivity(
    fullScreen: Boolean,
    deviceLocked: Boolean,
    appInForeground: Boolean,
    notificationShown: Boolean,
): Boolean = fullScreen || deviceLocked || (!appInForeground && !notificationShown)

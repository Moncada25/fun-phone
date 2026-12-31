package com.bookverse.contacts.ui.screens.calls

import com.bookverse.contacts.service.callDependencies
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.diagnostics.DiagnosticEvent
import com.bookverse.contacts.diagnostics.DiagnosticLog
import com.bookverse.contacts.domain.call.AudioRoute
import com.bookverse.contacts.domain.call.CallConferencePolicy
import com.bookverse.contacts.domain.call.CallContactLookup
import com.bookverse.contacts.domain.call.CallContactPresentation
import com.bookverse.contacts.domain.call.CallPresentationPolicy
import com.bookverse.contacts.domain.call.CallState
import com.bookverse.contacts.domain.call.ResolvedCallBackground
import com.bookverse.contacts.service.CallController
import com.bookverse.contacts.service.CallRepository
import com.bookverse.contacts.settings.SystemDialTones
import com.bookverse.contacts.ui.components.NumberKeypad
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.ui.viewmodel.calls.InCallViewModel
import com.bookverse.contacts.utils.ProximitySensorManager

@Composable
fun InCallScreen(
    callId: String?,
    number: String?,
    onAddCall: () -> Unit,
    onEnd: () -> Unit,
    callContactLookup: CallContactLookup,
    appSettingsViewModel: AppSettingsViewModel,
    background: ResolvedCallBackground<Uri>? = null,
) {
    val context = LocalContext.current
    val callRepository = context.callDependencies.callRepository
    val vm = inCallViewModel(callId, callRepository)
    val vmActive by vm.activeCall.collectAsStateWithLifecycle()
    val repoActive by callRepository.activeCall.collectAsStateWithLifecycle()
    val active = vmActive ?: repoActive
    val duration by vm.durationSec.collectAsStateWithLifecycle()
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val allCalls by vm.allCalls.collectAsStateWithLifecycle()
    val showAudioRouteDialog by vm.showAudioRouteDialog.collectAsStateWithLifecycle()
    val isAudioToggling by vm.isAudioToggling.collectAsStateWithLifecycle()
    val vibrationDuration by appSettingsViewModel.vibrationDuration.collectAsStateWithLifecycle()
    val vibrationPattern by appSettingsViewModel.vibrationPattern.collectAsStateWithLifecycle()
    val fontType by appSettingsViewModel.fontType.collectAsStateWithLifecycle()
    val dialTones by appSettingsViewModel.dtmfTonesEnabled.collectAsStateWithLifecycle()
    val telecomPlaysTones = remember(context) { SystemDialTones.areEnabled(context) }
    val dtmfTonesEnabled = if (telecomPlaysTones) "disabled" else dialTones
    val callAppearance by appSettingsViewModel.incomingCallAppearance.collectAsStateWithLifecycle()
    LaunchedEffect(vm, active?.id, active?.number, active?.state) {
        vm.resolveContact(active?.id, active?.number, number, callContactLookup)
    }
    val contact by vm.contact.collectAsStateWithLifecycle()
    val contactSettled by vm.contactSettled.collectAsStateWithLifecycle()
    val contactNumber by vm.contactNumber.collectAsStateWithLifecycle()
    val resolvedNumber = active?.number?.takeIf { it.isNotBlank() } ?: contactNumber ?: number.orEmpty()

    val proximitySensorManager = remember {
        ProximitySensorManager(context) {
            DiagnosticLog.debug(DiagnosticEvent.PROXIMITY_EVENT_RECEIVED)
        }
    }
    LaunchedEffect(active?.state, active?.audioRoute) {
        val shouldEnable = (
            active?.state == CallState.ACTIVE ||
                active?.state == CallState.DIALING ||
                active?.state == CallState.RINGING
            ) &&
            active.audioRoute != AudioRoute.SPEAKER &&
            active.audioRoute != AudioRoute.BLUETOOTH
        DiagnosticLog.debug(DiagnosticEvent.CALL_STATE_UPDATED)
        if (shouldEnable) {
            proximitySensorManager.enable()
        } else {
            proximitySensorManager.forceDisable()
        }
    }

    var closeRequested by remember(callId) { mutableStateOf(false) }
    fun close() {
        if (closeRequested) return
        closeRequested = true
        proximitySensorManager.forceDisable()
        onEnd()
    }

    val shouldClose = active?.state == CallState.DISCONNECTED || uiState.callEnded
    LaunchedEffect(shouldClose) {
        if (shouldClose) close()
    }

    DisposableEffect(Unit) {
        onDispose {
            DiagnosticLog.debug(DiagnosticEvent.IN_CALL_SCREEN_DISPOSED)
            vm.stopDtmf()
            proximitySensorManager.forceDisable()
        }
    }

    val photoBitmap by vm.contactPhoto.collectAsStateWithLifecycle()
    val photo = remember(photoBitmap) { photoBitmap?.asImageBitmap() }

    val isConference = active?.isConference == true
    val participants = remember(active, allCalls) {
        active?.takeIf { it.isConference }
            ?.let { CallConferencePolicy.participants(it, allCalls) }
            .orEmpty()
    }
    val heldCall = remember(active, allCalls) { CallPresentationPolicy.heldCall(allCalls, active) }
    val namesToResolve = remember(participants, heldCall) {
        (participants.filter { it.displayName == null } + listOfNotNull(heldCall)).map { it.number }
    }
    LaunchedEffect(vm, namesToResolve) {
        vm.resolveCallerNames(namesToResolve, callContactLookup)
    }
    val callerNames by vm.callerNames.collectAsStateWithLifecycle()
    val participantNames = participants.map { participant ->
        participant.displayName ?: callerNames[participant.number] ?: participant.number
    }
    val heldCallName = heldCall?.let { held ->
        callerNames[held.number] ?: held.displayName ?: held.number
    }

    val unknownName = stringResource(R.string.unknown)
    val contactSnapshot = contact
    val displayName = when {
        isConference -> stringResource(R.string.conference_call)
        contactSnapshot != null -> contactSnapshot.name
        else -> active?.displayName?.takeIf { it.isNotBlank() } ?: resolvedNumber.ifBlank { unknownName }
    }
    val numberBelowName = CallPresentationPolicy.numberBelowName(displayName, resolvedNumber)
    val numberLabel = when {
        isConference || numberBelowName == null -> null
        contactSnapshot != null -> CallPresentationPolicy.matchingPhone(contactSnapshot.phones, resolvedNumber)
            ?.let { phone -> "${stringResource(callPhoneTypeLabel(phone.type))} · ${phone.number}" }
            ?: numberBelowName
        else -> numberBelowName
    }

    val muted = active?.isMuted == true
    val onHold = active?.isOnHold == true || active?.state == CallState.ON_HOLD
    val audioRoute = active?.audioRoute ?: AudioRoute.EARPIECE
    val audioLabel = when (audioRoute) {
        AudioRoute.EARPIECE -> stringResource(R.string.speaker)
        else -> active?.audioEndpoint?.takeIf { it.route == audioRoute }?.getDisplayName(context)
            ?: audioRouteLabel(audioRoute)
    }
    var keypadVisible by rememberSaveable { mutableStateOf(false) }
    val dialedDigits by vm.dialedDigits.collectAsStateWithLifecycle()
    BackHandler(enabled = keypadVisible) { keypadVisible = false }

    val identity = InCallIdentityState(
        displayName = displayName,
        contactName = contactSnapshot?.name,
        photo = photo,
        isConference = isConference,
        participantNames = participantNames,
        numberLabel = numberLabel,
        status = CallPresentationPolicy.status(active, duration, callSeen = uiState.callSeen),
        routeLabel = audioLabel.takeIf { audioRoute != AudioRoute.EARPIECE },
        routeIcon = audioRouteIcon(audioRoute),
    )
    val controlState = InCallControlState(
        muted = muted,
        onHold = onHold,
        audioIcon = audioRouteIcon(audioRoute),
        audioLabel = audioLabel,
        audioHighlighted = audioRoute != AudioRoute.EARPIECE,
        audioEnabled = !isAudioToggling && active != null,
        muteEnabled = !isAudioToggling && active != null,
        holdEnabled = active?.state == CallState.ACTIVE || onHold,
        addCallEnabled = active != null && active.state != CallState.DIALING,
        canMerge = CallConferencePolicy.canMerge(allCalls),
    )
    val controlActions = remember(vm, onAddCall) {
        InCallControlActions(
            onToggleMute = { if (!vm.isAudioToggling.value) vm.toggleMute() },
            onAudio = { if (!vm.isAudioToggling.value) vm.toggleSpeaker(context) },
            onChooseAudio = { vm.showAudioRouteDialog() },
            onKeypad = { keypadVisible = true },
            onAddCall = onAddCall,
            onToggleHold = { vm.toggleHold() },
            onMerge = { vm.merge() },
        )
    }

    val layout: @Composable (ResolvedCallBackground<Uri>) -> Unit = { shownBackground ->
        InCallLayout(
            identity = identity,
            controls = controlState,
            actions = controlActions,
            backgroundUri = shownBackground.image,
            backgroundPreset = shownBackground.preset,
            drawBackdrop = false,
            nameAtTop = callAppearance.nameAtTop,
            heldCallName = heldCallName,
            onSwap = { vm.swap() },
            keypadVisible = keypadVisible,
            dialedDigits = dialedDigits,
            onHideKeypad = { keypadVisible = false },
            onHangUp = {
                CallController.end(CallConferencePolicy.controlTargetId(callId, active))
                if (CallPresentationPolicy.closesOnHangUp(active, allCalls)) close()
            },
            keypad = { palette, keySize ->
                InCallKeypad(
                    palette = palette,
                    keySize = keySize,
                    fontType = fontType,
                    vibrationDuration = vibrationDuration,
                    vibrationPattern = vibrationPattern,
                    dtmfTonesEnabled = dtmfTonesEnabled,
                    onDigit = vm::appendDialedDigit,
                    onKeyDown = { digit -> vm.startDtmf(digit.first()) },
                    onKeyUp = { vm.stopDtmf() },
                )
            },
        )
    }
    if (background != null) {
        layout(background)
    } else {
        CallBackdropHost(
            background = rememberLoadedCallBackground(contact?.inCallBackground),
            callerSettled = contactSettled,
            content = layout,
        )
    }

    if (showAudioRouteDialog) {
        val endpoints = remember(showAudioRouteDialog, audioRoute) { vm.getAvailableAudioEndpoints() }
        AudioRouteSheet(
            endpoints = endpoints,
            currentRoute = audioRoute,
            currentEndpoint = active?.audioEndpoint,
            endpointName = { it.getDisplayName(context) },
            onSelect = { vm.setAudioEndpoint(it) },
            onDismiss = { vm.hideAudioRouteDialog() },
        )
    }
}

@Immutable
data class CallScreenCaller(val contact: CallContactPresentation?, val settled: Boolean)

@Composable
fun rememberCallScreenCaller(
    callId: String,
    lookUp: Boolean,
    callContactLookup: CallContactLookup,
): CallScreenCaller {
    val callRepository = LocalContext.current.callDependencies.callRepository
    val vm = inCallViewModel(callId, callRepository)
    val calls by vm.allCalls.collectAsStateWithLifecycle()
    val number = calls.firstOrNull { it.id == callId }?.number
    LaunchedEffect(vm, number, lookUp) {
        if (lookUp) vm.resolveContact(callId, number, null, callContactLookup)
    }
    val contact by vm.contact.collectAsStateWithLifecycle()
    val settled by vm.contactSettled.collectAsStateWithLifecycle()
    return CallScreenCaller(contact, settled)
}

@Composable
private fun inCallViewModel(callId: String?, callRepository: CallRepository): InCallViewModel = viewModel(
    key = "in-call-${callId ?: "active"}",
    factory = InCallViewModel.provideFactory(
        callId = callId,
        callRepository = callRepository,
    ),
)

@Composable
private fun InCallKeypad(
    palette: CallPalette,
    keySize: Dp,
    fontType: String,
    vibrationDuration: Int,
    vibrationPattern: String,
    dtmfTonesEnabled: String,
    onDigit: (String) -> Unit,
    onKeyDown: (String) -> Unit,
    onKeyUp: () -> Unit,
) {
    val baseScheme = MaterialTheme.colorScheme
    val keypadScheme = if (palette.overImage) {
        baseScheme.copy(onBackground = Color.White)
    } else {
        baseScheme
    }
    MaterialTheme(colorScheme = keypadScheme, typography = MaterialTheme.typography, shapes = MaterialTheme.shapes) {
        NumberKeypad(
            onKeyPressed = onDigit,
            onKeyDown = onKeyDown,
            onKeyUp = { onKeyUp() },
            accentColor = baseScheme.primary,
            fontType = fontType,
            vibrationDuration = vibrationDuration,
            vibrationPattern = vibrationPattern,
            dtmfTonesEnabled = dtmfTonesEnabled,
            buttonSize = keySize,
            keySpacing = 12.dp,
            keyContainerColor = palette.control,
            digitFontWeight = FontWeight.Normal,
            modifier = Modifier.testTag(IN_CALL_KEYPAD_PANEL_TAG),
        )
    }
}

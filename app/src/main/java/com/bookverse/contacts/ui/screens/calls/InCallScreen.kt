package com.bookverse.contacts.ui.screens.calls

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMerge
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.KeyboardHide
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bookverse.contacts.App
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.diagnostics.DiagnosticEvent
import com.bookverse.contacts.diagnostics.DiagnosticLog
import com.bookverse.contacts.domain.call.AudioRoute
import com.bookverse.contacts.domain.call.CallConferencePolicy
import com.bookverse.contacts.domain.call.CallContactLookup
import com.bookverse.contacts.domain.call.CallContactPresentation
import com.bookverse.contacts.domain.call.CallPresentationPolicy
import com.bookverse.contacts.domain.call.CallState
import com.bookverse.contacts.domain.call.CallStatus
import com.bookverse.contacts.service.CallController
import com.bookverse.contacts.ui.components.NumberKeypad
import com.bookverse.contacts.ui.theme.CallEndColor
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
) {
    val context = LocalContext.current
    val callRepository = (context.applicationContext as App).container.callRepository
    val vm: InCallViewModel = viewModel(
        key = "in-call-${callId ?: "active"}",
        factory = InCallViewModel.provideFactory(
            callId = callId,
            callRepository = callRepository,
        ),
    )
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
    val dtmfTonesEnabled by appSettingsViewModel.dtmfTonesEnabled.collectAsStateWithLifecycle()
    val resolvedNumber = active?.number ?: number.orEmpty()

    var contact by remember(resolvedNumber) { mutableStateOf<CallContactPresentation?>(null) }
    LaunchedEffect(resolvedNumber) {
        contact = if (resolvedNumber.isNotEmpty()) {
            callContactLookup.findByPhoneNumber(resolvedNumber)
        } else {
            null
        }
    }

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

    val photo = produceState<Bitmap?>(initialValue = null, contact?.photoUri) {
        value = contact?.photoUri?.let { callContactLookup.loadPhoto(it) }
    }.value?.asImageBitmap()

    val isConference = active?.isConference == true
    val participants = remember(active, allCalls) {
        active?.takeIf { it.isConference }
            ?.let { CallConferencePolicy.participants(it, allCalls) }
            .orEmpty()
    }
    val participantNames by produceState(
        initialValue = participants.map { it.displayName ?: it.number },
        participants.map { it.id to it.number },
    ) {
        value = participants.map { participant ->
            participant.displayName
                ?: participant.number.takeIf { it.isNotEmpty() }
                    ?.let { callContactLookup.findByPhoneNumber(it)?.name }
                ?: participant.number
        }
    }
    val heldCall = remember(active, allCalls) { CallPresentationPolicy.heldCall(allCalls, active) }
    val heldCallName by produceState<String?>(initialValue = null, heldCall?.id, heldCall?.number) {
        value = heldCall?.let { held ->
            held.number.takeIf { it.isNotEmpty() }
                ?.let { callContactLookup.findByPhoneNumber(it)?.name }
                ?: held.displayName
                ?: held.number
        }
    }

    val unknownName = stringResource(R.string.unknown)
    val contactSnapshot = contact
    val displayName = when {
        isConference -> stringResource(R.string.conference_call)
        contactSnapshot != null -> contactSnapshot.name
        else -> resolvedNumber.ifBlank { unknownName }
    }
    val numberLabel = if (!isConference && contactSnapshot != null && resolvedNumber.isNotBlank()) {
        CallPresentationPolicy.matchingPhone(contactSnapshot.phones, resolvedNumber)
            ?.let { phone -> "${stringResource(callPhoneTypeLabel(phone.type))} · ${phone.number}" }
            ?: resolvedNumber
    } else {
        null
    }
    val status = CallPresentationPolicy.status(active, duration)

    val inCallBackgroundUri = contact?.inCallBackgroundUri
    var backgroundLoadFailed by remember(inCallBackgroundUri) { mutableStateOf(false) }
    val hasInCallBackground = inCallBackgroundUri != null && !backgroundLoadFailed
    val palette = callPalette(overImage = hasInCallBackground)

    val muted = active?.isMuted == true
    val onHold = active?.isOnHold == true || active?.state == CallState.ON_HOLD
    val audioRoute = active?.audioRoute ?: AudioRoute.EARPIECE
    val audioLabel = when (audioRoute) {
        AudioRoute.EARPIECE -> stringResource(R.string.speaker)
        else -> active?.audioEndpoint?.takeIf { it.route == audioRoute }?.getDisplayName(context)
            ?: audioRouteLabel(audioRoute)
    }
    val routeIndicator = if (audioRoute != AudioRoute.EARPIECE) audioLabel else null
    var keypadVisible by rememberSaveable { mutableStateOf(false) }
    var dialedDigits by remember { mutableStateOf("") }
    BackHandler(enabled = keypadVisible) { keypadVisible = false }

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
    val controlActions = InCallControlActions(
        onToggleMute = { if (!isAudioToggling) vm.toggleMute() },
        onAudio = { if (!isAudioToggling) vm.toggleSpeaker(context) },
        onChooseAudio = { vm.showAudioRouteDialog() },
        onKeypad = { keypadVisible = true },
        onAddCall = onAddCall,
        onToggleHold = { vm.toggleHold() },
        onMerge = { vm.merge() },
    )
    val onHangUp = {
        CallController.end(CallConferencePolicy.controlTargetId(callId, active))
        close()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        CallBackdrop(
            imageUri = inCallBackgroundUri?.takeIf { hasInCallBackground },
            onImageFailed = { backgroundLoadFailed = true },
        )
        val landscape = maxWidth > maxHeight
        val fontScale = LocalDensity.current.fontScale
        val compact = landscape || maxHeight < 640.dp || fontScale >= 1.5f
        val controlSize = if (compact) 58.dp else 72.dp
        val hangUpSize = if (compact) 60.dp else 70.dp
        val keySize = if (compact) 52.dp else 64.dp

        val identity: @Composable (Modifier, Dp) -> Unit = { identityModifier, maxAvatar ->
            InCallIdentity(
                displayName = displayName,
                contactName = contactSnapshot?.name,
                photo = photo,
                isConference = isConference,
                participantCount = participants.size,
                participantNames = participantNames,
                numberLabel = numberLabel,
                status = status,
                routeIndicator = routeIndicator,
                routeIcon = audioRouteIcon(audioRoute),
                dialedDigits = dialedDigits.takeIf { keypadVisible },
                showAvatar = !keypadVisible && !hasInCallBackground,
                maxAvatarSize = maxAvatar,
                palette = palette,
                modifier = identityModifier,
            )
        }
        val actionsArea: @Composable (Modifier) -> Unit = { areaModifier ->
            AnimatedContent(
                targetState = keypadVisible,
                transitionSpec = {
                    (fadeIn() + scaleIn(initialScale = 0.94f)) togetherWith
                        (fadeOut() + scaleOut(targetScale = 0.94f))
                },
                contentAlignment = Alignment.Center,
                label = "inCallActionsArea",
                modifier = areaModifier,
            ) { showKeypad ->
                if (showKeypad) {
                    InCallKeypad(
                        palette = palette,
                        keySize = keySize,
                        fontType = fontType,
                        vibrationDuration = vibrationDuration,
                        vibrationPattern = vibrationPattern,
                        dtmfTonesEnabled = dtmfTonesEnabled,
                        onDigit = { digit -> dialedDigits += digit },
                        onKeyDown = { digit -> vm.startDtmf(digit.first()) },
                        onKeyUp = { vm.stopDtmf() },
                    )
                } else {
                    InCallControlGrid(
                        state = controlState,
                        actions = controlActions,
                        palette = palette,
                        controlSize = controlSize,
                    )
                }
            }
        }
        val bottomBar: @Composable () -> Unit = {
            InCallBottomBar(
                keypadVisible = keypadVisible,
                palette = palette,
                hangUpSize = hangUpSize,
                onHideKeypad = { keypadVisible = false },
                onHangUp = onHangUp,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            if (landscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                    ) {
                        heldCall?.let { held ->
                            HeldCallCard(
                                name = heldCallName ?: held.number,
                                palette = palette,
                                onSwap = { vm.swap() },
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        }
                        identity(
                            Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            128.dp,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            actionsArea(Modifier.widthIn(max = 420.dp))
                            Spacer(modifier = Modifier.height(16.dp))
                            bottomBar()
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp)
                        .padding(top = 12.dp, bottom = if (compact) 12.dp else 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    heldCall?.let { held ->
                        HeldCallCard(
                            name = heldCallName ?: held.number,
                            palette = palette,
                            onSwap = { vm.swap() },
                            modifier = Modifier.widthIn(max = 480.dp),
                        )
                    }
                    identity(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        168.dp,
                    )
                    actionsArea(Modifier.widthIn(max = 420.dp))
                    Spacer(modifier = Modifier.height(if (compact) 16.dp else 32.dp))
                    bottomBar()
                }
            }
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
}

internal data class InCallControlState(
    val muted: Boolean,
    val onHold: Boolean,
    val audioIcon: ImageVector,
    val audioLabel: String,
    val audioHighlighted: Boolean,
    val audioEnabled: Boolean,
    val muteEnabled: Boolean,
    val holdEnabled: Boolean,
    val addCallEnabled: Boolean,
    val canMerge: Boolean,
)

internal class InCallControlActions(
    val onToggleMute: () -> Unit,
    val onAudio: () -> Unit,
    val onChooseAudio: () -> Unit,
    val onKeypad: () -> Unit,
    val onAddCall: () -> Unit,
    val onToggleHold: () -> Unit,
    val onMerge: () -> Unit,
)

@Composable
internal fun InCallControlGrid(
    state: InCallControlState,
    actions: InCallControlActions,
    palette: CallPalette,
    controlSize: Dp,
    modifier: Modifier = Modifier,
) {
    val rowSpacing = if (controlSize < 64.dp) 12.dp else 20.dp
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(rowSpacing),
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            GridCell {
                CallControlButton(
                    icon = if (state.muted) Icons.Default.MicOff else Icons.Default.Mic,
                    label = stringResource(R.string.mic_off),
                    palette = palette,
                    diameter = controlSize,
                    checked = state.muted,
                    enabled = state.muteEnabled,
                    onClick = actions.onToggleMute,
                    modifier = Modifier.testTag(IN_CALL_MUTE_TAG),
                )
            }
            GridCell {
                CallControlButton(
                    icon = Icons.Default.Dialpad,
                    label = stringResource(R.string.call_action_keypad),
                    palette = palette,
                    diameter = controlSize,
                    onClick = actions.onKeypad,
                    modifier = Modifier.testTag(IN_CALL_KEYPAD_TAG),
                )
            }
            GridCell {
                CallControlButton(
                    icon = state.audioIcon,
                    label = state.audioLabel,
                    palette = palette,
                    diameter = controlSize,
                    highlighted = state.audioHighlighted,
                    enabled = state.audioEnabled,
                    onClick = actions.onAudio,
                    onLongClick = actions.onChooseAudio,
                    onLongClickLabel = stringResource(R.string.call_audio_output_choose),
                    modifier = Modifier.testTag(IN_CALL_AUDIO_TAG),
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            GridCell {
                CallControlButton(
                    icon = Icons.Default.Add,
                    label = stringResource(R.string.add_call),
                    palette = palette,
                    diameter = controlSize,
                    enabled = state.addCallEnabled,
                    onClick = actions.onAddCall,
                    modifier = Modifier.testTag(IN_CALL_ADD_CALL_TAG),
                )
            }
            GridCell {
                CallControlButton(
                    icon = Icons.Default.Pause,
                    label = stringResource(R.string.hold),
                    palette = palette,
                    diameter = controlSize,
                    checked = state.onHold,
                    enabled = state.holdEnabled,
                    onClick = actions.onToggleHold,
                    modifier = Modifier.testTag(IN_CALL_HOLD_TAG),
                )
            }
            GridCell {
                CallControlButton(
                    icon = Icons.AutoMirrored.Filled.CallMerge,
                    label = stringResource(R.string.merge_calls),
                    palette = palette,
                    diameter = controlSize,
                    enabled = state.canMerge,
                    onClick = actions.onMerge,
                    modifier = Modifier.testTag(IN_CALL_MERGE_TAG),
                )
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.GridCell(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.weight(1f),
        contentAlignment = Alignment.TopCenter,
    ) {
        content()
    }
}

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

@Composable
private fun InCallBottomBar(
    keypadVisible: Boolean,
    palette: CallPalette,
    hangUpSize: Dp,
    onHideKeypad: () -> Unit,
    onHangUp: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Spacer(modifier = Modifier.weight(1f))
        CallRoundAction(
            icon = Icons.Default.CallEnd,
            contentDescription = stringResource(R.string.hang_up),
            containerColor = CallEndColor,
            contentColor = Color.White,
            diameter = hangUpSize,
            width = hangUpSize * HANG_UP_WIDTH_RATIO,
            onClick = onHangUp,
            modifier = Modifier.testTag(IN_CALL_HANG_UP_TAG),
        )
        Box(
            modifier = Modifier.weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            HideKeypadAction(
                visible = keypadVisible,
                palette = palette,
                onHideKeypad = onHideKeypad,
            )
        }
    }
}

@Composable
private fun HideKeypadAction(
    visible: Boolean,
    palette: CallPalette,
    onHideKeypad: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.8f),
        exit = fadeOut() + scaleOut(targetScale = 0.8f),
    ) {
        CallRoundAction(
            icon = Icons.Default.KeyboardHide,
            contentDescription = stringResource(R.string.call_action_hide_keypad),
            containerColor = palette.control,
            contentColor = palette.controlContent,
            diameter = 56.dp,
            elevated = false,
            onClick = onHideKeypad,
            modifier = Modifier.testTag(IN_CALL_HIDE_KEYPAD_TAG),
        )
    }
}

@Composable
private fun InCallIdentity(
    displayName: String,
    contactName: String?,
    photo: ImageBitmap?,
    isConference: Boolean,
    participantCount: Int,
    participantNames: List<String>,
    numberLabel: String?,
    status: CallStatus,
    routeIndicator: String?,
    routeIcon: ImageVector,
    dialedDigits: String?,
    showAvatar: Boolean,
    maxAvatarSize: Dp,
    palette: CallPalette,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val avatarSize = minOf(maxWidth * 0.42f, maxHeight * 0.45f, maxAvatarSize * CALL_AVATAR_FOOTPRINT) / CALL_AVATAR_FOOTPRINT
        val avatarFits = showAvatar && avatarSize >= 64.dp
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            AnimatedVisibility(visible = avatarFits) {
                CallAvatar(
                    size = avatarSize,
                    photo = photo,
                    contactName = contactName,
                    displayName = displayName,
                    isConference = isConference,
                    pulsing = status == CallStatus.Dialing || status == CallStatus.Connecting,
                    palette = palette,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            CallStatusLine(status = status, palette = palette)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = displayName,
                style = if (dialedDigits != null) {
                    MaterialTheme.typography.titleLarge
                } else {
                    MaterialTheme.typography.headlineLarge
                },
                fontWeight = FontWeight.SemiBold,
                color = palette.content,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .semantics { heading() }
                    .testTag(IN_CALL_DISPLAY_NAME_TAG),
            )
            if (isConference) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = pluralStringResource(
                        R.plurals.conference_participants,
                        participantCount,
                        participantCount,
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.contentVariant,
                    textAlign = TextAlign.Center,
                )
                val visibleNames = participantNames.filter { it.isNotBlank() }
                if (visibleNames.isNotEmpty()) {
                    Text(
                        text = visibleNames.joinToString(separator = " · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.contentVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag(IN_CALL_PARTICIPANTS_TAG),
                    )
                }
            }
            if (numberLabel != null && dialedDigits == null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = numberLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.contentVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (routeIndicator != null && dialedDigits == null) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = routeIcon,
                        contentDescription = null,
                        tint = palette.contentVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = routeIndicator,
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.contentVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (dialedDigits != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = dialedDigits,
                    style = MaterialTheme.typography.headlineLarge,
                    color = palette.content,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.StartEllipsis,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .testTag(IN_CALL_DIALED_DIGITS_TAG),
                )
            }
        }
    }
}

@Composable
private fun CallStatusLine(
    status: CallStatus,
    palette: CallPalette,
) {
    val text = status.label()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.semantics {
            if (status !is CallStatus.Elapsed) liveRegion = LiveRegionMode.Polite
        },
    ) {
        if (status == CallStatus.OnHold) {
            Icon(
                imageVector = Icons.Default.Pause,
                contentDescription = null,
                tint = palette.contentVariant,
                modifier = Modifier.size(18.dp),
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = palette.contentVariant,
            modifier = Modifier.testTag(IN_CALL_STATUS_TAG),
        )
    }
}

@Composable
private fun CallStatus.label(): String = when (this) {
    CallStatus.Connecting -> stringResource(R.string.connecting)
    CallStatus.Dialing -> stringResource(R.string.calling)
    CallStatus.Ringing -> stringResource(R.string.ringing)
    CallStatus.OnHold -> stringResource(R.string.on_hold)
    CallStatus.Ended -> stringResource(R.string.call_ended)
    CallStatus.InCall -> stringResource(R.string.in_call)
    is CallStatus.Elapsed -> CallPresentationPolicy.formatDuration(seconds)
}

@Composable
private fun audioRouteLabel(route: AudioRoute): String = when (route) {
    AudioRoute.SPEAKER -> stringResource(R.string.speaker)
    AudioRoute.BLUETOOTH -> stringResource(R.string.call_audio_bluetooth)
    AudioRoute.EARPIECE -> stringResource(R.string.earpiece)
    AudioRoute.WIRED -> stringResource(R.string.wired)
}

private const val HANG_UP_WIDTH_RATIO = 2.4f

internal const val IN_CALL_DISPLAY_NAME_TAG = "in_call_display_name"
internal const val IN_CALL_PARTICIPANTS_TAG = "in_call_participants"
internal const val IN_CALL_STATUS_TAG = "in_call_status"
internal const val IN_CALL_MUTE_TAG = "in_call_mute"
internal const val IN_CALL_KEYPAD_TAG = "in_call_keypad"
internal const val IN_CALL_AUDIO_TAG = "in_call_audio"
internal const val IN_CALL_ADD_CALL_TAG = "in_call_add_call"
internal const val IN_CALL_HOLD_TAG = "in_call_hold"
internal const val IN_CALL_MERGE_TAG = "in_call_merge"
internal const val IN_CALL_HANG_UP_TAG = "in_call_hang_up"
internal const val IN_CALL_HIDE_KEYPAD_TAG = "in_call_hide_keypad"
internal const val IN_CALL_KEYPAD_PANEL_TAG = "in_call_keypad_panel"
internal const val IN_CALL_DIALED_DIGITS_TAG = "in_call_dialed_digits"

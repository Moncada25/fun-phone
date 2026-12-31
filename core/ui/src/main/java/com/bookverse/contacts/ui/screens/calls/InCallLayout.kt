package com.bookverse.contacts.ui.screens.calls

import com.bookverse.contacts.domain.call.CallBackgroundPreset
import android.net.Uri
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
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.domain.call.AudioRoute
import com.bookverse.contacts.domain.call.CallPresentationPolicy
import com.bookverse.contacts.domain.call.CallStatus
import com.bookverse.contacts.ui.theme.CallEndColor

@Immutable
data class InCallIdentityState(
    val displayName: String,
    val contactName: String?,
    val photo: ImageBitmap?,
    val photoUri: Uri? = null,
    val isConference: Boolean,
    val participantNames: List<String>,
    val numberLabel: String?,
    val status: CallStatus,
    val routeLabel: String?,
    val routeIcon: ImageVector,
)

@Composable
fun InCallLayout(
    identity: InCallIdentityState,
    controls: InCallControlState,
    actions: InCallControlActions,
    backgroundUri: Uri?,
    heldCallName: String?,
    onSwap: () -> Unit,
    keypadVisible: Boolean,
    dialedDigits: String,
    onHideKeypad: () -> Unit,
    onHangUp: () -> Unit,
    modifier: Modifier = Modifier,
    keypad: @Composable (palette: CallPalette, keySize: Dp) -> Unit = { _, _ -> },
    backgroundPreset: CallBackgroundPreset? = null,
    nameAtTop: Boolean = false,
    drawBackdrop: Boolean = true,
) {
    var backgroundLoadFailed by remember(backgroundUri) { mutableStateOf(false) }
    val hasBackground = backgroundUri != null && !backgroundLoadFailed
    val overBackground = hasBackground || backgroundPreset != null
    val palette = callPalette(overImage = overBackground, onBlack = isBlackBackdrop(hasBackground, backgroundPreset))
    CallSystemBars(overBackground = overBackground)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        if (drawBackdrop) {
            CallBackdrop(
                imageUri = backgroundUri?.takeIf { hasBackground },
                onImageFailed = { backgroundLoadFailed = true },
                preset = backgroundPreset,
            )
        }
        val landscape = maxWidth > maxHeight
        val fontScale = LocalDensity.current.fontScale
        val compact = landscape || maxHeight < 640.dp || fontScale >= 1.5f
        val controlSize = if (compact) 58.dp else 72.dp
        val hangUpSize = if (compact) 60.dp else 70.dp
        val keySize = if (compact) 52.dp else 64.dp

        val identityContent: @Composable (Modifier, Dp) -> Unit = { identityModifier, maxAvatar ->
            InCallIdentity(
                state = identity,
                dialedDigits = dialedDigits.takeIf { keypadVisible },
                showAvatar = !keypadVisible && !hasBackground,
                maxAvatarSize = maxAvatar,
                palette = palette,
                nameAtTop = nameAtTop,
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
                    keypad(palette, keySize)
                } else {
                    InCallControlGrid(
                        state = controls,
                        actions = actions,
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
                onHideKeypad = onHideKeypad,
                onHangUp = onHangUp,
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (landscape) {
                Row(
                    modifier = Modifier
                        .widthIn(max = IN_CALL_LANDSCAPE_MAX_WIDTH)
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                    ) {
                        heldCallName?.let { name ->
                            HeldCallCard(
                                name = name,
                                palette = palette,
                                onSwap = onSwap,
                                modifier = Modifier.padding(bottom = 8.dp),
                            )
                        }
                        identityContent(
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
                        .widthIn(max = IN_CALL_PORTRAIT_MAX_WIDTH)
                        .fillMaxSize()
                        .padding(horizontal = 20.dp)
                        .padding(top = 12.dp, bottom = if (compact) 12.dp else 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    heldCallName?.let { name ->
                        HeldCallCard(
                            name = name,
                            palette = palette,
                            onSwap = onSwap,
                            modifier = Modifier.widthIn(max = 480.dp),
                        )
                    }
                    identityContent(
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
    }
}

internal val IN_CALL_PORTRAIT_MAX_WIDTH = 560.dp
internal val IN_CALL_LANDSCAPE_MAX_WIDTH = 960.dp

@Immutable
data class InCallControlState(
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

@Immutable
class InCallControlActions(
    val onToggleMute: () -> Unit,
    val onAudio: () -> Unit,
    val onChooseAudio: () -> Unit,
    val onKeypad: () -> Unit,
    val onAddCall: () -> Unit,
    val onToggleHold: () -> Unit,
    val onMerge: () -> Unit,
)

@Composable
fun InCallControlGrid(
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
private fun RowScope.GridCell(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier.weight(1f),
        contentAlignment = Alignment.TopCenter,
    ) {
        content()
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
    state: InCallIdentityState,
    dialedDigits: String?,
    showAvatar: Boolean,
    maxAvatarSize: Dp,
    palette: CallPalette,
    nameAtTop: Boolean,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = if (nameAtTop) Alignment.TopCenter else Alignment.Center,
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
                    photo = state.photo,
                    contactName = state.contactName,
                    displayName = state.displayName,
                    isConference = state.isConference,
                    pulsing = state.status == CallStatus.Dialing || state.status == CallStatus.Connecting,
                    palette = palette,
                    photoUri = state.photoUri,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            CallStatusLine(status = state.status, palette = palette)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = state.displayName,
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
            if (state.isConference) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = pluralStringResource(
                        R.plurals.conference_participants,
                        state.participantNames.size,
                        state.participantNames.size,
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.contentVariant,
                    textAlign = TextAlign.Center,
                )
                val visibleNames = state.participantNames.filter { it.isNotBlank() }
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
            if (state.numberLabel != null && dialedDigits == null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = state.numberLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.contentVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (state.routeLabel != null && dialedDigits == null) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = state.routeIcon,
                        contentDescription = null,
                        tint = palette.contentVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = state.routeLabel,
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
fun audioRouteLabel(route: AudioRoute): String = when (route) {
    AudioRoute.SPEAKER -> stringResource(R.string.speaker)
    AudioRoute.BLUETOOTH -> stringResource(R.string.call_audio_bluetooth)
    AudioRoute.EARPIECE -> stringResource(R.string.earpiece)
    AudioRoute.WIRED -> stringResource(R.string.wired)
}

private const val HANG_UP_WIDTH_RATIO = 2.4f

const val IN_CALL_DISPLAY_NAME_TAG = "in_call_display_name"
const val IN_CALL_PARTICIPANTS_TAG = "in_call_participants"
const val IN_CALL_STATUS_TAG = "in_call_status"
const val IN_CALL_MUTE_TAG = "in_call_mute"
const val IN_CALL_KEYPAD_TAG = "in_call_keypad"
const val IN_CALL_AUDIO_TAG = "in_call_audio"
const val IN_CALL_ADD_CALL_TAG = "in_call_add_call"
const val IN_CALL_HOLD_TAG = "in_call_hold"
const val IN_CALL_MERGE_TAG = "in_call_merge"
const val IN_CALL_HANG_UP_TAG = "in_call_hang_up"
const val IN_CALL_HIDE_KEYPAD_TAG = "in_call_hide_keypad"
const val IN_CALL_KEYPAD_PANEL_TAG = "in_call_keypad_panel"
const val IN_CALL_DIALED_DIGITS_TAG = "in_call_dialed_digits"

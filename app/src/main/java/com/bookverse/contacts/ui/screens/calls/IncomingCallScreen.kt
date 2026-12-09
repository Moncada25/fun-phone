package com.bookverse.contacts.ui.screens.calls

import android.app.Activity
import android.graphics.BitmapFactory
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.PhoneCallback
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bookverse.contacts.App
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.domain.call.CallContactLookup
import com.bookverse.contacts.domain.call.CallContactPresentation
import com.bookverse.contacts.domain.call.CallPresentationPolicy
import com.bookverse.contacts.domain.call.CallState
import com.bookverse.contacts.service.CallController
import com.bookverse.contacts.ui.theme.CallAcceptColor
import com.bookverse.contacts.ui.theme.CallRejectColor
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.ui.viewmodel.calls.IncomingCallViewModel
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

@Composable
fun IncomingCallScreen(
    callId: String?,
    onAnswer: () -> Unit,
    onDismiss: () -> Unit,
    onAutoMissed: () -> Unit,
    callContactLookup: CallContactLookup,
    appSettingsViewModel: AppSettingsViewModel,
) {
    val context = LocalContext.current
    val callRepository = (context.applicationContext as App).container.callRepository
    val vm: IncomingCallViewModel = viewModel(
        factory = IncomingCallViewModel.provideFactory(
            callId = callId,
            callRepository = callRepository,
        ),
    )
    val call by vm.call.collectAsStateWithLifecycle()
    val number = call?.number.orEmpty()
    val callAnswerStyle by appSettingsViewModel.callAnswerStyle.collectAsStateWithLifecycle()
    var userAction by remember { mutableStateOf(false) }
    var hasNavigatedToInCall by remember { mutableStateOf(false) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    var isDragging by remember { mutableStateOf(false) }

    LaunchedEffect(call?.id) {
        userAction = false
        hasNavigatedToInCall = false
        dragOffset = 0f
        isDragging = false
    }

    val callMissing = call == null
    LaunchedEffect(callMissing) {
        if (callMissing) {
            if (!userAction) onAutoMissed() else onDismiss()
        }
    }

    val callState = call?.state

    fun answerCall() {
        if (userAction) return
        userAction = true
        hasNavigatedToInCall = true
        CallController.answer(callId)
        onAnswer()
        dragOffset = 0f
    }

    fun rejectCall() {
        if (userAction) return
        userAction = true
        CallController.reject(callId)
        onDismiss()
        dragOffset = 0f
    }

    var showReplySheet by remember(call?.id) { mutableStateOf(false) }
    val canReplyWithMessage = call?.canRespondViaText == true && callState == CallState.RINGING

    fun rejectWithMessage(message: String) {
        if (userAction) return
        userAction = true
        showReplySheet = false
        CallController.rejectWithMessage(call?.id ?: callId, message)
        onDismiss()
        dragOffset = 0f
    }

    LaunchedEffect(callState) {
        if (callState == CallState.ACTIVE || callState == CallState.DIALING || callState == CallState.ON_HOLD) {
            if (!hasNavigatedToInCall) {
                hasNavigatedToInCall = true
                userAction = true
                onAnswer()
            }
            dragOffset = 0f
            isDragging = false
        }
    }

    var contact by remember(number) { mutableStateOf<CallContactPresentation?>(null) }
    LaunchedEffect(number) {
        contact = if (number.isNotEmpty()) callContactLookup.findByPhoneNumber(number) else null
    }

    val prefilledAvatarBytes = call?.avatarBytes
    val prefilledBitmap = remember(prefilledAvatarBytes) {
        prefilledAvatarBytes?.let { bytes ->
            runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
        }
    }
    val photo = produceState(
        initialValue = prefilledBitmap,
        contact?.photoUri,
        prefilledBitmap,
    ) {
        val contactBitmap = contact?.photoUri?.let { callContactLookup.loadPhoto(it) }
        value = contactBitmap ?: prefilledBitmap
    }.value?.asImageBitmap()

    val unknown = stringResource(R.string.unknown)
    val contactSnapshot = contact
    val displayName = call?.displayName?.takeIf { it.isNotBlank() }
        ?: contactSnapshot?.name
        ?: number.ifBlank { unknown }
    val phoneLabel = when {
        number.isBlank() || number == displayName -> null
        contactSnapshot != null -> CallPresentationPolicy.matchingPhone(contactSnapshot.phones, number)
            ?.let { phone -> "${stringResource(callPhoneTypeLabel(phone.type))} · ${phone.number}" }
            ?: number
        else -> number
    }

    val incomingCallBackgroundUri = contact?.incomingCallBackgroundUri
    var backgroundLoadFailed by remember(incomingCallBackgroundUri) { mutableStateOf(false) }
    val hasIncomingCallBackground = incomingCallBackgroundUri != null && !backgroundLoadFailed
    val palette = callPalette(overImage = hasIncomingCallBackground)
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val view = LocalView.current

    DisposableEffect(view, hasIncomingCallBackground, isDarkTheme) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previousLightStatusBars = controller?.isAppearanceLightStatusBars
        val previousLightNavigationBars = controller?.isAppearanceLightNavigationBars
        if (controller != null) {
            val useLightSystemBarIcons = !hasIncomingCallBackground && !isDarkTheme
            controller.isAppearanceLightStatusBars = useLightSystemBarIcons
            controller.isAppearanceLightNavigationBars = useLightSystemBarIcons
        }
        onDispose {
            if (controller != null) {
                previousLightStatusBars?.let { controller.isAppearanceLightStatusBars = it }
                previousLightNavigationBars?.let { controller.isAppearanceLightNavigationBars = it }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        CallBackdrop(
            imageUri = incomingCallBackgroundUri?.takeIf { hasIncomingCallBackground },
            onImageFailed = { backgroundLoadFailed = true },
        )

        val compactHeight = maxHeight < 600.dp || LocalDensity.current.fontScale >= 1.5f
        val horizontalPadding = if (maxWidth < 360.dp) 16.dp else 24.dp
        val actionBottomPadding = if (compactHeight) 8.dp else 32.dp
        val maxAvatar = when {
            compactHeight -> 88.dp
            hasIncomingCallBackground -> 0.dp
            else -> 168.dp
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = horizontalPadding)
                .padding(top = if (compactHeight) 12.dp else 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.PhoneCallback,
                    contentDescription = null,
                    tint = palette.contentVariant,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(R.string.recent_type_call_received),
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.contentVariant,
                )
            }

            IncomingIdentity(
                displayName = displayName,
                contactName = contactSnapshot?.name,
                phoneLabel = phoneLabel,
                photo = photo,
                maxAvatarSize = maxAvatar,
                compactHeight = compactHeight,
                palette = palette,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
            )

            if (canReplyWithMessage) {
                Row(
                    modifier = Modifier
                        .padding(bottom = if (compactHeight) 12.dp else 28.dp)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(palette.surface)
                        .clickable(role = Role.Button) { showReplySheet = true }
                        .testTag(REJECT_MESSAGE_BUTTON_TAG)
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Message,
                        contentDescription = null,
                        tint = palette.surfaceContent,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.size(10.dp))
                    Text(
                        text = stringResource(R.string.reject_with_message),
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.surfaceContent,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (callAnswerStyle == "buttons") {
                IncomingButtons(
                    palette = palette,
                    diameter = if (compactHeight) 68.dp else 76.dp,
                    onReject = ::rejectCall,
                    onAnswer = ::answerCall,
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .padding(bottom = actionBottomPadding),
                )
            } else {
                IncomingSlider(
                    displayName = displayName,
                    palette = palette,
                    dragOffset = dragOffset,
                    isDragging = isDragging,
                    onDragOffsetChange = { dragOffset = it },
                    onDraggingChange = { isDragging = it },
                    onAnswer = ::answerCall,
                    onReject = ::rejectCall,
                    modifier = Modifier
                        .widthIn(max = 480.dp)
                        .padding(bottom = actionBottomPadding),
                )
            }
        }

        if (showReplySheet && canReplyWithMessage) {
            RejectWithMessageSheet(
                onSend = ::rejectWithMessage,
                onDismiss = { showReplySheet = false },
            )
        }
    }
}

@Composable
private fun IncomingIdentity(
    displayName: String,
    contactName: String?,
    phoneLabel: String?,
    photo: androidx.compose.ui.graphics.ImageBitmap?,
    maxAvatarSize: Dp,
    compactHeight: Boolean,
    palette: CallPalette,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        val avatarSize = minOf(maxWidth * 0.45f, maxHeight * 0.45f, maxAvatarSize * CALL_AVATAR_FOOTPRINT) / CALL_AVATAR_FOOTPRINT
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (avatarSize >= 64.dp) {
                CallAvatar(
                    size = avatarSize,
                    photo = photo,
                    contactName = contactName,
                    displayName = displayName,
                    isConference = false,
                    pulsing = true,
                    palette = palette,
                    modifier = Modifier.padding(bottom = if (compactHeight) 4.dp else 12.dp),
                )
            }
            Text(
                text = displayName,
                style = if (compactHeight) {
                    MaterialTheme.typography.headlineMedium
                } else {
                    MaterialTheme.typography.displaySmall
                },
                fontWeight = FontWeight.SemiBold,
                color = palette.content,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(horizontal = 8.dp)
                    .semantics { heading() },
            )
            if (phoneLabel != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = phoneLabel,
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.contentVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun IncomingButtons(
    palette: CallPalette,
    diameter: Dp,
    onReject: () -> Unit,
    onAnswer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IncomingButton(
            label = stringResource(R.string.reject),
            icon = Icons.Default.CallEnd,
            color = CallRejectColor,
            palette = palette,
            diameter = diameter,
            onClick = onReject,
            modifier = Modifier.testTag(INCOMING_REJECT_TAG),
        )
        IncomingButton(
            label = stringResource(R.string.answer),
            icon = Icons.Default.Call,
            color = CallAcceptColor,
            palette = palette,
            diameter = diameter,
            onClick = onAnswer,
            modifier = Modifier.testTag(INCOMING_ANSWER_TAG),
        )
    }
}

@Composable
private fun IncomingButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    palette: CallPalette,
    diameter: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        CallRoundAction(
            icon = icon,
            contentDescription = label,
            containerColor = color,
            contentColor = Color.White,
            diameter = diameter,
            onClick = onClick,
            modifier = modifier,
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = label,
            color = palette.content,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

@Composable
private fun IncomingSlider(
    displayName: String,
    palette: CallPalette,
    dragOffset: Float,
    isDragging: Boolean,
    onDragOffsetChange: (Float) -> Unit,
    onDraggingChange: (Boolean) -> Unit,
    onAnswer: () -> Unit,
    onReject: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val trackShape = RoundedCornerShape(40.dp)
    val onSurface = palette.content
    val neutralKnob = if (palette.overImage) Color.White else MaterialTheme.colorScheme.surface
    val neutralKnobIcon = if (palette.overImage) Color.Black else MaterialTheme.colorScheme.onSurface
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    val knobSize = 64.dp
    val knobSizePx = with(LocalDensity.current) { knobSize.toPx() }
    val maxDrag = remember(trackWidthPx, knobSizePx) {
        ((trackWidthPx - knobSizePx) / 2f).coerceAtLeast(0f)
    }
    val animatedOffset by animateFloatAsState(
        targetValue = dragOffset,
        animationSpec = if (isDragging) {
            spring(stiffness = Spring.StiffnessMedium)
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
        },
        label = "knobOffsetAnimation",
    )
    val knobOffset = if (isDragging) dragOffset else animatedOffset
    val rightProgress = if (maxDrag > 0f) (knobOffset / maxDrag).coerceIn(0f, 1f) else 0f
    val leftProgress = if (maxDrag > 0f) (-knobOffset / maxDrag).coerceIn(0f, 1f) else 0f
    val colorProgress = if (maxDrag > 0f) (abs(knobOffset) / (maxDrag * 0.55f)).coerceIn(0f, 1f) else 0f
    val smoothLeft by animateFloatAsState(
        targetValue = leftProgress,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "smoothLeft",
    )
    val smoothRight by animateFloatAsState(
        targetValue = rightProgress,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "smoothRight",
    )
    val smoothColorProgress by animateFloatAsState(
        targetValue = colorProgress,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "smoothColorProgress",
    )
    val knobFraction = if (maxDrag > 0f) {
        ((knobOffset / (maxDrag * 2f)) + 0.5f).coerceIn(0f, 1f)
    } else {
        0.5f
    }
    val animatedKnobFraction by animateFloatAsState(
        targetValue = if (isRtl) 1f - knobFraction else knobFraction,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "knobFraction",
    )
    val rejectTint = lerp(CallRejectColor.copy(alpha = 0.18f), CallRejectColor.copy(alpha = 0.88f), smoothLeft.pow(0.6f))
    val acceptTint = lerp(CallAcceptColor.copy(alpha = 0.18f), CallAcceptColor.copy(alpha = 0.88f), smoothRight.pow(0.6f))
    val startColor = if (isRtl) acceptTint else rejectTint
    val endColor = if (isRtl) rejectTint else acceptTint
    val centerGlowAlpha = 0.12f + 0.24f * smoothColorProgress
    val glowStart = (animatedKnobFraction - 0.18f).coerceIn(0f, 1f)
    val glowEnd = (animatedKnobFraction + 0.18f).coerceIn(0f, 1f)
    val trackBrush = Brush.horizontalGradient(
        colorStops = arrayOf(
            0f to startColor,
            glowStart to startColor.copy(alpha = startColor.alpha * 0.7f),
            animatedKnobFraction to onSurface.copy(alpha = centerGlowAlpha),
            glowEnd to endColor.copy(alpha = endColor.alpha * 0.7f),
            1f to endColor,
        ),
    )
    val answerLabel = stringResource(R.string.answer)
    val rejectLabel = stringResource(R.string.reject)
    val slideDescription = stringResource(R.string.slide_to_answer_or_reject, displayName)
    val draggableState = rememberDraggableState { delta ->
        if (maxDrag > 0f) {
            onDragOffsetChange((dragOffset + delta).coerceIn(-maxDrag, maxDrag))
        }
    }
    val targetKnobColor = if (knobOffset >= 0f) {
        lerp(neutralKnob, CallAcceptColor, smoothColorProgress)
    } else {
        lerp(neutralKnob, CallRejectColor, smoothColorProgress)
    }
    val knobColor by animateColorAsState(
        targetValue = targetKnobColor,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "knobColor",
    )
    val rejectTextAlpha by animateFloatAsState(
        targetValue = (1f - rightProgress).coerceIn(0f, 1f).pow(1.3f),
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "rejectTextAlpha",
    )
    val answerTextAlpha by animateFloatAsState(
        targetValue = (1f - leftProgress).coerceIn(0f, 1f).pow(1.3f),
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "answerTextAlpha",
    )
    val knobScale by animateFloatAsState(
        targetValue = if (abs(knobOffset) > knobSizePx * 0.25f) 1.05f else 1f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "knobScale",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .onSizeChanged { trackWidthPx = it.toSize().width }
            .clip(trackShape)
            .background(palette.surface)
            .background(trackBrush)
            .semantics {
                contentDescription = slideDescription
                customActions = listOf(
                    CustomAccessibilityAction(answerLabel) {
                        onAnswer()
                        true
                    },
                    CustomAccessibilityAction(rejectLabel) {
                        onReject()
                        true
                    },
                )
            }
            .testTag(INCOMING_SLIDER_TAG)
            .draggable(
                state = draggableState,
                orientation = Orientation.Horizontal,
                reverseDirection = isRtl,
                onDragStarted = { onDraggingChange(true) },
                onDragStopped = { velocity ->
                    onDraggingChange(false)
                    if (maxDrag <= 0f) {
                        onDragOffsetChange(0f)
                        return@draggable
                    }
                    val threshold = maxDrag * 0.28f
                    val flung = abs(velocity) > VELOCITY_THRESHOLD_PX
                    when {
                        dragOffset > threshold || (flung && dragOffset > 0f) -> onAnswer()
                        dragOffset < -threshold || (flung && dragOffset < 0f) -> onReject()
                        else -> onDragOffsetChange(0f)
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = rejectLabel,
                color = onSurface.copy(alpha = rejectTextAlpha),
                style = MaterialTheme.typography.labelLarge,
            )
            Text(
                text = answerLabel,
                color = onSurface.copy(alpha = answerTextAlpha),
                style = MaterialTheme.typography.labelLarge,
            )
        }
        Box(
            modifier = Modifier
                .size(knobSize)
                .offset { IntOffset(knobOffset.roundToInt(), 0) }
                .graphicsLayer {
                    scaleX = knobScale
                    scaleY = knobScale
                }
                .shadow(12.dp, CircleShape, clip = false)
                .clip(CircleShape)
                .background(knobColor),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = when {
                    knobOffset > 8f -> Icons.Default.Call
                    knobOffset < -8f -> Icons.Default.CallEnd
                    else -> Icons.AutoMirrored.Filled.PhoneCallback
                },
                contentDescription = null,
                tint = if (abs(knobOffset) > 8f) Color.White else neutralKnobIcon,
                modifier = Modifier.size(28.dp),
            )
        }
    }
}

private const val VELOCITY_THRESHOLD_PX = 700f

internal const val INCOMING_ANSWER_TAG = "incoming_answer"
internal const val INCOMING_REJECT_TAG = "incoming_reject"
internal const val INCOMING_SLIDER_TAG = "incoming_slider"

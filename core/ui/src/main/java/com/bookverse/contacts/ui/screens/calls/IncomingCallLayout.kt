package com.bookverse.contacts.ui.screens.calls

import com.bookverse.contacts.domain.call.CallBackgroundPreset
import com.bookverse.contacts.domain.call.CallerFact
import com.bookverse.contacts.domain.call.IncomingSwipeAction
import com.bookverse.contacts.domain.call.IncomingSwipePolicy
import com.bookverse.contacts.domain.call.RingingPulsePolicy
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.ui.theme.CallAcceptColor
import com.bookverse.contacts.ui.theme.CallRejectColor
import com.bookverse.contacts.ui.theme.CallRingGoldColor
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt

@Composable
fun IncomingCallLayout(
    displayName: String,
    contactName: String?,
    phoneLabel: String?,
    photo: ImageBitmap?,
    backgroundUri: Uri?,
    callAnswerStyle: String,
    canReplyWithMessage: Boolean,
    onReplyWithMessage: () -> Unit,
    onAnswer: () -> Unit,
    onReject: () -> Unit,
    dragOffset: Float,
    isDragging: Boolean,
    onDragOffsetChange: (Float) -> Unit,
    onDraggingChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    photoUri: Uri? = null,
    backgroundPreset: CallBackgroundPreset? = null,
    appearance: IncomingCallAppearance = IncomingCallAppearance(),
    drawBackdrop: Boolean = true,
    callerFacts: List<CallerFact> = emptyList(),
    simLabel: String? = null,
) {
    var backgroundLoadFailed by remember(backgroundUri) { mutableStateOf(false) }
    val hasBackgroundImage = backgroundUri != null && !backgroundLoadFailed
    val hasIncomingCallBackground = hasBackgroundImage || backgroundPreset != null
    val palette = callPalette(overImage = hasIncomingCallBackground, onBlack = isBlackBackdrop(hasBackgroundImage, backgroundPreset))
    CallSystemBars(overBackground = hasIncomingCallBackground)

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        if (drawBackdrop) {
            CallBackdrop(
                imageUri = backgroundUri?.takeIf { hasBackgroundImage },
                onImageFailed = { backgroundLoadFailed = true },
                preset = backgroundPreset,
            )
        }

        val compactHeight = maxHeight < 600.dp || LocalDensity.current.fontScale >= 1.5f
        val horizontalPadding = if (maxWidth < 360.dp) 16.dp else 24.dp
        val actionBottomPadding = if (compactHeight) 8.dp else 32.dp
        val maxAvatar = when {
            compactHeight -> 88.dp
            hasBackgroundImage -> 0.dp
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
            if (simLabel != null) {
                ReceivingSim(
                    label = simLabel,
                    palette = palette,
                    modifier = Modifier.padding(top = if (compactHeight) 4.dp else 8.dp),
                )
            }

            IncomingIdentity(
                displayName = displayName,
                contactName = contactName,
                phoneLabel = phoneLabel,
                photo = photo,
                photoUri = photoUri,
                maxAvatarSize = maxAvatar,
                compactHeight = compactHeight,
                palette = palette,
                nameAtTop = appearance.nameAtTop,
                callerFacts = callerFacts,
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
                        .clickable(role = Role.Button, onClick = onReplyWithMessage)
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

            when (callAnswerStyle) {
                CALL_ANSWER_STYLE_BUTTONS, CALL_ANSWER_STYLE_HOLD -> IncomingButtons(
                    holdToConfirm = callAnswerStyle == CALL_ANSWER_STYLE_HOLD,
                    palette = palette,
                    diameter = if (compactHeight) 68.dp else 76.dp,
                    onReject = onReject,
                    onAnswer = onAnswer,
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .padding(bottom = actionBottomPadding),
                )
                CALL_ANSWER_STYLE_VERTICAL -> IncomingVerticalSlider(
                    displayName = displayName,
                    palette = palette,
                    trackHeight = if (compactHeight) 168.dp else 232.dp,
                    dragOffset = dragOffset,
                    isDragging = isDragging,
                    onDragOffsetChange = onDragOffsetChange,
                    onDraggingChange = onDraggingChange,
                    onAnswer = onAnswer,
                    onReject = onReject,
                    modifier = Modifier.padding(bottom = actionBottomPadding),
                )
                CALL_ANSWER_STYLE_SWIPE -> IncomingSlider(
                    displayName = displayName,
                    palette = palette,
                    dragOffset = dragOffset,
                    isDragging = isDragging,
                    onDragOffsetChange = onDragOffsetChange,
                    onDraggingChange = onDraggingChange,
                    onAnswer = onAnswer,
                    onReject = onReject,
                    modifier = Modifier
                        .widthIn(max = 480.dp)
                        .padding(bottom = actionBottomPadding),
                )
                else -> IncomingRingSlider(
                    displayName = displayName,
                    palette = palette,
                    goldRing = appearance.goldRing,
                    dragOffset = dragOffset,
                    isDragging = isDragging,
                    onDragOffsetChange = onDragOffsetChange,
                    onDraggingChange = onDraggingChange,
                    onAnswer = onAnswer,
                    onReject = onReject,
                    modifier = Modifier
                        .widthIn(max = 420.dp)
                        .padding(bottom = actionBottomPadding + if (compactHeight) 16.dp else 56.dp),
                )
            }
        }
    }
}

@Composable
private fun ReceivingSim(
    label: String,
    palette: CallPalette,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Default.SimCard,
            contentDescription = null,
            tint = palette.contentVariant,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.contentVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag(INCOMING_SIM_TAG),
        )
    }
}

@Composable
private fun IncomingIdentity(
    displayName: String,
    contactName: String?,
    phoneLabel: String?,
    photo: ImageBitmap?,
    photoUri: Uri?,
    maxAvatarSize: Dp,
    compactHeight: Boolean,
    palette: CallPalette,
    nameAtTop: Boolean,
    callerFacts: List<CallerFact>,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = if (nameAtTop) Alignment.TopCenter else Alignment.Center,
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
                    photoUri = photoUri,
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
            if (callerFacts.isNotEmpty()) {
                CallerFacts(
                    facts = callerFacts,
                    palette = palette,
                    modifier = Modifier.padding(start = 8.dp, top = 12.dp, end = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun CallerFacts(
    facts: List<CallerFact>,
    palette: CallPalette,
    modifier: Modifier = Modifier,
) {
    val resources = LocalResources.current
    Column(
        modifier = modifier
            .testTag(INCOMING_CALLER_FACTS_TAG)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        facts.forEach { fact ->
            val isWarning = fact == CallerFact.VerificationFailed
            Text(
                text = fact.text(resources),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isWarning) FontWeight.SemiBold else null,
                color = if (isWarning) palette.content else palette.contentVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun IncomingButtons(
    holdToConfirm: Boolean,
    palette: CallPalette,
    diameter: Dp,
    onReject: () -> Unit,
    onAnswer: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier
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
                holdToConfirm = holdToConfirm,
                onConfirm = onReject,
                modifier = Modifier.testTag(INCOMING_REJECT_TAG),
            )
            IncomingButton(
                label = stringResource(R.string.answer),
                icon = Icons.Default.Call,
                color = CallAcceptColor,
                palette = palette,
                diameter = diameter,
                holdToConfirm = holdToConfirm,
                onConfirm = onAnswer,
                modifier = Modifier.testTag(INCOMING_ANSWER_TAG),
            )
        }
        if (holdToConfirm) {
            Text(
                text = stringResource(R.string.hold_to_answer_or_reject),
                color = palette.contentVariant,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(top = 12.dp)
                    .clearAndSetSemantics {},
            )
        }
    }
}

@Composable
private fun IncomingButton(
    label: String,
    icon: ImageVector,
    color: Color,
    palette: CallPalette,
    diameter: Dp,
    holdToConfirm: Boolean,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        if (holdToConfirm) {
            CallHoldAction(
                icon = icon,
                contentDescription = label,
                containerColor = color,
                contentColor = Color.White,
                ringColor = palette.content,
                diameter = diameter,
                onHeld = onConfirm,
                modifier = modifier,
            )
        } else {
            CallRoundAction(
                icon = icon,
                contentDescription = label,
                containerColor = color,
                contentColor = Color.White,
                diameter = diameter,
                onClick = onConfirm,
                modifier = modifier,
            )
        }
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
    val pulseTime = rememberRingingPulseTime()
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
                onDragStopped = {
                    onDraggingChange(false)
                    when (IncomingSwipePolicy.actionAtEnd(dragOffset, maxDrag)) {
                        IncomingSwipeAction.ANSWER -> onAnswer()
                        IncomingSwipeAction.REJECT -> onReject()
                        null -> onDragOffsetChange(0f)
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
                    val pulse = if (isDragging || abs(knobOffset) > 8f) {
                        1f
                    } else {
                        RingingPulsePolicy.scaleAt(pulseTime.value)
                    }
                    scaleX = knobScale * pulse
                    scaleY = knobScale * pulse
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
                modifier = Modifier
                    .size(28.dp)
            )
        }
    }
}

@Composable
private fun IncomingVerticalSlider(
    displayName: String,
    palette: CallPalette,
    trackHeight: Dp,
    dragOffset: Float,
    isDragging: Boolean,
    onDragOffsetChange: (Float) -> Unit,
    onDraggingChange: (Boolean) -> Unit,
    onAnswer: () -> Unit,
    onReject: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val trackShape = RoundedCornerShape(48.dp)
    val onSurface = palette.content
    val neutralKnob = if (palette.overImage) Color.White else MaterialTheme.colorScheme.surface
    val neutralKnobIcon = if (palette.overImage) Color.Black else MaterialTheme.colorScheme.onSurface

    var trackHeightPx by remember { mutableFloatStateOf(0f) }
    val knobSize = 72.dp
    val knobSizePx = with(LocalDensity.current) { knobSize.toPx() }
    val maxDrag = remember(trackHeightPx, knobSizePx) {
        ((trackHeightPx - knobSizePx) / 2f).coerceAtLeast(0f)
    }
    val animatedOffset by animateFloatAsState(
        targetValue = dragOffset,
        animationSpec = if (isDragging) {
            spring(stiffness = Spring.StiffnessMedium)
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
        },
        label = "verticalKnobOffsetAnimation",
    )
    val knobOffset = if (isDragging) dragOffset else animatedOffset
    val answerProgress = if (maxDrag > 0f) (-knobOffset / maxDrag).coerceIn(0f, 1f) else 0f
    val rejectProgress = if (maxDrag > 0f) (knobOffset / maxDrag).coerceIn(0f, 1f) else 0f
    val colorProgress = if (maxDrag > 0f) (abs(knobOffset) / (maxDrag * 0.55f)).coerceIn(0f, 1f) else 0f
    val smoothColorProgress by animateFloatAsState(
        targetValue = colorProgress,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "verticalColorProgress",
    )
    val acceptTint = lerp(CallAcceptColor.copy(alpha = 0.18f), CallAcceptColor.copy(alpha = 0.88f), answerProgress.pow(0.6f))
    val rejectTint = lerp(CallRejectColor.copy(alpha = 0.18f), CallRejectColor.copy(alpha = 0.88f), rejectProgress.pow(0.6f))
    val trackBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0f to acceptTint,
            0.5f to onSurface.copy(alpha = 0.12f + 0.24f * smoothColorProgress),
            1f to rejectTint,
        ),
    )
    val targetKnobColor = if (knobOffset <= 0f) {
        lerp(neutralKnob, CallAcceptColor, smoothColorProgress)
    } else {
        lerp(neutralKnob, CallRejectColor, smoothColorProgress)
    }
    val knobColor by animateColorAsState(
        targetValue = targetKnobColor,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "verticalKnobColor",
    )
    val knobScale by animateFloatAsState(
        targetValue = if (abs(knobOffset) > knobSizePx * 0.25f) 1.05f else 1f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "verticalKnobScale",
    )
    val answerLabel = stringResource(R.string.answer)
    val rejectLabel = stringResource(R.string.reject)
    val slideDescription = stringResource(R.string.slide_to_answer_or_reject, displayName)
    val pulseTime = rememberRingingPulseTime()
    val draggableState = rememberDraggableState { delta ->
        if (maxDrag > 0f) {
            onDragOffsetChange((dragOffset + delta).coerceIn(-maxDrag, maxDrag))
        }
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = answerLabel,
            color = onSurface.copy(alpha = (1f - rejectProgress).pow(1.3f)),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.clearAndSetSemantics {},
        )
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .width(96.dp)
                .height(trackHeight)
                .onSizeChanged { trackHeightPx = it.toSize().height }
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
                .testTag(INCOMING_VERTICAL_SLIDER_TAG)
                .draggable(
                    state = draggableState,
                    orientation = Orientation.Vertical,
                    onDragStarted = { onDraggingChange(true) },
                    onDragStopped = {
                        onDraggingChange(false)
                        when (IncomingSwipePolicy.actionAtEnd(-dragOffset, maxDrag)) {
                            IncomingSwipeAction.ANSWER -> onAnswer()
                            IncomingSwipeAction.REJECT -> onReject()
                            null -> onDragOffsetChange(0f)
                        }
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(knobSize)
                    .offset { IntOffset(0, knobOffset.roundToInt()) }
                    .graphicsLayer {
                        val pulse = if (isDragging || abs(knobOffset) > 8f) {
                            1f
                        } else {
                            RingingPulsePolicy.scaleAt(pulseTime.value)
                        }
                        scaleX = knobScale * pulse
                        scaleY = knobScale * pulse
                    }
                    .shadow(12.dp, CircleShape, clip = false)
                    .clip(CircleShape)
                    .background(knobColor),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (knobOffset > 8f) Icons.Default.CallEnd else Icons.Default.Call,
                    contentDescription = null,
                    tint = if (abs(knobOffset) > 8f) Color.White else neutralKnobIcon,
                    modifier = Modifier
                        .size(32.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = rejectLabel,
            color = onSurface.copy(alpha = (1f - answerProgress).pow(1.3f)),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}

@Composable
private fun IncomingRingSlider(
    displayName: String,
    palette: CallPalette,
    goldRing: Boolean,
    dragOffset: Float,
    isDragging: Boolean,
    onDragOffsetChange: (Float) -> Unit,
    onDraggingChange: (Boolean) -> Unit,
    onAnswer: () -> Unit,
    onReject: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    val ringSize = 72.dp
    val iconSlot = 48.dp
    val iconSlotPx = with(density) { iconSlot.toPx() }
    val maxDrag = remember(trackWidthPx, iconSlotPx) {
        (trackWidthPx / 2f - iconSlotPx / 2f).coerceAtLeast(0f)
    }
    val animatedOffset by animateFloatAsState(
        targetValue = dragOffset,
        animationSpec = if (isDragging) {
            spring(stiffness = Spring.StiffnessMedium)
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow)
        },
        label = "ringOffsetAnimation",
    )
    val ringOffset = if (isDragging) dragOffset else animatedOffset
    val answerProgress = if (maxDrag > 0f) (ringOffset / maxDrag).coerceIn(0f, 1f) else 0f
    val rejectProgress = if (maxDrag > 0f) (-ringOffset / maxDrag).coerceIn(0f, 1f) else 0f
    val colorProgress = if (maxDrag > 0f) (abs(ringOffset) / (maxDrag * 0.55f)).coerceIn(0f, 1f) else 0f
    val restingRingColor = if (goldRing) CallRingGoldColor else palette.content.copy(alpha = 0.72f)
    val ringColor = if (ringOffset >= 0f) {
        lerp(restingRingColor, CallAcceptColor, colorProgress)
    } else {
        lerp(restingRingColor, CallRejectColor, colorProgress)
    }
    val dropletColor = palette.content
    val dropletAlpha by animateFloatAsState(
        targetValue = if (isDragging || abs(ringOffset) > 1f) 0f else 1f,
        animationSpec = tween(durationMillis = 160),
        label = "ringDropletAlpha",
    )
    val dropletTransition = rememberInfiniteTransition(label = "ringDroplets")
    val dropletProgress = dropletTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1600, easing = LinearEasing)),
        label = "ringDropletProgress",
    )
    val answerLabel = stringResource(R.string.answer)
    val rejectLabel = stringResource(R.string.reject)
    val slideDescription = stringResource(R.string.slide_to_answer_or_reject, displayName)
    val draggableState = rememberDraggableState { delta ->
        if (maxDrag > 0f) {
            onDragOffsetChange((dragOffset + delta).coerceIn(-maxDrag, maxDrag))
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(72.dp)
            .padding(horizontal = 8.dp)
            .onSizeChanged { trackWidthPx = it.toSize().width }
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
            .testTag(INCOMING_RING_SLIDER_TAG)
            .drawBehind {
                if (dropletAlpha <= 0f) return@drawBehind
                val centerX = size.width / 2f
                val ringEdge = ringSize.toPx() / 2f + RING_DROPLET_GAP.toPx()
                val iconEdge = size.width / 2f - iconSlot.toPx()
                if (iconEdge <= ringEdge) return@drawBehind
                repeat(RING_DROPLETS) { index ->
                    val phase = (dropletProgress.value + index.toFloat() / RING_DROPLETS) % 1f
                    val distance = ringEdge + (iconEdge - ringEdge) * phase
                    val radius = RING_DROPLET_MAX_RADIUS.toPx() * (1f - 0.6f * phase)
                    val fade = minOf(phase / 0.15f, 1f) * (1f - phase)
                    val color = dropletColor.copy(alpha = 0.9f * fade * dropletAlpha)
                    drawCircle(color = color, radius = radius, center = Offset(centerX - distance, center.y))
                    drawCircle(color = color, radius = radius, center = Offset(centerX + distance, center.y))
                }
            }
            .draggable(
                state = draggableState,
                orientation = Orientation.Horizontal,
                reverseDirection = isRtl,
                onDragStarted = { onDraggingChange(true) },
                onDragStopped = {
                    onDraggingChange(false)
                    val action = IncomingSwipePolicy.actionAtEnd(
                        towardAnswerOffset = dragOffset,
                        maxDrag = maxDrag,
                        endFraction = IncomingSwipePolicy.FULL_TRAVEL_FRACTION,
                    )
                    when (action) {
                        IncomingSwipeAction.ANSWER -> onAnswer()
                        IncomingSwipeAction.REJECT -> onReject()
                        null -> onDragOffsetChange(0f)
                    }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            RingTarget(
                icon = Icons.Default.CallEnd,
                color = CallRejectColor,
                slot = iconSlot,
                progress = rejectProgress,
                dimmed = answerProgress,
            )
            RingTarget(
                icon = Icons.Default.Call,
                color = CallAcceptColor,
                slot = iconSlot,
                progress = answerProgress,
                dimmed = rejectProgress,
            )
        }
        Canvas(
            modifier = Modifier
                .size(ringSize)
                .offset { IntOffset(ringOffset.roundToInt(), 0) },
        ) {
            val stroke = Stroke(width = RING_STROKE.toPx())
            drawCircle(color = ringColor.copy(alpha = 0.14f * colorProgress))
            drawCircle(
                color = ringColor,
                radius = (size.minDimension - stroke.width) / 2f,
                style = stroke,
            )
            drawCircle(color = ringColor, radius = RING_CENTER_DOT_RADIUS.toPx())
        }
    }
}

@Composable
private fun RingTarget(
    icon: ImageVector,
    color: Color,
    slot: Dp,
    progress: Float,
    dimmed: Float,
) {
    Box(
        modifier = Modifier
            .size(slot)
            .graphicsLayer {
                val scale = 1f + 0.25f * progress
                scaleX = scale
                scaleY = scale
                alpha = 1f - 0.6f * dimmed
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(34.dp),
        )
    }
}

private const val RING_DROPLETS = 2
private val RING_STROKE = 2.5.dp
private val RING_CENTER_DOT_RADIUS = 3.dp
private val RING_DROPLET_GAP = 6.dp
private val RING_DROPLET_MAX_RADIUS = 4.dp

const val CALL_ANSWER_STYLE_SWIPE = "swipe"
const val CALL_ANSWER_STYLE_RING = "ring"
const val CALL_ANSWER_STYLE_VERTICAL = "vertical"
const val CALL_ANSWER_STYLE_BUTTONS = "buttons"
const val CALL_ANSWER_STYLE_HOLD = "hold"
const val CALL_ANSWER_STYLE_DEFAULT = CALL_ANSWER_STYLE_RING

const val INCOMING_ANSWER_TAG = "incoming_answer"
const val INCOMING_CALLER_FACTS_TAG = "incoming_caller_facts"
const val INCOMING_SIM_TAG = "incoming_sim"
const val INCOMING_REJECT_TAG = "incoming_reject"
const val INCOMING_SLIDER_TAG = "incoming_slider"
const val INCOMING_VERTICAL_SLIDER_TAG = "incoming_vertical_slider"
const val INCOMING_RING_SLIDER_TAG = "incoming_ring_slider"
const val REJECT_MESSAGE_BUTTON_TAG = "reject_with_message_button"

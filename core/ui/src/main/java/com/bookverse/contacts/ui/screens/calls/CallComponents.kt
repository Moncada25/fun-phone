package com.bookverse.contacts.ui.screens.calls

import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookverse.contacts.domain.call.CallBackgroundChoice
import com.bookverse.contacts.domain.call.CallBackgroundPolicy
import com.bookverse.contacts.domain.call.CallBackgroundPreset
import com.bookverse.contacts.domain.call.ResolvedCallBackground
import com.bookverse.contacts.settings.CallPreferences
import com.bookverse.contacts.settings.GlobalCallBackgroundStore
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.BluetoothAudio
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hearing
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.domain.call.AudioEndpoint
import com.bookverse.contacts.domain.call.AudioRoute
import com.bookverse.contacts.ui.components.ButtonSheetScaffold
import com.bookverse.contacts.ui.components.ContactAvatarText
import com.bookverse.contacts.ui.components.RadioListRow
import com.bookverse.contacts.ui.theme.GradientScrimColor
import com.bookverse.contacts.utils.ContactDisplay
import com.bookverse.contacts.utils.contactAvatarLabel

@Immutable
data class CallPalette(
    val content: Color,
    val contentVariant: Color,
    val control: Color,
    val controlContent: Color,
    val controlSelected: Color,
    val controlSelectedContent: Color,
    val surface: Color,
    val surfaceContent: Color,
    val overImage: Boolean,
)

@Composable
fun callPalette(overImage: Boolean, onBlack: Boolean = false): CallPalette {
    val colors = MaterialTheme.colorScheme
    return if (overImage) {
        CallPalette(
            content = Color.White,
            contentVariant = Color.White.copy(alpha = 0.8f),
            control = Color.White.copy(alpha = 0.18f),
            controlContent = Color.White,
            controlSelected = Color.White,
            controlSelectedContent = Color.Black,
            surface = if (onBlack) Color.White.copy(alpha = 0.14f) else GradientScrimColor.copy(alpha = 0.55f),
            surfaceContent = Color.White,
            overImage = true,
        )
    } else {
        CallPalette(
            content = colors.onBackground,
            contentVariant = colors.onSurfaceVariant,
            control = colors.surfaceContainerHighest,
            controlContent = colors.onSurface,
            controlSelected = colors.primaryContainer,
            controlSelectedContent = colors.onPrimaryContainer,
            surface = colors.surfaceContainerHigh,
            surfaceContent = colors.onSurface,
            overImage = false,
        )
    }
}

internal fun isBlackBackdrop(hasImage: Boolean, preset: CallBackgroundPreset?): Boolean =
    !hasImage && preset == CallBackgroundPreset.BLACK

fun callBackgroundBrush(preset: CallBackgroundPreset): Brush =
    Brush.linearGradient(colors = preset.colors.map(::Color))

@Composable
fun rememberCallBackground(contactImage: Uri?): ResolvedCallBackground<Uri> {
    val context = LocalContext.current
    val choiceFlow = remember(context) { CallPreferences.callBackground(context) }
    val choice by choiceFlow.collectAsStateWithLifecycle(initialValue = CallBackgroundChoice.None)
    val globalImage by produceState<Uri?>(initialValue = null, choice, context) {
        value = if (choice == CallBackgroundChoice.CustomImage) {
            GlobalCallBackgroundStore(context).resolve()
        } else {
            null
        }
    }
    return remember(contactImage, choice, globalImage) {
        CallBackgroundPolicy.resolve(contactImage, choice, globalImage)
    }
}

@Composable
fun CallBackdrop(
    imageUri: Uri?,
    onImageFailed: () -> Unit,
    modifier: Modifier = Modifier,
    preset: CallBackgroundPreset? = null,
) {
    val colors = MaterialTheme.colorScheme
    val brush = if (preset != null && imageUri == null) {
        callBackgroundBrush(preset)
    } else {
        Brush.verticalGradient(
            colors = listOf(colors.surfaceContainer, colors.background, colors.background),
        )
    }
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(brush),
    ) {
        if (imageUri != null) {
            AsyncImage(
                model = imageUri,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onError = { onImageFailed() },
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                GradientScrimColor.copy(alpha = 0.62f),
                                GradientScrimColor.copy(alpha = 0.38f),
                                GradientScrimColor.copy(alpha = 0.88f),
                            ),
                        ),
                    ),
            )
        }
    }
}

@Composable
fun CallAvatar(
    size: Dp,
    photo: ImageBitmap?,
    contactName: String?,
    displayName: String,
    isConference: Boolean,
    pulsing: Boolean,
    palette: CallPalette,
    modifier: Modifier = Modifier,
    photoUri: Uri? = null,
) {
    val ringColor = palette.content
    val avatarDiameter = size
    val pulseModifier = if (pulsing) {
        val transition = rememberInfiniteTransition(label = "callAvatarPulse")
        val progress = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(durationMillis = 2400, easing = LinearEasing)),
            label = "callAvatarPulseProgress",
        )
        Modifier.drawBehind {
            val avatarRadius = avatarDiameter.toPx() / 2f
            repeat(PULSE_RINGS) { index ->
                val phase = (progress.value + index.toFloat() / PULSE_RINGS) % 1f
                drawCircle(
                    color = ringColor.copy(alpha = 0.16f * (1f - phase)),
                    radius = avatarRadius * (1f + PULSE_GROWTH * phase),
                )
            }
        }
    } else {
        Modifier
    }
    val avatarColor = when {
        isConference || contactName == null -> palette.control
        else -> ContactDisplay.getRandomColor(contactName)
    }
    Box(
        modifier = modifier
            .size(size * CALL_AVATAR_FOOTPRINT)
            .then(pulseModifier),
        contentAlignment = Alignment.Center,
    ) {
        CallAvatarContent(
            size = size,
            photo = photo,
            photoUri = photoUri,
            contactName = contactName,
            displayName = displayName,
            isConference = isConference,
            avatarColor = avatarColor,
            palette = palette,
        )
    }
}

@Composable
private fun CallAvatarContent(
    size: Dp,
    photo: ImageBitmap?,
    photoUri: Uri?,
    contactName: String?,
    displayName: String,
    isConference: Boolean,
    avatarColor: Color,
    palette: CallPalette,
) {
    val density = LocalDensity.current
    var photoUriFailed by remember(photoUri) { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .size(size)
            .shadow(if (palette.overImage) 0.dp else 12.dp, CircleShape, clip = false)
            .clip(CircleShape)
            .background(avatarColor),
        contentAlignment = Alignment.Center,
    ) {
        when {
            photo != null -> Image(
                bitmap = photo,
                contentDescription = stringResource(R.string.contact_photo_description, displayName),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.High,
            )

            photoUri != null && !photoUriFailed -> AsyncImage(
                model = photoUri,
                contentDescription = stringResource(R.string.contact_photo_description, displayName),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.High,
                onError = { photoUriFailed = true },
            )

            isConference -> Icon(
                imageVector = Icons.Default.Groups,
                contentDescription = null,
                tint = palette.controlContent,
                modifier = Modifier.fillMaxSize(0.5f),
            )

            contactName != null -> ContactAvatarText(
                text = contactName.contactAvatarLabel(emptyLabel = ""),
                color = if (avatarColor.luminance() > 0.5f) Color.Black else Color.White,
                fontWeight = FontWeight.SemiBold,
                fontSize = with(density) { (size * 0.4f).toSp() },
                modifier = Modifier.clearAndSetSemantics {},
            )

            else -> Icon(
                imageVector = Icons.Default.Person,
                contentDescription = null,
                tint = palette.controlContent.copy(alpha = 0.72f),
                modifier = Modifier.fillMaxSize(0.56f),
            )
        }
    }
}

@Composable
fun CallControlButton(
    icon: ImageVector,
    label: String,
    palette: CallPalette,
    diameter: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    checked: Boolean? = null,
    highlighted: Boolean = checked == true,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        label = "callControlScale",
    )
    val container by animateColorAsState(
        targetValue = if (highlighted) palette.controlSelected else palette.control,
        label = "callControlContainer",
    )
    val content by animateColorAsState(
        targetValue = if (highlighted) palette.controlSelectedContent else palette.controlContent,
        label = "callControlContent",
    )
    val interaction = if (checked != null) {
        Modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            interactionSource = interactionSource,
            indication = null,
            onValueChange = { onClick() },
        )
    } else {
        Modifier.combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = Role.Button,
            onLongClickLabel = onLongClickLabel,
            onLongClick = onLongClick,
            onClick = onClick,
        )
    }
    Column(
        modifier = modifier
            .widthIn(min = diameter)
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .then(interaction),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(diameter)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .background(container)
                .indication(interactionSource, ripple(color = content)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(diameter * 0.42f),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = palette.content,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun CallRoundAction(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    contentColor: Color,
    diameter: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    elevated: Boolean = true,
    width: Dp = diameter,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        label = "callRoundActionScale",
    )
    val shape = RoundedCornerShape(percent = 50)
    Box(
        modifier = modifier
            .size(width = width, height = diameter)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(if (elevated) 10.dp else 0.dp, shape)
            .clip(shape)
            .background(containerColor)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = contentColor),
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(diameter * 0.42f),
        )
    }
}

@Composable
fun HeldCallCard(
    name: String,
    palette: CallPalette,
    onSwap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val swapLabel = stringResource(R.string.swap)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(palette.surface)
            .clickable(role = Role.Button, onClickLabel = swapLabel, onClick = onSwap)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = Icons.Default.Pause,
            contentDescription = null,
            tint = palette.surfaceContent.copy(alpha = 0.8f),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = palette.surfaceContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.on_hold),
                style = MaterialTheme.typography.bodySmall,
                color = palette.surfaceContent.copy(alpha = 0.75f),
                maxLines = 1,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Default.SwapHoriz,
                contentDescription = null,
                tint = palette.surfaceContent,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = swapLabel,
                style = MaterialTheme.typography.labelLarge,
                color = palette.surfaceContent,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun AudioRouteSheet(
    endpoints: List<AudioEndpoint>,
    currentRoute: AudioRoute,
    currentEndpoint: AudioEndpoint?,
    endpointName: (AudioEndpoint) -> String,
    onSelect: (AudioEndpoint) -> Unit,
    onDismiss: () -> Unit,
) {
    ButtonSheetScaffold(
        title = stringResource(R.string.select_route),
        onDismiss = onDismiss,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            endpoints.forEach { endpoint ->
                val selected = currentRoute == endpoint.route &&
                    (endpoint.identifier == null || currentEndpoint?.identifier == endpoint.identifier)
                RadioListRow(
                    title = endpointName(endpoint),
                    selected = selected,
                    onClick = { onSelect(endpoint) },
                    leadingIcon = audioRouteIcon(endpoint.route),
                )
            }
        }
    }
}

fun audioRouteIcon(route: AudioRoute): ImageVector = when (route) {
    AudioRoute.SPEAKER -> Icons.AutoMirrored.Filled.VolumeUp
    AudioRoute.BLUETOOTH -> Icons.Default.BluetoothAudio
    AudioRoute.EARPIECE -> Icons.Default.PhoneInTalk
    AudioRoute.WIRED -> Icons.Default.Hearing
}

private const val PULSE_RINGS = 2
private const val PULSE_GROWTH = 0.3f
const val CALL_AVATAR_FOOTPRINT = 1f + PULSE_GROWTH
private const val DISABLED_ALPHA = 0.38f

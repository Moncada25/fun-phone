package com.bookverse.contacts.ui.navigation

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.EaseOutElastic
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.settings.TransitionType
import kotlin.math.hypot

@Immutable
internal data class ScreenLayerEffect(
    val alpha: Float = 1f,
    val scale: Float = 1f,
    val rotationY: Float = 0f,
    val rotationZ: Float = 0f,
    val translationXFraction: Float = 0f,
    val pivotX: Float = 0.5f,
    val pivotY: Float = 0.5f,
    val blurFraction: Float = 0f,
    val revealFraction: Float? = null,
) {
    companion object {
        val Identity = ScreenLayerEffect()
    }
}

internal fun screenContentTransform(
    type: TransitionType,
    durationMs: Int,
    direction: Int,
): ContentTransform {
    val forward = direction >= 0
    val sign = if (forward) 1 else -1
    val duration = durationMs.coerceAtLeast(0)
    val lead = duration * 35 / 100
    val trail = duration - lead
    fun <T> standard() = tween<T>(duration, easing = FastOutSlowInEasing)

    return when (type) {
        TransitionType.SCALE ->
            scaleIn(standard()) + fadeIn(standard()) togetherWith
                scaleOut(standard()) + fadeOut(standard())

        TransitionType.SLIDE ->
            slideInHorizontally(standard()) { it * sign } togetherWith
                slideOutHorizontally(standard()) { -it * sign }

        TransitionType.FADE -> fadeIn(standard()) togetherWith fadeOut(standard())

        TransitionType.FLIP,
        TransitionType.CUBE,
        -> EnterTransition.None togetherWith ExitTransition.None

        TransitionType.SHRINK ->
            scaleIn(standard(), initialScale = if (forward) 0.5f else 0f) + fadeIn(standard()) togetherWith
                scaleOut(standard(), targetScale = if (forward) 0f else 0.5f) + fadeOut(standard())

        TransitionType.EXPAND ->
            scaleIn(standard(), initialScale = if (forward) 1.5f else 2f) + fadeIn(standard()) togetherWith
                scaleOut(standard(), targetScale = if (forward) 2f else 1.5f) + fadeOut(standard())

        TransitionType.ELASTIC ->
            scaleIn(tween(duration, easing = EaseOutElastic), initialScale = 0.6f) +
                fadeIn(tween(lead, easing = LinearEasing)) togetherWith
                scaleOut(tween(lead, easing = FastOutLinearInEasing), targetScale = 0.85f) +
                fadeOut(tween(lead, easing = LinearEasing))

        TransitionType.CIRCLE_REVEAL -> withZIndex(
            forward = forward,
            transform = if (forward) {
                EnterTransition.None togetherWith scaleOut(standard(), targetScale = 0.94f)
            } else {
                scaleIn(standard(), initialScale = 0.94f) togetherWith ExitTransition.None
            },
        )

        TransitionType.ROTATE ->
            slideInHorizontally(standard()) { it / 4 * sign } + fadeIn(standard()) togetherWith
                slideOutHorizontally(standard()) { -it / 4 * sign } + fadeOut(standard())

        TransitionType.ZOOM_BLUR ->
            scaleIn(standard(), initialScale = if (forward) 1.2f else 0.8f) + fadeIn(standard()) togetherWith
                scaleOut(standard(), targetScale = if (forward) 0.8f else 1.2f) + fadeOut(standard())

        TransitionType.WAVE ->
            slideInVertically(standard()) { it / 3 * sign } +
                slideInHorizontally(standard()) { -it / 3 * sign } +
                fadeIn(standard()) togetherWith
                slideOutVertically(standard()) { -it / 3 * sign } +
                slideOutHorizontally(standard()) { it / 3 * sign } +
                fadeOut(standard())

        TransitionType.SHARED_AXIS ->
            slideInHorizontally(standard()) { it / 10 * sign } +
                fadeIn(tween(trail, delayMillis = lead, easing = LinearOutSlowInEasing)) togetherWith
                slideOutHorizontally(standard()) { -it / 10 * sign } +
                fadeOut(tween(lead, easing = FastOutLinearInEasing))

        TransitionType.FADE_THROUGH ->
            fadeIn(tween(trail, delayMillis = lead, easing = LinearOutSlowInEasing)) +
                scaleIn(tween(trail, delayMillis = lead, easing = LinearOutSlowInEasing), initialScale = 0.92f) togetherWith
                fadeOut(tween(lead, easing = FastOutLinearInEasing))

        TransitionType.STACK -> withZIndex(
            forward = forward,
            transform = if (forward) {
                slideInHorizontally(standard()) { it } togetherWith
                    scaleOut(standard(), targetScale = 0.92f) + fadeOut(standard(), targetAlpha = 0.4f)
            } else {
                scaleIn(standard(), initialScale = 0.92f) + fadeIn(standard(), initialAlpha = 0.4f) togetherWith
                    slideOutHorizontally(standard()) { it }
            },
        )
    }
}

private fun withZIndex(forward: Boolean, transform: ContentTransform): ContentTransform = transform.apply {
    targetContentZIndex = if (forward) 1f else -1f
}

internal fun screenLayerEffect(
    type: TransitionType,
    visibility: Float,
    entering: Boolean,
    direction: Int,
): ScreenLayerEffect {
    val sign = if (direction >= 0) 1f else -1f
    val shown = easedVisibility(visibility, entering)
    val hidden = 1f - shown
    return when (type) {
        TransitionType.FLIP -> {
            val half = ((visibility - 0.5f) * 2f).coerceIn(0f, 1f)
            val turned = 1f - FastOutSlowInEasing.transform(half)
            ScreenLayerEffect(
                alpha = if (visibility < 0.5f) 0f else 1f,
                scale = 1f - 0.08f * turned,
                rotationY = (if (entering) -sign else sign) * 90f * turned,
            )
        }

        TransitionType.CUBE -> {
            val edgeSign = if (entering) sign else -sign
            ScreenLayerEffect(
                rotationY = edgeSign * 90f * hidden,
                translationXFraction = edgeSign * hidden,
                pivotX = if (edgeSign > 0f) 0f else 1f,
            )
        }

        TransitionType.ROTATE -> ScreenLayerEffect(
            rotationZ = (if (entering) sign else -sign) * 10f * hidden,
            pivotY = 1f,
        )

        TransitionType.ZOOM_BLUR -> ScreenLayerEffect(blurFraction = hidden)

        TransitionType.CIRCLE_REVEAL ->
            if (entering == direction >= 0) ScreenLayerEffect(revealFraction = shown) else ScreenLayerEffect.Identity

        else -> ScreenLayerEffect.Identity
    }
}

private fun easedVisibility(visibility: Float, entering: Boolean): Float {
    val value = visibility.coerceIn(0f, 1f)
    return if (entering) {
        FastOutSlowInEasing.transform(value)
    } else {
        1f - FastOutSlowInEasing.transform(1f - value)
    }
}

@Composable
internal fun ScreenTransitionLayer(
    visibilityScope: AnimatedVisibilityScope,
    type: TransitionType,
    durationMs: Int,
    direction: Int,
    content: @Composable () -> Unit,
) {
    val transition = visibilityScope.transition
    val visibility by transition.animateFloat(
        transitionSpec = { tween(durationMs.coerceAtLeast(0), easing = LinearEasing) },
        label = "screenTransitionVisibility",
    ) { state -> if (state == EnterExitState.Visible) 1f else 0f }

    Box(
        modifier = Modifier.graphicsLayer {
            val effect = screenLayerEffect(
                type = type,
                visibility = visibility,
                entering = transition.targetState == EnterExitState.Visible,
                direction = direction,
            )
            alpha = effect.alpha
            scaleX = effect.scale
            scaleY = effect.scale
            rotationY = effect.rotationY
            rotationZ = effect.rotationZ
            translationX = effect.translationXFraction * size.width
            transformOrigin = TransformOrigin(effect.pivotX, effect.pivotY)
            cameraDistance = CAMERA_DISTANCE * density
            val blurRadius = effect.blurFraction * MAX_BLUR.toPx()
            renderEffect = if (blurRadius > 0.5f) BlurEffect(blurRadius, blurRadius, TileMode.Decal) else null
            val reveal = effect.revealFraction
            clip = reveal != null && reveal < 1f
            shape = if (reveal != null) CircleRevealShape(reveal) else RectangleShape
        },
        propagateMinConstraints = true,
    ) {
        content()
    }
}

private class CircleRevealShape(private val fraction: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val radius = hypot(size.width, size.height) / 2f * fraction.coerceIn(0f, 1f)
        return Outline.Generic(Path().apply { addOval(Rect(size.center, radius)) })
    }
}

private const val CAMERA_DISTANCE = 12f
private val MAX_BLUR = 24.dp

package com.bookverse.contacts.ui.screens.calls

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.bookverse.contacts.domain.call.RingingPulsePolicy

@Composable
internal fun rememberRingingPulseTime(): State<Float> {
    val transition = rememberInfiniteTransition(label = "ringingPulse")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = RingingPulsePolicy.CYCLE_MS,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = RingingPulsePolicy.CYCLE_MS.toInt(), easing = LinearEasing),
        ),
        label = "ringingPulseTime",
    )
}

internal fun Modifier.ringingPulse(
    time: State<Float>,
    strength: Float = 1f,
): Modifier = graphicsLayer {
    val scale = RingingPulsePolicy.scaleAt(time.value, strength)
    scaleX = scale
    scaleY = scale
}

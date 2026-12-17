package com.bookverse.contacts.ui.screens.calls

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import com.bookverse.contacts.domain.call.RingingWigglePolicy

@Composable
internal fun rememberRingingWiggleTime(): State<Float> {
    val transition = rememberInfiniteTransition(label = "ringingWiggle")
    return transition.animateFloat(
        initialValue = 0f,
        targetValue = RingingWigglePolicy.CYCLE_MS,
        animationSpec = infiniteRepeatable(
            tween(durationMillis = RingingWigglePolicy.CYCLE_MS.toInt(), easing = LinearEasing),
        ),
        label = "ringingWiggleTime",
    )
}

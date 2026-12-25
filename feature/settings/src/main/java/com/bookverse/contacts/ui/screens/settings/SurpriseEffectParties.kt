package com.bookverse.contacts.ui.screens.settings

import com.bookverse.contacts.settings.SurpriseEffect
import nl.dionsegijn.konfetti.core.Angle
import nl.dionsegijn.konfetti.core.Party
import nl.dionsegijn.konfetti.core.Position
import nl.dionsegijn.konfetti.core.Rotation
import nl.dionsegijn.konfetti.core.Spread
import nl.dionsegijn.konfetti.core.emitter.Emitter
import nl.dionsegijn.konfetti.core.emitter.EmitterConfig
import nl.dionsegijn.konfetti.core.models.Shape
import nl.dionsegijn.konfetti.core.models.Size

internal const val SURPRISE_EFFECT_DURATION_MILLIS = 6_000L

internal fun surpriseParties(effect: SurpriseEffect, heart: Shape, star: Shape): List<Party> = when (effect) {
    SurpriseEffect.CONFETTI -> confettiParties()
    SurpriseEffect.FIREWORKS -> fireworksParties()
    SurpriseEffect.HEARTS -> heartsParties(heart)
    SurpriseEffect.STARS -> starsParties(star)
    SurpriseEffect.RANDOM -> surpriseParties(effect.resolve(), heart, star)
}

private val TopEdge = Position.Relative(0.0, 0.0).between(Position.Relative(1.0, 0.0))
private val BottomEdge = Position.Relative(0.0, 1.0).between(Position.Relative(1.0, 1.0))
private const val UP_AND_RIGHT = 300
private const val UP_AND_LEFT = 240

private fun emit(amount: Int, millis: Long): EmitterConfig =
    Emitter(duration = millis).perSecond((amount * 1_000L / millis).toInt())

private fun confettiParties(): List<Party> {
    val cannon = Party(
        spread = 50,
        speed = 30f,
        maxSpeed = 85f,
        damping = 0.9f,
        size = listOf(Size.MEDIUM, Size.LARGE, Size(sizeInDp = 12, mass = 6f)),
        colors = ConfettiColors,
        shapes = listOf(Shape.Square, Shape.Circle, Shape.Rectangle(0.4f)),
        timeToLive = 2_600L,
        emitter = emit(amount = 160, millis = 500),
    )
    return listOf(
        cannon.copy(angle = UP_AND_RIGHT, position = Position.Relative(0.0, 0.8)),
        cannon.copy(angle = UP_AND_LEFT, position = Position.Relative(1.0, 0.8)),
        cannon.copy(
            angle = Angle.BOTTOM,
            spread = 40,
            speed = 4f,
            maxSpeed = 14f,
            damping = 0.95f,
            size = listOf(Size.MEDIUM, Size.LARGE),
            position = TopEdge,
            delay = 300,
            emitter = emit(amount = 240, millis = 1_600),
        ),
    )
}

private data class FireworkBurst(val x: Double, val y: Double, val delayMillis: Int, val colors: List<Int>)

private fun fireworksParties(): List<Party> = listOf(
    FireworkBurst(0.5, 0.3, 0, GoldColors),
    FireworkBurst(0.22, 0.45, 450, PinkColors),
    FireworkBurst(0.78, 0.25, 850, BlueColors),
    FireworkBurst(0.35, 0.18, 1_300, GreenColors),
    FireworkBurst(0.7, 0.5, 1_750, GoldColors + PinkColors),
).map { burst ->
    Party(
        spread = Spread.ROUND,
        speed = 4f,
        maxSpeed = 34f,
        damping = 0.9f,
        size = listOf(Size.SMALL, Size.MEDIUM),
        colors = burst.colors,
        shapes = listOf(Shape.Circle),
        timeToLive = 1_100L,
        position = Position.Relative(burst.x, burst.y),
        delay = burst.delayMillis,
        rotation = Rotation.disabled(),
        emitter = emit(amount = 90, millis = 100),
    )
}

private fun heartsParties(heart: Shape): List<Party> = listOf(
    Party(
        angle = Angle.TOP,
        spread = 40,
        speed = 6f,
        maxSpeed = 13f,
        damping = 0.985f,
        size = listOf(16, 22, 28).map { Size(sizeInDp = it, mass = 60f) },
        colors = PinkColors,
        shapes = listOf(heart),
        timeToLive = 2_400L,
        position = BottomEdge,
        rotation = Rotation.disabled(),
        emitter = emit(amount = 110, millis = 1_600),
    ),
)

private fun starsParties(star: Shape): List<Party> {
    val fountain = Party(
        angle = Angle.TOP,
        spread = 70,
        speed = 40f,
        maxSpeed = 95f,
        damping = 0.9f,
        size = listOf(Size(sizeInDp = 12), Size(sizeInDp = 16, mass = 6f), Size(sizeInDp = 22, mass = 7f)),
        colors = GoldColors,
        shapes = listOf(star),
        timeToLive = 2_600L,
        position = Position.Relative(0.5, 1.0),
        emitter = emit(amount = 130, millis = 700),
    )
    return listOf(
        fountain,
        fountain.copy(
            angle = Angle.BOTTOM,
            spread = 30,
            speed = 4f,
            maxSpeed = 12f,
            damping = 0.95f,
            timeToLive = 2_400L,
            position = TopEdge,
            delay = 500,
            emitter = emit(amount = 90, millis = 1_500),
        ),
    )
}

private val GoldColors = listOf(0xFFFFC107, 0xFFFFB300, 0xFFFF9800, 0xFFFFD54F).map(Long::toInt)
private val PinkColors = listOf(0xFFE91E63, 0xFFF44336, 0xFFFF4081, 0xFFEC407A).map(Long::toInt)
private val BlueColors = listOf(0xFF2196F3, 0xFF00BCD4, 0xFF3F51B5, 0xFF7C4DFF).map(Long::toInt)
private val GreenColors = listOf(0xFF4CAF50, 0xFF8BC34A, 0xFF009688, 0xFF00C853).map(Long::toInt)
private val ConfettiColors = GoldColors + PinkColors + BlueColors + GreenColors

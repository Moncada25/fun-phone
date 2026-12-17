package com.bookverse.contacts.domain.call

import kotlin.math.PI
import kotlin.math.sin

object RingingPulsePolicy {
    const val CYCLE_MS = 1500f
    const val BEAT_MS = 320f
    const val MAX_LIFT = 0.1f
    const val SECOND_BEAT_STRENGTH = 0.55f
    const val SUBTLE_STRENGTH = 0.4f

    fun scaleAt(
        timeMs: Float,
        strength: Float = 1f,
    ): Float {
        val time = timeMs.mod(CYCLE_MS)
        val beat = when {
            time < BEAT_MS -> bump(time)
            time < BEAT_MS * 2f -> SECOND_BEAT_STRENGTH * bump(time - BEAT_MS)
            else -> 0f
        }
        return 1f + MAX_LIFT * strength * beat
    }

    private fun bump(time: Float): Float {
        val wave = sin(PI.toFloat() * time / BEAT_MS)
        return wave * wave
    }
}

package com.bookverse.contacts.domain.call

import kotlin.math.PI
import kotlin.math.sin

object RingingWigglePolicy {
    const val CYCLE_MS = 1600f
    const val SHAKE_MS = 480f
    const val MAX_ANGLE_DEGREES = 12f
    const val MAX_SCALE_LIFT = 0.08f
    private const val SWING_PERIOD_MS = 160f

    fun angleAt(timeMs: Float): Float {
        val time = timeMs.mod(CYCLE_MS)
        if (time >= SHAKE_MS) return 0f
        return MAX_ANGLE_DEGREES * envelope(time) * sin(2f * PI.toFloat() * time / SWING_PERIOD_MS)
    }

    fun scaleAt(timeMs: Float): Float {
        val time = timeMs.mod(CYCLE_MS)
        if (time >= SHAKE_MS) return 1f
        return 1f + MAX_SCALE_LIFT * envelope(time)
    }

    private fun envelope(time: Float): Float = sin(PI.toFloat() * time / SHAKE_MS)
}

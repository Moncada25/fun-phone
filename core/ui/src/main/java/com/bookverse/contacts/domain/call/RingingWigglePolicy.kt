package com.bookverse.contacts.domain.call

import kotlin.math.PI
import kotlin.math.sin

object RingingWigglePolicy {
    const val CYCLE_MS = 1600f
    const val SHAKE_MS = 480f
    const val MAX_ANGLE_DEGREES = 14f
    private const val SHAKE_PERIOD_MS = 120f

    fun angleAt(timeMs: Float): Float {
        val time = timeMs.mod(CYCLE_MS)
        if (time >= SHAKE_MS) return 0f
        val damping = 1f - time / SHAKE_MS
        return MAX_ANGLE_DEGREES * damping * sin(2f * PI.toFloat() * time / SHAKE_PERIOD_MS)
    }
}

package com.bookverse.contacts.domain.call

import kotlin.math.abs
import kotlin.math.sqrt

class FlipToSilenceDetector {
    private var gravity: FloatArray? = null
    private var lastNanos = 0L
    private var seenFaceUp = false
    private var faceDownSinceNanos: Long? = null
    private var finished = false

    fun onAcceleration(x: Float, y: Float, z: Float, timestampNanos: Long): Boolean {
        if (finished) return false
        val (gravityX, gravityY, gravityZ) = smooth(x, y, z, timestampNanos)
        val force = sqrt(gravityX * gravityX + gravityY * gravityY + gravityZ * gravityZ)
        val faceDown = force in STEADY_FORCE &&
            gravityZ <= FACE_DOWN_Z && abs(gravityX) <= MAX_TILT && abs(gravityY) <= MAX_TILT
        if (!faceDown) {
            if (gravityZ >= NOT_FACE_DOWN_Z) seenFaceUp = true
            faceDownSinceNanos = null
            return false
        }
        if (!seenFaceUp) return false
        val since = faceDownSinceNanos ?: timestampNanos.also { faceDownSinceNanos = it }
        finished = timestampNanos - since >= HOLD_NANOS
        return finished
    }

    private fun smooth(x: Float, y: Float, z: Float, timestampNanos: Long): FloatArray {
        val sample = floatArrayOf(x, y, z)
        val previous = gravity
        val elapsed = (timestampNanos - lastNanos).coerceAtLeast(0L).toFloat()
        val weight = elapsed / (SMOOTHING_NANOS + elapsed)
        val smoothed = if (previous == null) {
            sample
        } else {
            FloatArray(sample.size) { axis -> previous[axis] + weight * (sample[axis] - previous[axis]) }
        }
        gravity = smoothed
        lastNanos = timestampNanos
        return smoothed
    }

    private companion object {
        val STEADY_FORCE = 8f..12f
        const val FACE_DOWN_Z = -8f
        const val NOT_FACE_DOWN_Z = -5f
        const val MAX_TILT = 4f
        const val SMOOTHING_NANOS = 100_000_000f
        const val HOLD_NANOS = 300_000_000L
    }
}

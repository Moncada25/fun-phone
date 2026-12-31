package com.bookverse.contacts.domain.call

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FlipToSilenceDetectorTest {
    private val detector = FlipToSilenceDetector()
    private var clockMillis = 0L

    private fun hold(
        millis: Long,
        z: Float,
        y: Float = 0.3f,
        noise: Float = 0f,
    ): Long? {
        val end = clockMillis + millis
        var silencedAt: Long? = null
        var sign = 1
        while (clockMillis < end) {
            clockMillis += SAMPLE_MILLIS
            sign = -sign
            val shake = sign * noise
            if (detector.onAcceleration(0.2f + shake, y + shake, z + shake, clockMillis * 1_000_000)) {
                assertNull("It must silence only once", silencedAt)
                silencedAt = clockMillis
            }
        }
        return silencedAt
    }

    @Test
    fun silencesOnceSoonAfterThePhoneIsTurnedFaceDown() {
        assertNull(hold(1_000, z = 9.8f))
        assertNull(hold(300, z = 0f, y = 9.8f))
        val turnedAt = clockMillis

        val silencedAt = checkNotNull(hold(2_000, z = -9.8f))

        assertTrue(silencedAt - turnedAt < 1_000)
        assertNull(hold(1_000, z = 9.8f))
        assertNull(hold(2_000, z = -9.8f))
    }

    @Test
    fun theVibrationOfTheRingerDoesNotHideTheTurn() {
        assertNull(hold(1_000, z = 9.8f, noise = 4f))

        assertNotNull(hold(2_000, z = -9.8f, noise = 4f))
    }

    @Test
    fun aPhoneThatWasAlreadyFaceDownKeepsRinging() {
        assertNull(hold(10_000, z = -9.8f))
        assertNull(hold(5_000, z = -9.8f, noise = 4f))
    }

    @Test
    fun aQuickTurnDoesNotSilence() {
        assertNull(hold(1_000, z = 9.8f))
        assertNull(hold(240, z = -9.8f))
        assertNull(hold(1_000, z = 9.8f))
    }

    @Test
    fun aPhoneUpsideDownInAPocketDoesNotSilence() {
        assertNull(hold(500, z = 9.8f))
        assertNull(hold(5_000, z = -3f, y = -9.3f))
    }

    @Test
    fun aFallingPhoneDoesNotSilence() {
        assertNull(hold(500, z = 9.8f))
        assertNull(hold(1_000, z = 0f, y = 0f))
        assertFalse(detector.onAcceleration(0f, 0f, -30f, (clockMillis + SAMPLE_MILLIS) * 1_000_000))
    }

    private companion object {
        const val SAMPLE_MILLIS = 60L
    }
}

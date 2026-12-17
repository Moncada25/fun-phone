package com.bookverse.contacts.domain.call

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class RingingWigglePolicyTest {
    @Test
    fun startsAndEndsEachShakeAtRest() {
        assertEquals(0f, RingingWigglePolicy.angleAt(0f), 0.001f)
        assertEquals(1f, RingingWigglePolicy.scaleAt(0f), 0.001f)
        assertEquals(0f, RingingWigglePolicy.angleAt(RingingWigglePolicy.SHAKE_MS - 0.5f), 0.1f)
        assertEquals(1f, RingingWigglePolicy.scaleAt(RingingWigglePolicy.SHAKE_MS - 0.5f), 0.01f)
    }

    @Test
    fun swingsBothWaysWhileRinging() {
        val angles = (0..480 step 5).map { RingingWigglePolicy.angleAt(it.toFloat()) }

        assertTrue(angles.any { it > 6f })
        assertTrue(angles.any { it < -6f })
    }

    @Test
    fun movesSmoothlyWithoutJumps() {
        val angles = (0..1600).map { RingingWigglePolicy.angleAt(it.toFloat()) }

        assertTrue(angles.zipWithNext().all { (a, b) -> abs(b - a) < 1f })
    }

    @Test
    fun staysWithinTheMaximumTiltAndLift() {
        (0..3200).forEach { time ->
            assertTrue(abs(RingingWigglePolicy.angleAt(time.toFloat())) <= RingingWigglePolicy.MAX_ANGLE_DEGREES)
            assertTrue(RingingWigglePolicy.scaleAt(time.toFloat()) <= 1f + RingingWigglePolicy.MAX_SCALE_LIFT)
        }
    }

    @Test
    fun restsUntilTheNextCycleAndRepeats() {
        listOf(500f, 800f, 1200f, 1599f).forEach { time ->
            assertEquals(0f, RingingWigglePolicy.angleAt(time), 0.001f)
            assertEquals(1f, RingingWigglePolicy.scaleAt(time), 0.001f)
        }
        assertEquals(
            RingingWigglePolicy.angleAt(100f),
            RingingWigglePolicy.angleAt(100f + RingingWigglePolicy.CYCLE_MS),
            0.001f,
        )
    }
}

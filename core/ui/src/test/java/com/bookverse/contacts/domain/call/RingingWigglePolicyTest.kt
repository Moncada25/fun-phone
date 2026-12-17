package com.bookverse.contacts.domain.call

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class RingingWigglePolicyTest {
    @Test
    fun startsAtRest() {
        assertEquals(0f, RingingWigglePolicy.angleAt(0f), 0.001f)
    }

    @Test
    fun shakesBothWaysAtTheStartOfEachCycle() {
        val angles = (0..480 step 10).map { RingingWigglePolicy.angleAt(it.toFloat()) }

        assertTrue(angles.any { it > 5f })
        assertTrue(angles.any { it < -5f })
    }

    @Test
    fun neverExceedsTheMaximumAngle() {
        val angles = (0..3200).map { RingingWigglePolicy.angleAt(it.toFloat()) }

        assertTrue(angles.all { abs(it) <= RingingWigglePolicy.MAX_ANGLE_DEGREES })
    }

    @Test
    fun restsUntilTheNextCycle() {
        listOf(480f, 800f, 1200f, 1599f).forEach { time ->
            assertEquals(0f, RingingWigglePolicy.angleAt(time), 0.001f)
        }
    }

    @Test
    fun repeatsEveryCycle() {
        assertEquals(
            RingingWigglePolicy.angleAt(100f),
            RingingWigglePolicy.angleAt(100f + RingingWigglePolicy.CYCLE_MS),
            0.001f,
        )
    }
}

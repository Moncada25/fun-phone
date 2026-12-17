package com.bookverse.contacts.domain.call

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class RingingPulsePolicyTest {
    private val beat = RingingPulsePolicy.BEAT_MS

    @Test
    fun startsAtRest() {
        assertEquals(1f, RingingPulsePolicy.scaleAt(0f), 0.001f)
    }

    @Test
    fun beatsTwiceWithASofterSecondBeat() {
        val first = RingingPulsePolicy.scaleAt(beat / 2f)
        val between = RingingPulsePolicy.scaleAt(beat)
        val second = RingingPulsePolicy.scaleAt(beat * 1.5f)

        assertEquals(1f + RingingPulsePolicy.MAX_LIFT, first, 0.001f)
        assertEquals(1f, between, 0.001f)
        assertTrue(second > 1.03f)
        assertTrue(second < first)
    }

    @Test
    fun restsUntilTheNextCycleAndRepeats() {
        listOf(beat * 2f, 900f, 1200f, 1499f).forEach { time ->
            assertEquals(1f, RingingPulsePolicy.scaleAt(time), 0.001f)
        }
        assertEquals(
            RingingPulsePolicy.scaleAt(100f),
            RingingPulsePolicy.scaleAt(100f + RingingPulsePolicy.CYCLE_MS),
            0.001f,
        )
    }

    @Test
    fun movesSmoothlyAndNeverShrinks() {
        val scales = (0..1500).map { RingingPulsePolicy.scaleAt(it.toFloat()) }

        assertTrue(scales.all { it >= 1f && it <= 1f + RingingPulsePolicy.MAX_LIFT + 0.001f })
        assertTrue(scales.zipWithNext().all { (a, b) -> abs(b - a) < 0.002f })
    }

    @Test
    fun aSubtleStrengthKeepsTheRhythmWithLessLift() {
        val full = RingingPulsePolicy.scaleAt(beat / 2f)
        val subtle = RingingPulsePolicy.scaleAt(beat / 2f, RingingPulsePolicy.SUBTLE_STRENGTH)

        assertEquals(1f + RingingPulsePolicy.MAX_LIFT * RingingPulsePolicy.SUBTLE_STRENGTH, subtle, 0.001f)
        assertTrue(subtle < full)
    }
}

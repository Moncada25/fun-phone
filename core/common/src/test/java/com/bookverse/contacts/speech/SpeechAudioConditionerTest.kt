package com.bookverse.contacts.speech

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

class SpeechAudioConditionerTest {
    @Test
    fun vocalBandFilterRemovesBassAndKeepsTheVoiceBand() {
        val bass = filteredLevel(frequency = 60.0)
        val voice = filteredLevel(frequency = 1000.0)
        val cymbals = filteredLevel(frequency = 7500.0)

        assertTrue("bass $bass", bass < 0.05)
        assertEquals(0.5 / sqrt(2.0), voice, 0.02)
        assertTrue("cymbals $cymbals", cymbals < voice * 0.5)
    }

    @Test
    fun levelerLiftsQuietAudioTowardsTheTarget() {
        val leveler = SpeechLeveler()
        var level = 0.0
        repeat(80) { level = rms(tone(1000.0, amplitude = 0.02).also { leveler.process(it, it.size) }) }

        assertEquals(SpeechLeveler.TARGET_LEVEL, level, 0.02)
    }

    @Test
    fun levelerPullsLoudMusicDownWithoutClipping() {
        val leveler = SpeechLeveler()
        var block = DoubleArray(0)
        repeat(80) { block = tone(1000.0, amplitude = 1.0).also { leveler.process(it, it.size) } }

        assertTrue(block.all { abs(it) <= SpeechLeveler.CEILING })
        assertEquals(SpeechLeveler.TARGET_LEVEL, rms(block), 0.02)
    }

    @Test
    fun levelerDoesNotAmplifySilence() {
        val leveler = SpeechLeveler()
        repeat(80) { tone(1000.0, amplitude = 0.001).also { leveler.process(it, it.size) } }

        assertEquals(1.0, leveler.gain, 0.0)
    }

    @Test
    fun conditionerTamesFullScaleMusicIntoAUsableLevel() {
        val conditioner = SpeechAudioConditioner(SAMPLE_RATE)
        var block = ShortArray(0)
        repeat(60) { index ->
            block = ShortArray(BLOCK) {
                (sin(2 * PI * 800.0 * (it + index * BLOCK) / SAMPLE_RATE) * Short.MAX_VALUE).toInt().toShort()
            }
            conditioner.process(block, BLOCK)
        }
        val level = sqrt(block.sumOf { (it / 32768.0) * (it / 32768.0) } / BLOCK)

        assertEquals(SpeechLeveler.TARGET_LEVEL, level, 0.02)
    }

    private fun filteredLevel(frequency: Double): Double {
        val filter = VocalBandFilter(SAMPLE_RATE)
        var level = 0.0
        repeat(10) { block ->
            val samples = tone(frequency, amplitude = 0.5, offset = block * BLOCK)
            filter.process(samples, samples.size)
            level = rms(samples)
        }
        return level
    }

    private fun tone(frequency: Double, amplitude: Double, offset: Int = 0) =
        DoubleArray(BLOCK) { amplitude * sin(2 * PI * frequency * (it + offset) / SAMPLE_RATE) }

    private fun rms(samples: DoubleArray) = sqrt(samples.sumOf { it * it } / samples.size)

    private companion object {
        const val SAMPLE_RATE = 16_000
        const val BLOCK = 1600
    }
}

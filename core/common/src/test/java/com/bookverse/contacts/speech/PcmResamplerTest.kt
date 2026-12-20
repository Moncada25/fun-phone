package com.bookverse.contacts.speech

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.sqrt

class PcmResamplerTest {
    @Test
    fun keepsAudioUntouchedWhenRatesMatch() {
        val resampler = PcmResampler(sourceRate = 16_000, channels = 1, targetRate = 16_000)
        val first = ShortArray(100) { (it * 10).toShort() }
        val second = ShortArray(100) { (1000 + it * 10).toShort() }

        val output = resampler.process(first, first.size) + resampler.process(second, second.size)

        assertArrayEquals((first + second).copyOf(199), output)
    }

    @Test
    fun convertsStereoRecordingsToSixteenKilohertzMono() {
        val resampler = PcmResampler(sourceRate = 44_100, channels = 2, targetRate = 16_000)
        val blocks = 20
        val frames = 4_410
        var total = 0
        var last = ShortArray(0)
        repeat(blocks) { block ->
            val interleaved = ShortArray(frames * 2) { index ->
                val frame = block * frames + index / 2
                (sin(2 * PI * 1000.0 * frame / 44_100) * 16_000).toInt().toShort()
            }
            last = resampler.process(interleaved, interleaved.size)
            total += last.size
        }
        val level = sqrt(last.sumOf { (it / 32768.0) * (it / 32768.0) } / last.size)

        assertEquals(blocks * frames * 16_000 / 44_100, total, 2)
        assertEquals(16_000 / 32768.0 / sqrt(2.0), level, 0.02)
    }

    private fun assertEquals(expected: Int, actual: Int, tolerance: Int) {
        if (abs(expected - actual) > tolerance) throw AssertionError("expected $expected but was $actual")
    }
}

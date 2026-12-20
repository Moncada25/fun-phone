package com.bookverse.contacts.speech

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

internal class SpeechAudioConditioner(sampleRate: Int) {
    private val filter = VocalBandFilter(sampleRate)
    private val leveler = SpeechLeveler()
    private var scratch = DoubleArray(0)

    fun process(samples: ShortArray, count: Int) {
        if (scratch.size < count) scratch = DoubleArray(count)
        for (index in 0 until count) scratch[index] = samples[index] / FULL_SCALE
        filter.process(scratch, count)
        leveler.process(scratch, count)
        for (index in 0 until count) {
            samples[index] = (scratch[index] * FULL_SCALE).toInt().coerceIn(-32768, 32767).toShort()
        }
    }

    private companion object {
        const val FULL_SCALE = 32768.0
    }
}

internal class VocalBandFilter(sampleRate: Int) {
    private val stages = listOf(
        Biquad.highPass(sampleRate, LOW_CUT_HZ),
        Biquad.highPass(sampleRate, LOW_CUT_HZ),
        Biquad.lowPass(sampleRate, HIGH_CUT_HZ.coerceAtMost(sampleRate * 0.45)),
    )

    fun process(samples: DoubleArray, count: Int) {
        for (index in 0 until count) {
            var value = samples[index]
            for (stage in stages) value = stage.step(value)
            samples[index] = value
        }
    }

    private companion object {
        const val LOW_CUT_HZ = 160.0
        const val HIGH_CUT_HZ = 5000.0
    }
}

internal class SpeechLeveler {
    var gain = 1.0
        private set

    fun process(samples: DoubleArray, count: Int) {
        if (count == 0) return
        var energy = 0.0
        for (index in 0 until count) energy += samples[index] * samples[index]
        val level = sqrt(energy / count)
        if (level > NOISE_FLOOR) {
            val wanted = (TARGET_LEVEL / level).coerceIn(MIN_GAIN, MAX_GAIN)
            val speed = if (wanted < gain) ATTACK else RELEASE
            gain += (wanted - gain) * speed
        }
        for (index in 0 until count) samples[index] = limit(samples[index] * gain)
    }

    private fun limit(value: Double): Double {
        val magnitude = abs(value)
        if (magnitude <= KNEE) return value
        val limited = KNEE + (CEILING - KNEE) * tanh((magnitude - KNEE) / (CEILING - KNEE))
        return if (value < 0) -limited else limited
    }

    companion object {
        const val TARGET_LEVEL = 0.14
        const val CEILING = 0.98
        private const val NOISE_FLOOR = 0.003
        private const val MIN_GAIN = 0.1
        private const val MAX_GAIN = 10.0
        private const val ATTACK = 0.6
        private const val RELEASE = 0.12
        private const val KNEE = 0.7
    }
}

internal class Biquad(
    private val b0: Double,
    private val b1: Double,
    private val b2: Double,
    private val a1: Double,
    private val a2: Double,
) {
    private var z1 = 0.0
    private var z2 = 0.0

    fun step(input: Double): Double {
        val output = b0 * input + z1
        z1 = b1 * input - a1 * output + z2
        z2 = b2 * input - a2 * output
        return output
    }

    companion object {
        private val BUTTERWORTH_Q = 1.0 / sqrt(2.0)

        fun highPass(sampleRate: Int, cutoffHz: Double): Biquad {
            val omega = 2.0 * PI * cutoffHz / sampleRate
            val alpha = sin(omega) / (2.0 * BUTTERWORTH_Q)
            val cosine = cos(omega)
            val a0 = 1.0 + alpha
            return Biquad(
                b0 = (1.0 + cosine) / 2.0 / a0,
                b1 = -(1.0 + cosine) / a0,
                b2 = (1.0 + cosine) / 2.0 / a0,
                a1 = -2.0 * cosine / a0,
                a2 = (1.0 - alpha) / a0,
            )
        }

        fun lowPass(sampleRate: Int, cutoffHz: Double): Biquad {
            val omega = 2.0 * PI * cutoffHz / sampleRate
            val alpha = sin(omega) / (2.0 * BUTTERWORTH_Q)
            val cosine = cos(omega)
            val a0 = 1.0 + alpha
            return Biquad(
                b0 = (1.0 - cosine) / 2.0 / a0,
                b1 = (1.0 - cosine) / a0,
                b2 = (1.0 - cosine) / 2.0 / a0,
                a1 = -2.0 * cosine / a0,
                a2 = (1.0 - alpha) / a0,
            )
        }
    }
}

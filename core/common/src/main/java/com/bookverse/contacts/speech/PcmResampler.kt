package com.bookverse.contacts.speech

import kotlin.math.floor

internal class PcmResampler(
    private val sourceRate: Int,
    private val channels: Int,
    private val targetRate: Int,
) {
    private val antiAlias = if (sourceRate > targetRate) {
        List(2) { Biquad.lowPass(sourceRate, targetRate * 0.45) }
    } else {
        emptyList()
    }
    private val step = sourceRate.toDouble() / targetRate
    private var position = 0.0
    private var previous = 0.0
    private var mono = DoubleArray(0)

    fun process(interleaved: ShortArray, count: Int): ShortArray {
        val frames = count / channels
        if (frames == 0) return ShortArray(0)
        if (mono.size < frames) mono = DoubleArray(frames)
        for (frame in 0 until frames) {
            var sum = 0.0
            for (channel in 0 until channels) sum += interleaved[frame * channels + channel]
            var value = sum / channels
            for (stage in antiAlias) value = stage.step(value)
            mono[frame] = value
        }
        val output = ShortArray(((frames - 1 - position) / step).toInt().coerceAtLeast(0) + 2)
        var written = 0
        while (position < frames - 1) {
            val index = floor(position).toInt()
            val start = if (index < 0) previous else mono[index]
            val end = mono[index + 1]
            val value = start + (end - start) * (position - index)
            output[written++] = value.toInt().coerceIn(-32768, 32767).toShort()
            position += step
        }
        previous = mono[frames - 1]
        position -= frames
        return output.copyOf(written)
    }
}

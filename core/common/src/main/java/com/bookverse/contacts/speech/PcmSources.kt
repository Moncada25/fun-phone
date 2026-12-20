package com.bookverse.contacts.speech

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import java.io.IOException
import java.nio.ByteOrder
import kotlin.concurrent.thread

internal interface PcmSource {
    fun stop()
}

internal class MicrophonePcmSource private constructor(
    private val record: AudioRecord,
    private val feed: PcmPipeFeed,
) : PcmSource {
    @Volatile
    private var active = true

    override fun stop() {
        active = false
    }

    private fun capture() {
        val samples = ShortArray(PcmPipeFeed.CHUNK_SAMPLES)
        try {
            record.startRecording()
            while (active) {
                val count = record.read(samples, 0, samples.size)
                if (count <= 0 || !feed.offer(samples, count)) break
            }
        } catch (_: RuntimeException) {
        } finally {
            try {
                record.stop()
            } catch (_: RuntimeException) {
            }
            record.release()
            feed.endOfInput()
        }
    }

    companion object {
        fun start(context: Context, feed: PcmPipeFeed): MicrophonePcmSource? {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) return null
            val encoding = AudioFormat.ENCODING_PCM_16BIT
            val rate = PcmPipeFeed.SAMPLE_RATE
            val minimum = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, encoding)
            if (minimum <= 0) return null
            val record = try {
                AudioRecord(audioSource(context), rate, AudioFormat.CHANNEL_IN_MONO, encoding, maxOf(minimum, rate * 2))
            } catch (_: RuntimeException) {
                return null
            }
            if (record.state != AudioRecord.STATE_INITIALIZED) {
                record.release()
                return null
            }
            return MicrophonePcmSource(record, feed).also { source ->
                thread(name = "speech-capture", isDaemon = true) { source.capture() }
            }
        }

        private fun audioSource(context: Context): Int {
            val audioManager = context.getSystemService(AudioManager::class.java)
            val unprocessed = audioManager?.getProperty(AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED)
            return if (unprocessed == "true") {
                MediaRecorder.AudioSource.UNPROCESSED
            } else {
                MediaRecorder.AudioSource.VOICE_RECOGNITION
            }
        }
    }
}

internal class FilePcmSource private constructor(
    private val path: String,
    private val feed: PcmPipeFeed,
    private val onProgress: (Float) -> Unit,
) : PcmSource {
    @Volatile
    private var active = true

    @Volatile
    var failed = false
        private set

    override fun stop() {
        active = false
    }

    private fun run() {
        try {
            decode()
        } catch (_: IOException) {
            failed = true
        } catch (_: RuntimeException) {
            failed = true
        } finally {
            feed.endOfInput()
        }
    }

    private fun decode() {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(path)
            val track = (0 until extractor.trackCount).firstOrNull { index ->
                extractor.getTrackFormat(index).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") == true
            } ?: throw IOException()
            val format = extractor.getTrackFormat(track)
            extractor.selectTrack(track)
            val durationMicros = if (format.containsKey(MediaFormat.KEY_DURATION)) {
                format.getLong(MediaFormat.KEY_DURATION)
            } else {
                0L
            }
            val decoder = MediaCodec.createDecoderByType(format.getString(MediaFormat.KEY_MIME).orEmpty())
            codec = decoder
            decoder.configure(format, null, null, 0)
            decoder.start()
            var resampler = resamplerFor(format)
            val info = MediaCodec.BufferInfo()
            val chunker = Chunker()
            var inputDone = false
            var outputDone = false
            var lastPercent = -1
            while (active && !outputDone) {
                if (!inputDone) inputDone = queueInput(extractor, decoder)
                val index = decoder.dequeueOutputBuffer(info, CODEC_TIMEOUT_MICROS)
                if (index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                    resampler = resamplerFor(decoder.outputFormat)
                } else if (index >= 0) {
                    val buffer = decoder.getOutputBuffer(index)
                    if (buffer != null && info.size > 0) {
                        buffer.position(info.offset)
                        buffer.limit(info.offset + info.size)
                        val shorts = buffer.order(ByteOrder.nativeOrder()).asShortBuffer()
                        val decoded = ShortArray(shorts.remaining())
                        shorts.get(decoded)
                        if (!chunker.push(resampler.process(decoded, decoded.size))) active = false
                    }
                    decoder.releaseOutputBuffer(index, false)
                    if (durationMicros > 0) {
                        val percent = (info.presentationTimeUs * 100 / durationMicros).toInt().coerceIn(0, 100)
                        if (percent != lastPercent) {
                            lastPercent = percent
                            onProgress(percent / 100f)
                        }
                    }
                    outputDone = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                }
            }
            if (active) chunker.flush()
        } finally {
            try {
                codec?.stop()
            } catch (_: RuntimeException) {
            }
            codec?.release()
            extractor.release()
        }
    }

    private fun queueInput(extractor: MediaExtractor, decoder: MediaCodec): Boolean {
        val index = decoder.dequeueInputBuffer(CODEC_TIMEOUT_MICROS)
        if (index < 0) return false
        val buffer = decoder.getInputBuffer(index) ?: return false
        val size = extractor.readSampleData(buffer, 0)
        if (size < 0) {
            decoder.queueInputBuffer(index, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
            return true
        }
        decoder.queueInputBuffer(index, 0, size, extractor.sampleTime, 0)
        extractor.advance()
        return false
    }

    private fun resamplerFor(format: MediaFormat) = PcmResampler(
        sourceRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE),
        channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1),
        targetRate = PcmPipeFeed.SAMPLE_RATE,
    )

    private inner class Chunker {
        private val chunk = ShortArray(PcmPipeFeed.CHUNK_SAMPLES)
        private var filled = 0

        fun push(samples: ShortArray): Boolean {
            for (sample in samples) {
                chunk[filled++] = sample
                if (filled == chunk.size && !flush()) return false
            }
            return true
        }

        fun flush(): Boolean {
            val count = filled
            filled = 0
            return count == 0 || feed.offer(chunk, count)
        }
    }

    companion object {
        private const val CODEC_TIMEOUT_MICROS = 10_000L

        fun start(path: String, feed: PcmPipeFeed, onProgress: (Float) -> Unit): FilePcmSource =
            FilePcmSource(path, feed, onProgress).also { source ->
                thread(name = "speech-decode", isDaemon = true) { source.run() }
            }
    }
}

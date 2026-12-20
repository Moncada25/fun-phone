package com.bookverse.contacts.speech

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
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

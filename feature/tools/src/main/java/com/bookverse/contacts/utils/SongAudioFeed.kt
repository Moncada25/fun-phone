package com.bookverse.contacts.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.ParcelFileDescriptor
import androidx.core.content.ContextCompat
import com.bookverse.contacts.domain.voice.SongAudioConditioner
import java.io.IOException
import java.io.OutputStream
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.thread
import kotlin.concurrent.withLock

internal class SongAudioFeed private constructor(private val record: AudioRecord) {
    private val lock = ReentrantLock()
    private val changed = lock.newCondition()
    private val pending = ArrayDeque<ByteArray>()
    private var output: OutputStream? = null
    private var capturing = true
    private var running = true

    private fun start() {
        thread(name = "song-capture", isDaemon = true) { capture() }
        thread(name = "song-feed", isDaemon = true) { feed() }
    }

    val isCapturing: Boolean get() = lock.withLock { capturing }

    fun openStream(): ParcelFileDescriptor {
        val (readSide, writeSide) = ParcelFileDescriptor.createPipe()
        lock.withLock {
            closeOutput()
            output = ParcelFileDescriptor.AutoCloseOutputStream(writeSide)
            changed.signalAll()
        }
        return readSide
    }

    fun endStream() = lock.withLock { closeOutput() }

    fun finishCapture() = lock.withLock {
        capturing = false
        changed.signalAll()
    }

    fun release() = lock.withLock {
        capturing = false
        running = false
        pending.clear()
        closeOutput()
        changed.signalAll()
    }

    private fun capture() {
        val conditioner = SongAudioConditioner(SAMPLE_RATE)
        val samples = ShortArray(CHUNK_SAMPLES)
        try {
            record.startRecording()
            while (isCapturing) {
                val count = record.read(samples, 0, samples.size)
                if (count <= 0) break
                conditioner.process(samples, count)
                val bytes = ByteArray(count * 2)
                for (index in 0 until count) {
                    val value = samples[index].toInt()
                    bytes[index * 2] = value.toByte()
                    bytes[index * 2 + 1] = (value shr 8).toByte()
                }
                lock.withLock {
                    pending.addLast(bytes)
                    if (pending.size > MAX_PENDING_CHUNKS) pending.removeFirst()
                    changed.signalAll()
                }
            }
        } catch (_: RuntimeException) {
        } finally {
            try {
                record.stop()
            } catch (_: RuntimeException) {
            }
            record.release()
            finishCapture()
        }
    }

    private fun feed() {
        while (true) {
            val (stream, chunk) = nextWrite() ?: return
            try {
                stream.write(chunk)
            } catch (_: IOException) {
                lock.withLock { if (output === stream) closeOutput() }
            }
        }
    }

    private fun nextWrite(): Pair<OutputStream, ByteArray>? = lock.withLock {
        while (running) {
            val stream = output
            if (stream != null && pending.isNotEmpty()) return@withLock stream to pending.removeFirst()
            if (stream != null && !capturing) closeOutput()
            changed.await(WAIT_MILLIS, TimeUnit.MILLISECONDS)
        }
        null
    }

    private fun closeOutput() {
        val stream = output ?: return
        output = null
        try {
            stream.close()
        } catch (_: IOException) {
        }
    }

    companion object {
        const val SAMPLE_RATE = 16_000
        const val CHANNEL_COUNT = 1
        const val ENCODING = AudioFormat.ENCODING_PCM_16BIT
        private const val CHUNK_SAMPLES = SAMPLE_RATE / 10
        private const val MAX_PENDING_CHUNKS = 80
        private const val WAIT_MILLIS = 100L

        fun open(context: Context): SongAudioFeed? {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) return null
            val minimum = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, ENCODING)
            if (minimum <= 0) return null
            val record = try {
                AudioRecord(
                    audioSource(context),
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    ENCODING,
                    maxOf(minimum, SAMPLE_RATE * 2),
                )
            } catch (_: RuntimeException) {
                return null
            }
            if (record.state != AudioRecord.STATE_INITIALIZED) {
                record.release()
                return null
            }
            return SongAudioFeed(record).also { it.start() }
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

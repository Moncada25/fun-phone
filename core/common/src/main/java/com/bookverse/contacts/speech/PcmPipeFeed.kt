package com.bookverse.contacts.speech

import android.os.Build
import android.os.ParcelFileDescriptor
import android.system.ErrnoException
import android.system.Os
import java.io.IOException
import java.io.OutputStream
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.thread
import kotlin.concurrent.withLock
import kotlin.math.sqrt

internal class PcmPipeFeed(private val lossy: Boolean) {
    private val lock = ReentrantLock()
    private val changed = lock.newCondition()
    private val pending = ArrayDeque<ByteArray>()
    private val conditioner = SpeechAudioConditioner(SAMPLE_RATE)
    private var output: OutputStream? = null
    private var inFlight: ByteArray? = null
    private var producing = true
    private var released = false
    private var delivered = 0L
    private var loudChunks = 0

    val isProducing: Boolean get() = lock.withLock { producing }

    val isExhausted: Boolean get() = lock.withLock { !producing && pending.isEmpty() && inFlight == null }

    val deliveredChunks: Long get() = lock.withLock { delivered }

    val heardLoudAudio: Boolean get() = lock.withLock { loudChunks >= LOUD_CHUNKS_FOR_SPEECH }

    fun offer(samples: ShortArray, count: Int): Boolean {
        if (count <= 0) return !lock.withLock { released }
        if (level(samples, count) >= LOUD_LEVEL) lock.withLock { loudChunks++ }
        conditioner.process(samples, count)
        val bytes = ByteArray(count * 2)
        for (index in 0 until count) {
            val value = samples[index].toInt()
            bytes[index * 2] = value.toByte()
            bytes[index * 2 + 1] = (value shr 8).toByte()
        }
        return lock.withLock {
            while (!lossy && !released && producing && pending.size >= MAX_PENDING_CHUNKS) {
                changed.await(WAIT_MILLIS, TimeUnit.MILLISECONDS)
            }
            if (released || !producing) return@withLock false
            pending.addLast(bytes)
            if (pending.size > MAX_PENDING_CHUNKS) pending.removeFirst()
            changed.signalAll()
            true
        }
    }

    fun endOfInput() = lock.withLock {
        producing = false
        changed.signalAll()
    }

    fun openStream(): ParcelFileDescriptor {
        val (readSide, writeSide) = ParcelFileDescriptor.createPipe()
        shrinkPipe(writeSide)
        val stream = ParcelFileDescriptor.AutoCloseOutputStream(writeSide)
        lock.withLock {
            closeOutput()
            output = stream
            changed.signalAll()
        }
        thread(name = "speech-feed", isDaemon = true) { write(stream) }
        return readSide
    }

    fun endStream() = lock.withLock { closeOutput() }

    fun release() = lock.withLock {
        producing = false
        released = true
        pending.clear()
        inFlight = null
        closeOutput()
    }

    private fun write(stream: OutputStream) {
        while (true) {
            val chunk = nextChunk(stream) ?: return
            try {
                stream.write(chunk)
                stream.flush()
            } catch (_: IOException) {
                lock.withLock { if (output === stream) closeOutput() }
                return
            }
            val current = lock.withLock {
                if (output === stream) {
                    inFlight = null
                    delivered++
                    changed.signalAll()
                    true
                } else {
                    false
                }
            }
            if (!current) return
        }
    }

    private fun nextChunk(stream: OutputStream): ByteArray? = lock.withLock {
        while (output === stream) {
            if (pending.isNotEmpty()) {
                val chunk = pending.removeFirst()
                inFlight = chunk
                changed.signalAll()
                return@withLock chunk
            }
            if (!producing) {
                closeOutput()
                return@withLock null
            }
            changed.await(WAIT_MILLIS, TimeUnit.MILLISECONDS)
        }
        null
    }

    private fun closeOutput() {
        val stream = output ?: return
        output = null
        inFlight?.let { if (!released) pending.addFirst(it) }
        inFlight = null
        try {
            stream.close()
        } catch (_: IOException) {
        }
        changed.signalAll()
    }

    private fun shrinkPipe(writeSide: ParcelFileDescriptor) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        try {
            Os.fcntlInt(writeSide.fileDescriptor, SET_PIPE_SIZE, PIPE_BYTES)
        } catch (_: ErrnoException) {
        }
    }

    private fun level(samples: ShortArray, count: Int): Double {
        var energy = 0.0
        for (index in 0 until count) {
            val value = samples[index] / 32768.0
            energy += value * value
        }
        return sqrt(energy / count)
    }

    companion object {
        const val SAMPLE_RATE = 16_000
        const val CHUNK_SAMPLES = SAMPLE_RATE / 10
        private const val MAX_PENDING_CHUNKS = 80
        private const val WAIT_MILLIS = 100L
        private const val SET_PIPE_SIZE = 1031
        private const val PIPE_BYTES = 4096
        private const val LOUD_LEVEL = 0.02
        private const val LOUD_CHUNKS_FOR_SPEECH = 5
    }
}

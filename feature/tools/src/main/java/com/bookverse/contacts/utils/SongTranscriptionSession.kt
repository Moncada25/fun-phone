package com.bookverse.contacts.utils

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.bookverse.contacts.domain.voice.SongCaptureMode
import com.bookverse.contacts.domain.voice.SongPhraseOutcome
import com.bookverse.contacts.domain.voice.SongSessionPolicy
import com.bookverse.contacts.domain.voice.SongSessionState
import com.bookverse.contacts.domain.voice.SongSessionStep
import java.io.IOException

internal enum class SongSessionError { UNAVAILABLE, PERMISSION }

internal class SongTranscriptionSession(
    private val context: Context,
    private val languageCode: String,
    private val onResult: (String) -> Unit,
    private val onPartial: (String) -> Unit,
    private val onEnd: () -> Unit,
    private val onError: (SongSessionError) -> Unit,
) {
    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var feed: SongAudioFeed? = null
    private var state = SongSessionState(SongCaptureMode.MICROPHONE, SystemClock.elapsedRealtime())
    private var phraseActive = false
    private var phraseHadText = false
    private var partial = ""
    private var stopping = false
    private var finished = false

    fun start() {
        val pipedFeed = if (pipedCaptureUsable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            SongAudioFeed.open(context)
        } else {
            null
        }
        feed = pipedFeed
        state = SongSessionState(
            mode = if (pipedFeed != null) SongCaptureMode.PIPED else SongCaptureMode.MICROPHONE,
            startedAtMillis = SystemClock.elapsedRealtime(),
        )
        if (createRecognizer()) requestPhrase()
    }

    fun stop() {
        if (finished || stopping) return
        stopping = true
        if (!phraseActive) {
            finish()
            return
        }
        val activeFeed = feed
        if (activeFeed != null) {
            activeFeed.finishCapture()
            handler.postDelayed({ stopRecognizer() }, DRAIN_MILLIS)
        } else {
            stopRecognizer()
        }
        handler.postDelayed({ phraseEnded(partial) }, STOP_TIMEOUT_MILLIS)
    }

    fun cancel() {
        finished = true
        phraseActive = false
        handler.removeCallbacksAndMessages(null)
        feed?.release()
        feed = null
        recognizer?.destroy()
        recognizer = null
    }

    private fun stopRecognizer() {
        try {
            recognizer?.stopListening()
        } catch (_: RuntimeException) {
            phraseEnded(partial)
        }
    }

    private fun createRecognizer(): Boolean {
        recognizer?.destroy()
        recognizer = null
        return try {
            val created = SpeechRecognizer.createSpeechRecognizer(context)
            created.setRecognitionListener(Listener(created))
            recognizer = created
            true
        } catch (_: RuntimeException) {
            fail(SongSessionError.UNAVAILABLE)
            false
        }
    }

    private fun requestPhrase() {
        val active = recognizer
        if (finished || active == null) return
        partial = ""
        phraseHadText = false
        if (feed?.isCapturing == false) {
            feed?.release()
            feed = null
            state = state.copy(mode = SongCaptureMode.MICROPHONE)
        }
        val intent = phraseIntent()
        val source = try {
            feed?.openStream()
        } catch (_: IOException) {
            advance(SongPhraseOutcome.FAILURE)
            return
        }
        try {
            if (source != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, source)
                intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, SongAudioFeed.CHANNEL_COUNT)
                intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, SongAudioFeed.ENCODING)
                intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, SongAudioFeed.SAMPLE_RATE)
            }
            phraseActive = true
            active.startListening(intent)
        } catch (_: RuntimeException) {
            phraseActive = false
            feed?.endStream()
            advance(SongPhraseOutcome.FAILURE)
        } finally {
            try {
                source?.close()
            } catch (_: IOException) {
            }
        }
    }

    private fun phraseIntent(): Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageCode)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, COMPLETE_SILENCE_MILLIS)
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, POSSIBLE_SILENCE_MILLIS)
        putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, MINIMUM_PHRASE_MILLIS)
        putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            putExtra(
                RecognizerIntent.EXTRA_SEGMENTED_SESSION,
                if (state.mode == SongCaptureMode.PIPED) {
                    RecognizerIntent.EXTRA_AUDIO_SOURCE
                } else {
                    RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS
                },
            )
        }
    }

    private fun commit(text: String) {
        if (text.isNotBlank()) {
            phraseHadText = true
            onResult(text)
        }
        partial = ""
        onPartial("")
    }

    private fun phraseEnded(text: String) {
        if (!phraseActive) return
        phraseActive = false
        feed?.endStream()
        commit(text)
        advance(if (phraseHadText) SongPhraseOutcome.TEXT else SongPhraseOutcome.SILENCE)
    }

    private fun phraseFailed(outcome: SongPhraseOutcome) {
        if (!phraseActive) return
        phraseActive = false
        feed?.endStream()
        commit(partial)
        advance(if (phraseHadText) SongPhraseOutcome.TEXT else outcome)
    }

    private fun advance(outcome: SongPhraseOutcome) {
        if (finished) return
        val (next, step) = SongSessionPolicy.next(state, outcome, SystemClock.elapsedRealtime(), stopping)
        state = next
        when (step) {
            is SongSessionStep.Continue -> {
                if (step.recreateRecognizer && !createRecognizer()) return
                handler.postDelayed({ requestPhrase() }, step.delayMillis)
            }
            SongSessionStep.FallBackToMicrophone -> {
                pipedCaptureUsable = false
                feed?.release()
                feed = null
                if (createRecognizer()) handler.postDelayed({ requestPhrase() }, SongSessionPolicy.RETRY_DELAY_MILLIS)
            }
            SongSessionStep.Finish -> finish()
            SongSessionStep.Fail -> fail(SongSessionError.UNAVAILABLE)
        }
    }

    private fun finish() {
        if (finished) return
        cancel()
        onEnd()
    }

    private fun fail(error: SongSessionError) {
        if (finished) return
        cancel()
        onEnd()
        onError(error)
    }

    private inner class Listener(private val owner: SpeechRecognizer) : RecognitionListener {
        private val current get() = recognizer === owner && phraseActive

        private fun bestText(results: Bundle?): String? =
            results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull { it.isNotBlank() }

        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}
        override fun onEvent(eventType: Int, params: Bundle?) {}

        override fun onPartialResults(partialResults: Bundle?) {
            if (!current) return
            bestText(partialResults)?.let {
                partial = it
                state = state.copy(heardText = true)
                onPartial(it)
            }
        }

        override fun onSegmentResults(segmentResults: Bundle) {
            if (!current) return
            state = state.copy(heardText = true)
            commit(bestText(segmentResults) ?: partial)
        }

        override fun onEndOfSegmentedSession() {
            if (current) phraseEnded(partial)
        }

        override fun onResults(results: Bundle?) {
            if (current) phraseEnded(bestText(results) ?: partial)
        }

        override fun onError(error: Int) {
            if (!current) return
            if (error in SILENT_ERRORS) {
                phraseEnded(partial)
            } else if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                fail(SongSessionError.PERMISSION)
            } else if (error in LANGUAGE_ERRORS) {
                fail(SongSessionError.UNAVAILABLE)
            } else if (error in BUSY_ERRORS) {
                phraseFailed(SongPhraseOutcome.BUSY)
            } else {
                phraseFailed(SongPhraseOutcome.FAILURE)
            }
        }
    }

    private companion object {
        const val COMPLETE_SILENCE_MILLIS = 8_000L
        const val POSSIBLE_SILENCE_MILLIS = 6_000L
        const val MINIMUM_PHRASE_MILLIS = 20_000L
        const val DRAIN_MILLIS = 1_200L
        const val STOP_TIMEOUT_MILLIS = 3_500L
        val SILENT_ERRORS = setOf(SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
        val BUSY_ERRORS = setOf(SpeechRecognizer.ERROR_RECOGNIZER_BUSY, 10)
        val LANGUAGE_ERRORS = setOf(12, 13)
        var pipedCaptureUsable = true
    }
}

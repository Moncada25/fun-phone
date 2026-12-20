package com.bookverse.contacts.speech

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.io.IOException

enum class TranscriptionError { UNAVAILABLE, PERMISSION }

class TranscriptionSession(
    private val context: Context,
    private val profile: TranscriptionProfile,
    private val languageCode: String,
    private val onResult: (String) -> Unit,
    private val onPartial: (String) -> Unit,
    private val onEnd: () -> Unit,
    private val onError: (TranscriptionError) -> Unit,
) {
    private val handler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var feed: PcmPipeFeed? = null
    private var source: PcmSource? = null
    private var phraseStream: ParcelFileDescriptor? = null
    private var state = TranscriptionSessionState(profile, CapturePath.MICROPHONE, SystemClock.elapsedRealtime())
    private var phraseActive = false
    private var phraseHadText = false
    private var partial = ""
    private var stopping = false
    private var finished = false

    fun start() {
        val piped = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && openPipedSource()
        state = TranscriptionSessionState(
            profile = profile,
            path = if (piped) CapturePath.PIPED else CapturePath.MICROPHONE,
            startedAtMillis = SystemClock.elapsedRealtime(),
            heardText = piped && pipedCaptureProven,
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
        if (feed != null) {
            source?.stop()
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
        releaseFeed()
        recognizer?.destroy()
        recognizer = null
    }

    private fun openPipedSource(): Boolean {
        if (!pipedCaptureUsable) return false
        val microphoneFeed = PcmPipeFeed()
        val microphone = MicrophonePcmSource.start(context, microphoneFeed) ?: return false
        feed = microphoneFeed
        source = microphone
        return true
    }

    private fun releaseFeed() {
        closePhraseStream()
        source?.stop()
        source = null
        feed?.release()
        feed = null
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
            fail(TranscriptionError.UNAVAILABLE)
            false
        }
    }

    private fun requestPhrase() {
        val active = recognizer
        if (finished || active == null) return
        partial = ""
        phraseHadText = false
        if (feed?.isProducing == false) {
            releaseFeed()
            state = state.copy(path = CapturePath.MICROPHONE)
        }
        closePhraseStream()
        val intent = phraseIntent()
        val stream = try {
            feed?.openStream()
        } catch (_: IOException) {
            advance(PhraseOutcome.FAILURE)
            return
        }
        phraseStream = stream
        try {
            if (stream != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE, stream)
                intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_CHANNEL_COUNT, 1)
                intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_ENCODING, android.media.AudioFormat.ENCODING_PCM_16BIT)
                intent.putExtra(RecognizerIntent.EXTRA_AUDIO_SOURCE_SAMPLING_RATE, PcmPipeFeed.SAMPLE_RATE)
            }
            phraseActive = true
            active.startListening(intent)
        } catch (_: RuntimeException) {
            phraseActive = false
            closePhraseStream()
            feed?.endStream()
            advance(PhraseOutcome.FAILURE)
        }
    }

    private fun closePhraseStream() {
        try {
            phraseStream?.close()
        } catch (_: IOException) {
        }
        phraseStream = null
    }

    private fun phraseIntent(): Intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        val dictation = profile == TranscriptionProfile.DICTATION
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageCode)
        putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
        putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        putExtra(
            RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,
            if (dictation) DICTATION_SILENCE_MILLIS else CONTINUOUS_SILENCE_MILLIS,
        )
        putExtra(
            RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,
            if (dictation) DICTATION_POSSIBLE_SILENCE_MILLIS else CONTINUOUS_POSSIBLE_SILENCE_MILLIS,
        )
        putExtra(
            RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS,
            if (profile == TranscriptionProfile.CONTINUOUS) CONTINUOUS_MINIMUM_MILLIS else DICTATION_MINIMUM_MILLIS,
        )
        putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        if (!dictation && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            putExtra(
                RecognizerIntent.EXTRA_SEGMENTED_SESSION,
                if (state.path == CapturePath.PIPED) {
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

    private fun markHeard() {
        if (state.path == CapturePath.PIPED) pipedCaptureProven = true
        state = state.copy(heardText = true)
    }

    private fun phraseEnded(text: String) = closePhrase(text, PhraseOutcome.SILENCE)

    private fun closePhrase(text: String, emptyOutcome: PhraseOutcome) {
        if (!phraseActive) return
        phraseActive = false
        feed?.endStream()
        closePhraseStream()
        commit(text)
        advance(if (phraseHadText) PhraseOutcome.TEXT else emptyOutcome)
    }

    private fun advance(outcome: PhraseOutcome) {
        if (finished) return
        val context = PhraseContext(
            nowMillis = SystemClock.elapsedRealtime(),
            stopping = stopping,
            heardLoudAudio = feed?.heardLoudAudio == true,
        )
        val (next, step) = TranscriptionSessionPolicy.next(state, outcome, context)
        state = next
        when (step) {
            is TranscriptionStep.Continue -> {
                if (step.recreateRecognizer && !createRecognizer()) return
                handler.postDelayed({ requestPhrase() }, step.delayMillis)
            }
            TranscriptionStep.FallBackToMicrophone -> {
                pipedCaptureUsable = false
                releaseFeed()
                if (createRecognizer()) {
                    handler.postDelayed({ requestPhrase() }, TranscriptionSessionPolicy.RETRY_DELAY_MILLIS)
                }
            }
            TranscriptionStep.Finish -> finish()
            TranscriptionStep.Fail -> fail(TranscriptionError.UNAVAILABLE)
        }
    }

    private fun finish() {
        if (finished) return
        cancel()
        onEnd()
    }

    private fun fail(error: TranscriptionError) {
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
                markHeard()
                onPartial(it)
            }
        }

        override fun onSegmentResults(segmentResults: Bundle) {
            if (!current) return
            val text = bestText(segmentResults) ?: partial
            if (text.isNotBlank()) markHeard()
            commit(text)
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
                fail(TranscriptionError.PERMISSION)
            } else if (error in LANGUAGE_ERRORS) {
                fail(TranscriptionError.UNAVAILABLE)
            } else if (error in BUSY_ERRORS) {
                closePhrase(partial, PhraseOutcome.BUSY)
            } else {
                closePhrase(partial, PhraseOutcome.FAILURE)
            }
        }
    }

    companion object {
        private const val DICTATION_SILENCE_MILLIS = 2_000L
        private const val DICTATION_POSSIBLE_SILENCE_MILLIS = 1_500L
        private const val DICTATION_MINIMUM_MILLIS = 300L
        private const val CONTINUOUS_SILENCE_MILLIS = 8_000L
        private const val CONTINUOUS_POSSIBLE_SILENCE_MILLIS = 6_000L
        private const val CONTINUOUS_MINIMUM_MILLIS = 20_000L
        private const val DRAIN_MILLIS = 1_200L
        private const val STOP_TIMEOUT_MILLIS = 3_500L
        private val SILENT_ERRORS = setOf(SpeechRecognizer.ERROR_NO_MATCH, SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
        private val BUSY_ERRORS = setOf(SpeechRecognizer.ERROR_RECOGNIZER_BUSY, 10)
        private val LANGUAGE_ERRORS = setOf(12, 13)
        private var pipedCaptureUsable = true
        private var pipedCaptureProven = false
    }
}

package com.bookverse.contacts.utils

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.bookverse.contacts.feature.tools.R
import com.bookverse.contacts.settings.LocaleController
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.util.Locale
import kotlin.coroutines.resume
import com.bookverse.contacts.core.ui.R as CoreUiR

class SpeechUtils(private val context: Context) {
    private val localizedContext = LocaleController.localizedContext(context)
    private var textToSpeech: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var finishCapture: (() -> Unit)? = null
    private var songSession: SongTranscriptionSession? = null
    private var isInitialized = false

    suspend fun initializeTextToSpeech(): Boolean = suspendCancellableCoroutine { cont ->
        try {
            textToSpeech = TextToSpeech(context) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val result = textToSpeech?.setLanguage(LocaleController.effectiveLocale(localizedContext))
                    if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                        textToSpeech?.language = Locale.US
                    }
                    isInitialized = true
                    cont.resume(true)
                } else {
                    cont.resume(false)
                }
            }
        } catch (_: Exception) {
            cont.resume(false)
        }
    }

    fun getAvailableVoices(): List<Voice> {
        return try {
            textToSpeech?.voices?.filter { voice ->
                val lang = voice.locale.language
                lang == "es" || lang == "en" || lang == LocaleController.effectiveLocale(localizedContext).language
            }?.sortedWith(compareBy<Voice> { voice ->
                when (voice.locale.language) {
                    "es" -> 0
                    LocaleController.effectiveLocale(localizedContext).language -> 1
                    "en" -> 2
                    else -> 3
                }
            }.thenBy { it.name }) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun speakText(
        text: String,
        voice: Voice? = null,
        onStart: () -> Unit = {},
        onDone: () -> Unit = {},
        onError: (String) -> Unit = {}
    ): Boolean = suspendCancellableCoroutine { cont ->
        try {
            textToSpeech?.let { tts ->
                if (!isInitialized) {
                    onError(localizedContext.getString(R.string.tts_error_message, "TTS not initialized"))
                    cont.resume(false)
                    return@suspendCancellableCoroutine
                }
                voice?.let {
                    try { tts.voice = it } catch (_: Exception) { }
                }
                val utteranceId = "tts_${System.currentTimeMillis()}"
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) { onStart() }
                    override fun onDone(utteranceId: String?) {
                        onDone(); if (cont.isActive) cont.resume(true)
                    }
                    @Deprecated("Deprecated in API level 21")
                    override fun onError(utteranceId: String?) {
                        onError(localizedContext.getString(R.string.tts_error_message, localizedContext.getString(CoreUiR.string.unknown)))
                        if (cont.isActive) cont.resume(false)
                    }
                    @Deprecated("Deprecated in API level 21")
                    override fun onError(utteranceId: String?, errorCode: Int) {
                        onError(localizedContext.getString(R.string.tts_error_message, errorCode.toString()))
                        if (cont.isActive) cont.resume(false)
                    }
                })
                val result = tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
                if (result == TextToSpeech.ERROR) {
                    onError(localizedContext.getString(R.string.tts_error_message, "Start error"))
                    cont.resume(false)
                }
            } ?: run {
                onError(localizedContext.getString(R.string.tts_error_message, "TTS null"))
                cont.resume(false)
            }
        } catch (e: Exception) {
            onError(localizedContext.getString(R.string.tts_error_message, e.message ?: "Exception"))
            cont.resume(false)
        }
    }

    suspend fun synthesizeToFile(
        text: String,
        voice: Voice? = null,
        outputFile: File,
        onStart: () -> Unit = {},
        onDone: () -> Unit = {},
        onError: (String) -> Unit = {}
    ): Boolean = suspendCancellableCoroutine { cont ->
        try {
            textToSpeech?.let { tts ->
                if (!isInitialized) {
                    onError(localizedContext.getString(R.string.tts_error_message, "TTS not initialized"))
                    cont.resume(false)
                    return@suspendCancellableCoroutine
                }
                voice?.let { try { tts.voice = it } catch (_: Exception) { } }
                val utteranceId = "tts_file_${System.currentTimeMillis()}"
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) { onStart() }
                    override fun onDone(utteranceId: String?) { onDone(); if (cont.isActive) cont.resume(true) }
                    @Deprecated("Deprecated in API level 21")
                    override fun onError(utteranceId: String?) {
                        onError(localizedContext.getString(R.string.tts_error_message, localizedContext.getString(CoreUiR.string.unknown)))
                        if (cont.isActive) cont.resume(false)
                    }
                    @Deprecated("Deprecated in API level 21")
                    override fun onError(utteranceId: String?, errorCode: Int) {
                        onError(localizedContext.getString(R.string.tts_error_message, errorCode.toString()))
                        if (cont.isActive) cont.resume(false)
                    }
                })
                val result = tts.synthesizeToFile(text, null, outputFile, utteranceId)
                if (result == TextToSpeech.ERROR) {
                    onError(localizedContext.getString(R.string.tts_error_message, "File error"))
                    cont.resume(false)
                }
            } ?: run {
                onError(localizedContext.getString(R.string.tts_error_message, "TTS null"))
                cont.resume(false)
            }
        } catch (e: Exception) {
            onError(localizedContext.getString(R.string.tts_error_message, e.message ?: "Exception"))
            cont.resume(false)
        }
    }

    fun isSpeechRecognitionAvailable(): Boolean {
        return try { SpeechRecognizer.isRecognitionAvailable(context) } catch (_: Exception) { false }
    }

    fun startListening(
        onResult: (String) -> Unit,
        onError: (String) -> Unit,
        onEnd: () -> Unit,
        onPartial: (String) -> Unit,
        songMode: Boolean,
        languageCode: String?,
    ) {
        cancelListening()
        if (songMode) {
            startSongSession(onResult, onError, onEnd, onPartial, languageCode)
            return
        }
        try {
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            speechRecognizer = recognizer
            val intent = createSpeechIntent(languageCode)
            var stopping = false
            var betweenPhrases = false
            var partial = ""

            fun finish() {
                if (speechRecognizer !== recognizer) return
                cancelListening()
                onEnd()
            }

            fun requestPhrase() {
                if (speechRecognizer !== recognizer) return
                betweenPhrases = false
                try {
                    recognizer.startListening(intent)
                } catch (_: RuntimeException) {
                    finish()
                    onError(localizedContext.getString(R.string.speech_recognition_unavailable))
                }
            }

            fun commitSegment(text: String) {
                if (text.isNotBlank()) onResult(text)
                partial = ""
                onPartial("")
            }

            fun phraseEnded(text: String) {
                if (speechRecognizer !== recognizer || betweenPhrases) return
                betweenPhrases = true
                commitSegment(text)
                finish()
            }

            finishCapture = {
                stopping = true
                handler.postDelayed({ phraseEnded(partial) }, 3000)
                try {
                    recognizer.stopListening()
                } catch (_: RuntimeException) {
                    phraseEnded(partial)
                }
            }
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onEvent(eventType: Int, params: Bundle?) {}

                private fun bestText(results: Bundle?): String? =
                    results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull { it.isNotBlank() }

                override fun onPartialResults(partialResults: Bundle?) {
                    if (speechRecognizer !== recognizer || betweenPhrases) return
                    bestText(partialResults)?.let {
                        partial = it
                        onPartial(it)
                    }
                }

                override fun onSegmentResults(segmentResults: Bundle) {
                    if (speechRecognizer !== recognizer || betweenPhrases) return
                    commitSegment(bestText(segmentResults) ?: partial)
                }

                override fun onEndOfSegmentedSession() = phraseEnded(partial)

                override fun onResults(results: Bundle?) = phraseEnded(bestText(results) ?: partial)

                override fun onError(error: Int) {
                    if (speechRecognizer !== recognizer || betweenPhrases) return
                    if (stopping || error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT) {
                        phraseEnded(partial)
                    } else {
                        finish()
                        val message = if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                            CoreUiR.string.microphone_permission_message
                        } else {
                            R.string.speech_recognition_unavailable
                        }
                        onError(localizedContext.getString(message))
                    }
                }
            })
            requestPhrase()
        } catch (_: RuntimeException) {
            cancelListening()
            onEnd()
            onError(localizedContext.getString(R.string.speech_recognition_unavailable))
        }
    }

    private fun startSongSession(
        onResult: (String) -> Unit,
        onError: (String) -> Unit,
        onEnd: () -> Unit,
        onPartial: (String) -> Unit,
        languageCode: String?,
    ) {
        val session = SongTranscriptionSession(
            context = context,
            languageCode = languageCode ?: getCurrentLanguage(),
            onResult = onResult,
            onPartial = onPartial,
            onEnd = {
                songSession = null
                onEnd()
            },
            onError = { error ->
                val message = when (error) {
                    SongSessionError.PERMISSION -> CoreUiR.string.microphone_permission_message
                    SongSessionError.UNAVAILABLE -> R.string.speech_recognition_unavailable
                }
                onError(localizedContext.getString(message))
            },
        )
        songSession = session
        session.start()
    }

    private fun createSpeechIntent(languageCode: String?): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageCode ?: getCurrentLanguage())
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2000L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1500L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 300L)
            putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
        }
    }

    fun stopListening() {
        songSession?.stop()
        finishCapture?.invoke()
        finishCapture = null
    }

    fun cancelListening() {
        handler.removeCallbacksAndMessages(null)
        finishCapture = null
        songSession?.cancel()
        songSession = null
        val recognizer = speechRecognizer
        speechRecognizer = null
        recognizer?.destroy()
    }

    fun getCurrentLanguage(): String {
        return try {
            val currentLocale = LocaleController.effectiveLocale(context)
            when (currentLocale.language) {
                "es" -> when (currentLocale.country.uppercase()) {
                    "ES" -> "es-ES"
                    "MX" -> "es-MX"
                    "AR" -> "es-AR"
                    "CO" -> "es-CO"
                    "CL" -> "es-CL"
                    "PE" -> "es-PE"
                    "VE" -> "es-VE"
                    else -> "es-ES"
                }
                "en" -> when (currentLocale.country.uppercase()) {
                    "US" -> "en-US"
                    "GB" -> "en-GB"
                    "AU" -> "en-AU"
                    "CA" -> "en-CA"
                    else -> "en-US"
                }
                "pt" -> when (currentLocale.country.uppercase()) {
                    "BR" -> "pt-BR"
                    "PT" -> "pt-PT"
                    else -> "pt-BR"
                }
                "fr" -> "fr-FR"
                "de" -> "de-DE"
                "it" -> "it-IT"
                "zh" -> "zh-CN"
                "ja" -> "ja-JP"
                "ko" -> "ko-KR"
                else -> "es-ES"
            }
        } catch (_: Exception) { "es-ES" }
    }

    fun getAvailableLanguages(): List<LanguageOption> {
        return listOf(
            LanguageOption("es-ES", "Español (España)", "es"),
            LanguageOption("es-MX", "Español (México)", "es"),
            LanguageOption("es-AR", "Español (Argentina)", "es"),
            LanguageOption("es-CO", "Español (Colombia)", "es"),
            LanguageOption("en-US", "English (US)", "en"),
            LanguageOption("en-GB", "English (UK)", "en"),
            LanguageOption("pt-BR", "Português (Brasil)", "pt"),
            LanguageOption("fr-FR", "Français", "fr"),
            LanguageOption("de-DE", "Deutsch", "de"),
            LanguageOption("it-IT", "Italiano", "it"),
            LanguageOption("zh-CN", "中文", "zh"),
            LanguageOption("ja-JP", "日本語", "ja"),
            LanguageOption("ko-KR", "한국어", "ko"),
        )
    }

    fun stopSpeaking() { try { textToSpeech?.stop() } catch (_: Exception) { } }

    fun destroy() {
        try {
            cancelListening()
            stopSpeaking()
            textToSpeech?.shutdown()
            textToSpeech = null
            isInitialized = false
        } catch (_: Exception) { }
    }
}

data class VoiceOption(
    val voice: Voice,
    val displayName: String,
    val language: String
) {
    companion object {
        fun fromVoice(voice: Voice): VoiceOption {
            val languageDisplayName = when (voice.locale.language) {
                "es" -> "Español"
                "en" -> "English"
                "pt" -> "Português"
                "fr" -> "Français"
                "de" -> "Deutsch"
                "it" -> "Italiano"
                else -> voice.locale.displayLanguage
            }
            val countryDisplayName = if (voice.locale.country.isNotEmpty()) {
                when (voice.locale.country.uppercase()) {
                    "ES" -> " (España)"
                    "MX" -> " (México)"
                    "AR" -> " (Argentina)"
                    "CO" -> " (Colombia)"
                    "CL" -> " (Chile)"
                    "PE" -> " (Perú)"
                    "VE" -> " (Venezuela)"
                    "US" -> " (Estados Unidos)"
                    "GB" -> " (Reino Unido)"
                    "AU" -> " (Australia)"
                    "CA" -> " (Canadá)"
                    "BR" -> " (Brasil)"
                    "FR" -> " (Francia)"
                    "DE" -> " (Alemania)"
                    "IT" -> " (Italia)"
                    else -> " (${voice.locale.displayCountry})"
                }
            } else ""
            val networkType = if (voice.isNetworkConnectionRequired) " - Online" else " - Local"
            val voiceChar = when {
                voice.name.contains("-x-eea-") -> " - Voz A"
                voice.name.contains("-x-eeb-") -> " - Voz B"
                voice.name.contains("-x-eec-") -> " - Voz C"
                voice.name.contains("-x-eed-") -> " - Voz D"
                voice.name.contains("-x-eee-") -> " - Voz E"
                voice.name.contains("-x-eef-") -> " - Voz F"
                voice.name.contains("-x-esc-") -> " - Voz A"
                voice.name.contains("-x-esd-") -> " - Voz B"
                voice.name.contains("-x-esf-") -> " - Voz C"
                voice.name.contains("-x-sfb-") -> " - Voz D"
                voice.name.contains("-x-aea-") -> " - Voice A"
                voice.name.contains("-x-aeb-") -> " - Voice B"
                voice.name.contains("-x-aec-") -> " - Voice C"
                voice.name.contains("-x-aed-") -> " - Voice D"
                voice.name.contains("-x-aee-") -> " - Voice E"
                voice.name.contains("-x-aef-") -> " - Voice F"
                voice.name.contains("-x-aeg-") -> " - Voice G"
                voice.name.contains("-x-aeh-") -> " - Voice H"
                voice.name.contains("-x-sfb-") -> " - Voice A"
                voice.name.contains("-x-gba-") -> " - Voice A"
                voice.name.contains("-x-gbb-") -> " - Voice B"
                voice.name.contains("-x-gbc-") -> " - Voice C"
                voice.name.contains("-x-gbd-") -> " - Voice D"
                voice.name.contains("-x-aus-") -> " - Voice A"
                voice.name.contains("-x-aub-") -> " - Voice B"
                voice.name.contains("-x-auc-") -> " - Voice C"
                voice.name.contains("-x-aud-") -> " - Voice D"
                voice.name.contains("-x-caa-") -> " - Voice A"
                voice.name.contains("-x-cab-") -> " - Voice B"
                voice.name.contains("-x-cac-") -> " - Voice C"
                voice.name.contains("-x-cad-") -> " - Voice D"
                voice.name.contains("-language") -> " - Estándar"
                else -> {
                    val voiceName = voice.name
                    when {
                        voiceName.contains("-local") && voiceName.contains("-a-") -> " - Voice A"
                        voiceName.contains("-local") && voiceName.contains("-b-") -> " - Voice B"
                        voiceName.contains("-local") && voiceName.contains("-c-") -> " - Voice C"
                        voiceName.contains("-local") && voiceName.contains("-d-") -> " - Voice D"
                        voiceName.contains("-network") && voiceName.contains("-a-") -> " - Voice A"
                        voiceName.contains("-network") && voiceName.contains("-b-") -> " - Voice B"
                        voiceName.contains("-network") && voiceName.contains("-c-") -> " - Voice C"
                        voiceName.contains("-network") && voiceName.contains("-d-") -> " - Voice D"
                        voiceName.contains("female") -> " - Femenina"
                        voiceName.contains("male") -> " - Masculina"
                        voiceName.endsWith("-local") -> " - Local"
                        voiceName.endsWith("-network") -> " - Red"
                        else -> ""
                    }
                }
            }
            return VoiceOption(
                voice = voice,
                displayName = "$languageDisplayName$countryDisplayName$voiceChar$networkType",
                language = voice.locale.language
            )
        }
    }
}

data class LanguageOption(
    val code: String,
    val displayName: String,
    val languageCode: String
)

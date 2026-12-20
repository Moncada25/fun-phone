package com.bookverse.contacts.ui.screens.expenses

import android.Manifest
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.bookverse.contacts.settings.LocaleController
import com.bookverse.contacts.speech.SpeechLanguageCatalog
import com.bookverse.contacts.speech.TranscriptionError
import com.bookverse.contacts.speech.TranscriptionProfile
import com.bookverse.contacts.speech.TranscriptionSession
import com.bookverse.contacts.utils.PermissionUtils

@Stable
internal class ExpenseVoiceCaptureState {
    var listening by mutableStateOf(false)
        internal set
    var partial by mutableStateOf("")
        internal set
    internal var onToggle: () -> Unit = {}

    fun toggle() = onToggle()
}

internal enum class ExpenseVoiceCaptureError { PERMISSION, UNAVAILABLE }

@Composable
internal fun rememberExpenseVoiceCapture(
    onResult: (String) -> Unit,
    onError: (ExpenseVoiceCaptureError) -> Unit,
): ExpenseVoiceCaptureState? {
    val context = LocalContext.current
    val currentOnResult by rememberUpdatedState(onResult)
    val currentOnError by rememberUpdatedState(onError)
    val available = remember(context) {
        runCatching { SpeechRecognizer.isRecognitionAvailable(context) }.getOrDefault(false)
    }
    val state = remember { ExpenseVoiceCaptureState() }
    val session = remember { arrayOfNulls<TranscriptionSession>(1) }

    fun startSession() {
        session[0]?.cancel()
        val heard = StringBuilder()
        val started = TranscriptionSession(
            context = context,
            profile = TranscriptionProfile.DICTATION,
            languageCode = SpeechLanguageCatalog.codeFor(LocaleController.effectiveLocale(context)),
            onResult = { text ->
                if (heard.isNotEmpty()) heard.append(' ')
                heard.append(text.trim())
            },
            onPartial = { state.partial = it },
            onEnd = {
                session[0] = null
                state.listening = false
                state.partial = ""
                heard.toString().takeIf { it.isNotBlank() }?.let(currentOnResult)
            },
            onError = { error ->
                currentOnError(
                    if (error == TranscriptionError.PERMISSION) {
                        ExpenseVoiceCaptureError.PERMISSION
                    } else {
                        ExpenseVoiceCaptureError.UNAVAILABLE
                    },
                )
            },
        )
        session[0] = started
        state.listening = true
        state.partial = ""
        started.start()
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startSession() else currentOnError(ExpenseVoiceCaptureError.PERMISSION)
    }
    state.onToggle = {
        val active = session[0]
        when {
            active != null -> active.stop()
            PermissionUtils.hasPermission(context, Manifest.permission.RECORD_AUDIO) -> startSession()
            else -> permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            session[0]?.cancel()
            session[0] = null
        }
    }

    return state.takeIf { available }
}

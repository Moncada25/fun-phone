package com.bookverse.contacts.ui.components

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.bookverse.contacts.domain.call.IncludedRingtone
import com.bookverse.contacts.ui.screens.calls.soundRes

@Stable
internal class RingtonePreview(private val context: Context) {
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()
    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
        .setAudioAttributes(attributes)
        .setOnAudioFocusChangeListener { change -> if (change < 0) stop() }
        .build()
    private var player: MediaPlayer? = null

    var playing by mutableStateOf<IncludedRingtone?>(null)
        private set

    fun toggle(ringtone: IncludedRingtone) {
        val wasPlaying = playing == ringtone
        stop()
        if (!wasPlaying) play(ringtone)
    }

    fun stop() {
        player?.release()
        player = null
        playing = null
        audioManager.abandonAudioFocusRequest(focusRequest)
    }

    private fun play(ringtone: IncludedRingtone) {
        if (audioManager.requestAudioFocus(focusRequest) != AudioManager.AUDIOFOCUS_REQUEST_GRANTED) return
        val created = MediaPlayer.create(
            context,
            ringtone.soundRes,
            attributes,
            audioManager.generateAudioSessionId(),
        )
        if (created == null) {
            stop()
            return
        }
        player = created
        playing = ringtone
        created.setOnCompletionListener { stop() }
        created.start()
    }
}

@Composable
internal fun rememberRingtonePreview(): RingtonePreview {
    val context = LocalContext.current.applicationContext
    val preview = remember(context) { RingtonePreview(context) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { preview.stop() }
    DisposableEffect(preview) {
        onDispose { preview.stop() }
    }
    return preview
}

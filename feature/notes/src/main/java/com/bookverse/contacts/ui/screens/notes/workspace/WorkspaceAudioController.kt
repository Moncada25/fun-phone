package com.bookverse.contacts.ui.screens.notes.workspace

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.bookverse.contacts.utils.WorkspaceAudioStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale

private const val RECORDING_BIT_RATE = 128_000
private const val RECORDING_SAMPLE_RATE = 44_100
private const val TICK_MILLIS = 100L

fun formatAudioTime(ms: Long): String {
    val totalSeconds = ms.coerceAtLeast(0) / 1000
    val hours = totalSeconds / 3600
    val minutes = (totalSeconds % 3600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
    }
}

@Stable
class WorkspaceAudioController(
    context: Context,
    private val scope: CoroutineScope,
) {
    private val appContext = context.applicationContext
    private var recorder: MediaRecorder? = null
    private var recordingFileName: String? = null
    private var recordingStartedAt = 0L
    private var recordingJob: Job? = null
    private var player: MediaPlayer? = null
    private var playbackJob: Job? = null

    private val _recordingElapsedMs = MutableStateFlow<Long?>(null)
    val recordingElapsedMs: StateFlow<Long?> = _recordingElapsedMs.asStateFlow()

    private val _playingFileName = MutableStateFlow<String?>(null)
    val playingFileName: StateFlow<String?> = _playingFileName.asStateFlow()

    private val _loadedFileName = MutableStateFlow<String?>(null)
    val loadedFileName: StateFlow<String?> = _loadedFileName.asStateFlow()

    private val _playbackPositionMs = MutableStateFlow(0L)
    val playbackPositionMs: StateFlow<Long> = _playbackPositionMs.asStateFlow()

    fun startRecording(): Boolean {
        if (recorder != null) return true
        stopPlayback()
        val fileName = WorkspaceAudioStore.newFileName()
        val file = WorkspaceAudioStore.fileFor(appContext, fileName) ?: return false
        val newRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(appContext)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        return try {
            newRecorder.setAudioSource(MediaRecorder.AudioSource.MIC)
            newRecorder.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            newRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            newRecorder.setAudioEncodingBitRate(RECORDING_BIT_RATE)
            newRecorder.setAudioSamplingRate(RECORDING_SAMPLE_RATE)
            newRecorder.setOutputFile(file.absolutePath)
            newRecorder.prepare()
            newRecorder.start()
            recorder = newRecorder
            recordingFileName = fileName
            recordingStartedAt = SystemClock.elapsedRealtime()
            _recordingElapsedMs.value = 0L
            recordingJob = scope.launch {
                while (isActive) {
                    delay(TICK_MILLIS)
                    _recordingElapsedMs.value = SystemClock.elapsedRealtime() - recordingStartedAt
                }
            }
            true
        } catch (_: Exception) {
            runCatching { newRecorder.release() }
            file.delete()
            false
        }
    }

    fun stopRecording(): Pair<String, Long>? {
        val activeRecorder = recorder ?: return null
        val fileName = recordingFileName ?: return null
        val durationMs = SystemClock.elapsedRealtime() - recordingStartedAt
        val stopped = runCatching { activeRecorder.stop() }.isSuccess
        clearRecorder(activeRecorder)
        val file = WorkspaceAudioStore.fileFor(appContext, fileName)
        if (!stopped || file == null || !file.exists() || file.length() == 0L) {
            file?.delete()
            return null
        }
        return fileName to durationMs
    }

    fun cancelRecording() {
        val activeRecorder = recorder ?: return
        val fileName = recordingFileName
        runCatching { activeRecorder.stop() }
        clearRecorder(activeRecorder)
        fileName?.let { WorkspaceAudioStore.fileFor(appContext, it)?.delete() }
    }

    private fun clearRecorder(activeRecorder: MediaRecorder) {
        recordingJob?.cancel()
        recordingJob = null
        runCatching { activeRecorder.release() }
        recorder = null
        recordingFileName = null
        _recordingElapsedMs.value = null
    }

    fun togglePlayback(fileName: String): Boolean {
        if (recorder != null) return false
        val current = player
        if (current != null && _loadedFileName.value == fileName) {
            if (current.isPlaying) {
                current.pause()
                _playingFileName.value = null
                playbackJob?.cancel()
            } else {
                current.start()
                _playingFileName.value = fileName
                trackPlayback(current)
            }
            return true
        }
        stopPlayback()
        val file = WorkspaceAudioStore.fileFor(appContext, fileName)?.takeIf { it.exists() } ?: return false
        val newPlayer = MediaPlayer()
        return try {
            newPlayer.setDataSource(file.absolutePath)
            newPlayer.prepare()
            newPlayer.setOnCompletionListener { stopPlayback() }
            newPlayer.start()
            player = newPlayer
            _loadedFileName.value = fileName
            _playingFileName.value = fileName
            _playbackPositionMs.value = 0L
            trackPlayback(newPlayer)
            true
        } catch (_: Exception) {
            runCatching { newPlayer.release() }
            false
        }
    }

    fun seekTo(fileName: String, positionMs: Long) {
        val current = player ?: return
        if (_loadedFileName.value != fileName) return
        runCatching {
            current.seekTo(positionMs.coerceIn(0L, current.duration.toLong()).toInt())
            _playbackPositionMs.value = current.currentPosition.toLong()
        }
    }

    fun stopIfMissing(existing: Set<String>) {
        val loaded = _loadedFileName.value ?: return
        if (loaded !in existing) stopPlayback()
    }

    private fun trackPlayback(activePlayer: MediaPlayer) {
        playbackJob?.cancel()
        playbackJob = scope.launch {
            while (isActive) {
                runCatching { _playbackPositionMs.value = activePlayer.currentPosition.toLong() }
                delay(TICK_MILLIS)
            }
        }
    }

    private fun stopPlayback() {
        playbackJob?.cancel()
        playbackJob = null
        player?.let { active -> runCatching { active.release() } }
        player = null
        _loadedFileName.value = null
        _playingFileName.value = null
        _playbackPositionMs.value = 0L
    }

    fun release() {
        cancelRecording()
        stopPlayback()
    }
}

@Composable
fun rememberWorkspaceAudioController(
    onRecordingInterrupted: (fileName: String, durationMs: Long) -> Unit,
): WorkspaceAudioController {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val controller = remember(context) { WorkspaceAudioController(context, scope) }
    val currentOnInterrupted by rememberUpdatedState(onRecordingInterrupted)
    DisposableEffect(controller) {
        onDispose {
            controller.stopRecording()?.let { (fileName, durationMs) -> currentOnInterrupted(fileName, durationMs) }
            controller.release()
        }
    }
    return controller
}

package com.bookverse.contacts.ui.viewmodel

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bookverse.contacts.diagnostics.DiagnosticEvent
import com.bookverse.contacts.diagnostics.DiagnosticLog
import com.bookverse.contacts.domain.pomodoro.PomodoroServiceController
import com.bookverse.contacts.domain.pomodoro.PomodoroSession
import com.bookverse.contacts.service.PomodoroService
import com.bookverse.contacts.settings.AppDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class PomodoroTimerState {
    IDLE,
    WORK,
    BREAK,
    PAUSED
}

data class PomodoroSettings(
    val workMinutes: Int = 25,
    val breakMinutes: Int = 5,
    val longBreakMinutes: Int = 15,
    val sessionsUntilLongBreak: Int = 4
)

class PomodoroViewModel(application: Application) : AndroidViewModel(application) {
    private val settingsStore = PomodoroSettingsStore(AppDataStore.getDataStore(application))
    private var settingsEdited = false

    private val _settings = MutableStateFlow(PomodoroSettings())
    val settings: StateFlow<PomodoroSettings> = _settings.asStateFlow()

    private val session = PomodoroSession(
        scope = viewModelScope,
        elapsedMillis = SystemClock::elapsedRealtime,
        service = AndroidPomodoroServiceController(application),
        settings = { _settings.value },
    )

    val timerState: StateFlow<PomodoroTimerState> = session.timerState
    val timeLeftSeconds: StateFlow<Int> = session.timeLeftSeconds
    val totalSeconds: StateFlow<Int> = session.totalSeconds
    val completedSessions: StateFlow<Int> = session.completedSessions

    init {
        viewModelScope.launch {
            val stored = runCatching { settingsStore.load() }.getOrNull() ?: return@launch
            if (!settingsEdited) {
                _settings.value = stored
            }
        }
    }

    fun updateSettings(newSettings: PomodoroSettings) {
        settingsEdited = true
        _settings.value = newSettings
        viewModelScope.launch {
            runCatching { settingsStore.save(newSettings) }
        }
        session.showIdleDuration(newSettings.workMinutes)
    }

    fun startWorkSession() = session.startWork()

    fun startBreakSession() = session.startBreak()

    fun pauseTimer() = session.pause()

    fun resumeTimer() = session.resume()

    fun resetTimer() = session.reset()

    fun skipSession() = session.skip()

    override fun onCleared() {
        super.onCleared()
        session.close()
    }
}

private class AndroidPomodoroServiceController(private val application: Application) : PomodoroServiceController {
    override fun startWork(timeLeftSeconds: Int, totalSeconds: Int) = send {
        PomodoroService.startWorkSession(application, timeLeftSeconds, totalSeconds)
    }

    override fun startBreak(timeLeftSeconds: Int, totalSeconds: Int) = send {
        PomodoroService.startBreakSession(application, timeLeftSeconds, totalSeconds)
    }

    override fun pause(timeLeftSeconds: Int) = send { PomodoroService.pauseTimer(application, timeLeftSeconds) }

    override fun complete() = send { PomodoroService.completeTimer(application) }

    override fun stop() = send { PomodoroService.stopTimer(application) }

    private fun send(command: () -> Unit) {
        try {
            command()
        } catch (_: IllegalStateException) {
            DiagnosticLog.error(DiagnosticEvent.POMODORO_TIMER_START_FAILED)
        }
    }
}

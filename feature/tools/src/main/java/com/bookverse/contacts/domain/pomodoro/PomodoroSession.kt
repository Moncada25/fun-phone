package com.bookverse.contacts.domain.pomodoro

import com.bookverse.contacts.ui.viewmodel.PomodoroSettings
import com.bookverse.contacts.ui.viewmodel.PomodoroTimerState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

interface PomodoroServiceController {
    fun startWork(timeLeftSeconds: Int, totalSeconds: Int)
    fun startBreak(timeLeftSeconds: Int, totalSeconds: Int)
    fun pause(timeLeftSeconds: Int)
    fun complete()
    fun stop()
}

class PomodoroSession(
    private val scope: CoroutineScope,
    private val elapsedMillis: () -> Long,
    private val service: PomodoroServiceController,
    private val settings: () -> PomodoroSettings,
) {
    private val _timerState = MutableStateFlow(PomodoroTimerState.IDLE)
    val timerState: StateFlow<PomodoroTimerState> = _timerState.asStateFlow()

    private val _timeLeftSeconds = MutableStateFlow(0)
    val timeLeftSeconds: StateFlow<Int> = _timeLeftSeconds.asStateFlow()

    private val _totalSeconds = MutableStateFlow(0)
    val totalSeconds: StateFlow<Int> = _totalSeconds.asStateFlow()

    private val _completedSessions = MutableStateFlow(0)
    val completedSessions: StateFlow<Int> = _completedSessions.asStateFlow()

    private var timerJob: Job? = null
    private var pausedFrom: PomodoroTimerState? = null
    private var endsAtMillis = 0L

    fun showIdleDuration(workMinutes: Int) {
        if (_timerState.value != PomodoroTimerState.IDLE) return
        _timeLeftSeconds.value = workMinutes * 60
        _totalSeconds.value = workMinutes * 60
    }

    fun startWork() {
        begin(PomodoroTimerState.WORK, settings().workMinutes * 60)
    }

    fun startBreak() {
        val current = settings()
        val isLongBreak = _completedSessions.value > 0 &&
            _completedSessions.value % current.sessionsUntilLongBreak == 0
        begin(
            PomodoroTimerState.BREAK,
            (if (isLongBreak) current.longBreakMinutes else current.breakMinutes) * 60,
        )
    }

    fun pause() {
        val running = _timerState.value
        if (running != PomodoroTimerState.WORK && running != PomodoroTimerState.BREAK) return
        timerJob?.cancel()
        pausedFrom = running
        _timeLeftSeconds.value = secondsUntil(endsAtMillis)
        _timerState.value = PomodoroTimerState.PAUSED
        service.pause(_timeLeftSeconds.value)
    }

    fun resume() {
        val phase = pausedFrom ?: return
        if (_timerState.value != PomodoroTimerState.PAUSED) return
        run(phase)
    }

    fun reset() {
        timerJob?.cancel()
        pausedFrom = null
        _timerState.value = PomodoroTimerState.IDLE
        _timeLeftSeconds.value = settings().workMinutes * 60
        _totalSeconds.value = settings().workMinutes * 60
        _completedSessions.value = 0
        service.stop()
    }

    fun skip() {
        val phase = when (_timerState.value) {
            PomodoroTimerState.PAUSED -> pausedFrom
            PomodoroTimerState.IDLE -> null
            else -> _timerState.value
        } ?: return
        timerJob?.cancel()
        if (phase == PomodoroTimerState.WORK) {
            _completedSessions.value += 1
            startBreak()
        } else {
            startWork()
        }
    }

    fun close() {
        timerJob?.cancel()
        if (_timerState.value != PomodoroTimerState.IDLE) service.stop()
    }

    private fun begin(phase: PomodoroTimerState, seconds: Int) {
        _totalSeconds.value = seconds
        _timeLeftSeconds.value = seconds
        run(phase)
    }

    private fun run(phase: PomodoroTimerState) {
        timerJob?.cancel()
        pausedFrom = null
        _timerState.value = phase
        val startedWith = _timeLeftSeconds.value
        if (phase == PomodoroTimerState.WORK) {
            service.startWork(startedWith, _totalSeconds.value)
        } else {
            service.startBreak(startedWith, _totalSeconds.value)
        }
        val endsAt = elapsedMillis() + startedWith * MILLIS_PER_SECOND
        endsAtMillis = endsAt
        timerJob = scope.launch {
            while (true) {
                val remainingMillis = endsAt - elapsedMillis()
                if (remainingMillis <= 0) break
                _timeLeftSeconds.value = secondsUntil(endsAt)
                delay(minOf(TICK_MILLIS, remainingMillis))
            }
            _timeLeftSeconds.value = 0
            if (phase == PomodoroTimerState.WORK) _completedSessions.value += 1
            _timerState.value = PomodoroTimerState.IDLE
            service.complete()
        }
    }

    private fun secondsUntil(endsAt: Long): Int =
        ((endsAt - elapsedMillis()).coerceAtLeast(0) + MILLIS_PER_SECOND - 1).div(MILLIS_PER_SECOND).toInt()

    private companion object {
        const val MILLIS_PER_SECOND = 1000L
        const val TICK_MILLIS = 250L
    }
}

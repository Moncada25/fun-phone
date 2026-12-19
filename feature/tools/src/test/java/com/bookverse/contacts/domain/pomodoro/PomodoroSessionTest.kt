package com.bookverse.contacts.domain.pomodoro

import com.bookverse.contacts.ui.viewmodel.PomodoroSettings
import com.bookverse.contacts.ui.viewmodel.PomodoroTimerState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PomodoroSessionTest {
    private val dispatcher = StandardTestDispatcher()
    private val scope = TestScope(dispatcher)
    private val service = RecordingService()
    private val settings = PomodoroSettings(workMinutes = 25, breakMinutes = 5, longBreakMinutes = 15, sessionsUntilLongBreak = 4)
    private val session = PomodoroSession(
        scope = scope.backgroundScope,
        elapsedMillis = { scope.testScheduler.currentTime },
        service = service,
        settings = { settings },
    )

    @Test
    fun aWorkSessionEndsOnItsOwnAndTellsTheService() = scope.runTest {
        session.startWork()
        runCurrent()
        assertEquals(1500, session.timeLeftSeconds.value)

        advanceTimeBy(1_499_000)
        runCurrent()
        assertEquals(PomodoroTimerState.WORK, session.timerState.value)
        assertEquals(1, session.timeLeftSeconds.value)

        advanceTimeBy(1_500)
        assertEquals(PomodoroTimerState.IDLE, session.timerState.value)
        assertEquals(0, session.timeLeftSeconds.value)
        assertEquals(1, session.completedSessions.value)
        assertEquals(listOf("work 1500/1500", "complete"), service.commands)
    }

    @Test
    fun resumingTheSecondWorkSessionKeepsItAWorkSession() = scope.runTest {
        session.startWork()
        advanceTimeBy(1_501_000)
        session.startWork()
        advanceTimeBy(60_000)

        session.pause()
        advanceTimeBy(600_000)
        assertEquals(PomodoroTimerState.PAUSED, session.timerState.value)
        assertEquals(1440, session.timeLeftSeconds.value)

        session.resume()
        runCurrent()
        assertEquals(PomodoroTimerState.WORK, session.timerState.value)

        advanceTimeBy(1_441_000)
        assertEquals(PomodoroTimerState.IDLE, session.timerState.value)
        assertEquals(2, session.completedSessions.value)
        assertEquals("work 1440/1500", service.commands[service.commands.size - 2])
    }

    @Test
    fun skippingWhilePausedMovesOnFromThePausedPhase() = scope.runTest {
        session.startWork()
        advanceTimeBy(10_000)
        session.pause()

        session.skip()
        runCurrent()

        assertEquals(PomodoroTimerState.BREAK, session.timerState.value)
        assertEquals(1, session.completedSessions.value)
        assertEquals(300, session.timeLeftSeconds.value)
    }

    @Test
    fun everyFourthBreakIsALongOne() = scope.runTest {
        repeat(4) {
            session.startWork()
            advanceTimeBy(1_501_000)
        }

        session.startBreak()
        runCurrent()

        assertEquals(900, session.totalSeconds.value)
    }

    @Test
    fun closingARunningSessionStopsTheService() = scope.runTest {
        session.startWork()
        runCurrent()

        session.close()

        assertEquals("stop", service.commands.last())
    }

    private class RecordingService : PomodoroServiceController {
        val commands = mutableListOf<String>()

        override fun startWork(timeLeftSeconds: Int, totalSeconds: Int) {
            commands += "work $timeLeftSeconds/$totalSeconds"
        }

        override fun startBreak(timeLeftSeconds: Int, totalSeconds: Int) {
            commands += "break $timeLeftSeconds/$totalSeconds"
        }

        override fun pause(timeLeftSeconds: Int) {
            commands += "pause $timeLeftSeconds"
        }

        override fun complete() {
            commands += "complete"
        }

        override fun stop() {
            commands += "stop"
        }
    }
}

package com.bookverse.contacts.domain.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SongSessionPolicyTest {
    private val piped = SongSessionState(SongCaptureMode.PIPED, startedAtMillis = 0)
    private val microphone = SongSessionState(SongCaptureMode.MICROPHONE, startedAtMillis = 0)

    @Test
    fun keepsListeningThroughInstrumentalBreaks() {
        var state = microphone
        repeat(30) { phrase ->
            val (next, step) = SongSessionPolicy.next(state, SongPhraseOutcome.SILENCE, phrase * 5_000L, stopping = false)
            assertEquals(SongSessionStep.Continue(SongSessionPolicy.RESTART_DELAY_MILLIS, false), step)
            state = next
        }
    }

    @Test
    fun stopsWhenTheUserStopsOrTheSessionLimitIsReached() {
        assertEquals(
            SongSessionStep.Finish,
            SongSessionPolicy.next(piped, SongPhraseOutcome.TEXT, 1_000, stopping = true).second,
        )
        assertEquals(
            SongSessionStep.Finish,
            SongSessionPolicy.next(piped, SongPhraseOutcome.TEXT, SongSessionPolicy.MAX_SESSION_MILLIS, false).second,
        )
    }

    @Test
    fun textProvesThePipeAndClearsFailures() {
        val (state, step) = SongSessionPolicy.next(
            piped.copy(consecutiveFailures = 1),
            SongPhraseOutcome.TEXT,
            3_000,
            stopping = false,
        )

        assertTrue(state.heardText)
        assertEquals(0, state.consecutiveFailures)
        assertEquals(SongSessionStep.Continue(SongSessionPolicy.RESTART_DELAY_MILLIS, false), step)
    }

    @Test
    fun anUnprovenPipeFallsBackToTheMicrophoneAfterRepeatedFailures() {
        val (afterFirst, firstStep) = SongSessionPolicy.next(piped, SongPhraseOutcome.FAILURE, 500, false)
        assertEquals(SongSessionStep.Continue(SongSessionPolicy.RETRY_DELAY_MILLIS, true), firstStep)

        val (afterSecond, secondStep) = SongSessionPolicy.next(afterFirst, SongPhraseOutcome.FAILURE, 1_000, false)
        assertEquals(SongSessionStep.FallBackToMicrophone, secondStep)
        assertEquals(SongCaptureMode.MICROPHONE, afterSecond.mode)
        assertEquals(0, afterSecond.consecutiveFailures)
    }

    @Test
    fun anUnprovenPipeFallsBackWhenItStaysSilentPastTheProofWindow() {
        val early = SongSessionPolicy.next(piped, SongPhraseOutcome.SILENCE, 8_000, false).second
        val late = SongSessionPolicy.next(
            piped,
            SongPhraseOutcome.SILENCE,
            SongSessionPolicy.PIPED_PROOF_WINDOW_MILLIS,
            false,
        ).second

        assertEquals(SongSessionStep.Continue(SongSessionPolicy.RESTART_DELAY_MILLIS, false), early)
        assertEquals(SongSessionStep.FallBackToMicrophone, late)
    }

    @Test
    fun aProvenPipeSurvivesSilenceAndOnlyFailsAfterRepeatedErrors() {
        var state = piped.copy(heardText = true)
        assertEquals(
            SongSessionStep.Continue(SongSessionPolicy.RESTART_DELAY_MILLIS, false),
            SongSessionPolicy.next(state, SongPhraseOutcome.SILENCE, 60_000, false).second,
        )
        repeat(SongSessionPolicy.MAX_FAILURES - 1) {
            val (next, step) = SongSessionPolicy.next(state, SongPhraseOutcome.BUSY, 61_000, false)
            assertEquals(SongSessionStep.Continue(SongSessionPolicy.RETRY_DELAY_MILLIS, true), step)
            state = next
        }
        assertEquals(SongSessionStep.Fail, SongSessionPolicy.next(state, SongPhraseOutcome.FAILURE, 62_000, false).second)
    }
}

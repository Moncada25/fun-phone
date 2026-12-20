package com.bookverse.contacts.speech

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TranscriptionSessionPolicyTest {
    private val restart = TranscriptionStep.Continue(TranscriptionSessionPolicy.RESTART_DELAY_MILLIS, false)
    private val retry = TranscriptionStep.Continue(TranscriptionSessionPolicy.RETRY_DELAY_MILLIS, true)

    private fun state(profile: TranscriptionProfile, path: CapturePath = CapturePath.PIPED, heard: Boolean = false) =
        TranscriptionSessionState(profile, path, startedAtMillis = 0, heardText = heard)

    private fun step(
        state: TranscriptionSessionState,
        outcome: PhraseOutcome,
        context: PhraseContext = PhraseContext(nowMillis = 1_000),
    ) = TranscriptionSessionPolicy.next(state, outcome, context)

    @Test
    fun dictationEndsAfterOnePhrase() {
        val dictation = state(TranscriptionProfile.DICTATION)

        assertEquals(TranscriptionStep.Finish, step(dictation, PhraseOutcome.TEXT).second)
        assertEquals(TranscriptionStep.Finish, step(dictation, PhraseOutcome.SILENCE).second)
    }

    @Test
    fun dictationFallsBackWhenAnUnprovenPipeHeardAudioButNoText() {
        val (next, taken) = step(
            state(TranscriptionProfile.DICTATION),
            PhraseOutcome.SILENCE,
            PhraseContext(nowMillis = 3_000, heardLoudAudio = true),
        )

        assertEquals(TranscriptionStep.FallBackToMicrophone, taken)
        assertEquals(CapturePath.MICROPHONE, next.path)
        assertEquals(
            TranscriptionStep.Finish,
            step(
                state(TranscriptionProfile.DICTATION, heard = true),
                PhraseOutcome.SILENCE,
                PhraseContext(nowMillis = 3_000, heardLoudAudio = true),
            ).second,
        )
    }

    @Test
    fun continuousKeepsListeningThroughInstrumentalBreaks() {
        var current = state(TranscriptionProfile.CONTINUOUS, CapturePath.MICROPHONE)
        repeat(30) { phrase ->
            val (next, taken) = step(current, PhraseOutcome.SILENCE, PhraseContext(nowMillis = phrase * 5_000L))
            assertEquals(restart, taken)
            current = next
        }
    }

    @Test
    fun continuousStopsWhenAskedOrAtTheSessionLimit() {
        val continuous = state(TranscriptionProfile.CONTINUOUS)

        assertEquals(
            TranscriptionStep.Finish,
            step(continuous, PhraseOutcome.TEXT, PhraseContext(nowMillis = 1_000, stopping = true)).second,
        )
        assertEquals(
            TranscriptionStep.Finish,
            step(
                continuous,
                PhraseOutcome.TEXT,
                PhraseContext(nowMillis = TranscriptionSessionPolicy.MAX_CONTINUOUS_MILLIS),
            ).second,
        )
    }

    @Test
    fun textProvesThePipeAndClearsFailures() {
        val (next, taken) = step(
            state(TranscriptionProfile.CONTINUOUS).copy(consecutiveFailures = 1),
            PhraseOutcome.TEXT,
        )

        assertTrue(next.heardText)
        assertEquals(0, next.consecutiveFailures)
        assertEquals(restart, taken)
    }

    @Test
    fun anUnprovenMicrophonePipeFallsBackAfterRepeatedFailures() {
        val (afterFirst, first) = step(state(TranscriptionProfile.CONTINUOUS), PhraseOutcome.FAILURE)
        val (afterSecond, second) = step(afterFirst, PhraseOutcome.FAILURE)

        assertEquals(retry, first)
        assertEquals(TranscriptionStep.FallBackToMicrophone, second)
        assertEquals(CapturePath.MICROPHONE, afterSecond.path)
        assertEquals(0, afterSecond.consecutiveFailures)
    }

    @Test
    fun anUnprovenContinuousPipeFallsBackWhenSilentPastTheProofWindow() {
        val continuous = state(TranscriptionProfile.CONTINUOUS)

        assertEquals(restart, step(continuous, PhraseOutcome.SILENCE, PhraseContext(nowMillis = 8_000)).second)
        assertEquals(
            TranscriptionStep.FallBackToMicrophone,
            step(
                continuous,
                PhraseOutcome.SILENCE,
                PhraseContext(nowMillis = TranscriptionSessionPolicy.PIPED_PROOF_WINDOW_MILLIS),
            ).second,
        )
    }

    @Test
    fun aProvenPipeOnlyFailsAfterRepeatedErrors() {
        var current = state(TranscriptionProfile.CONTINUOUS, heard = true)
        repeat(TranscriptionSessionPolicy.MAX_FAILURES - 1) {
            val (next, taken) = step(current, PhraseOutcome.BUSY)
            assertEquals(retry, taken)
            current = next
        }

        assertEquals(TranscriptionStep.Fail, step(current, PhraseOutcome.FAILURE).second)
    }

    @Test
    fun fileKeepsGoingThroughSilenceUntilTheAudioIsExhausted() {
        val file = state(TranscriptionProfile.FILE)

        assertEquals(restart, step(file, PhraseOutcome.SILENCE, PhraseContext(nowMillis = 90_000)).second)
        assertEquals(restart, step(file, PhraseOutcome.TEXT).second)
        assertEquals(
            TranscriptionStep.Finish,
            step(file, PhraseOutcome.TEXT, PhraseContext(nowMillis = 1_000, sourceExhausted = true)).second,
        )
    }

    @Test
    fun fileFailsInsteadOfFallingBackToTheMicrophone() {
        val (afterFirst, first) = step(state(TranscriptionProfile.FILE), PhraseOutcome.FAILURE)

        assertEquals(retry, first)
        assertEquals(TranscriptionStep.Fail, step(afterFirst, PhraseOutcome.FAILURE).second)
    }
}

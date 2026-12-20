package com.bookverse.contacts.domain.voice

enum class SongCaptureMode { PIPED, MICROPHONE }

enum class SongPhraseOutcome { TEXT, SILENCE, BUSY, FAILURE }

data class SongSessionState(
    val mode: SongCaptureMode,
    val startedAtMillis: Long,
    val heardText: Boolean = false,
    val consecutiveFailures: Int = 0,
)

sealed interface SongSessionStep {
    data class Continue(val delayMillis: Long, val recreateRecognizer: Boolean) : SongSessionStep
    data object FallBackToMicrophone : SongSessionStep
    data object Finish : SongSessionStep
    data object Fail : SongSessionStep
}

object SongSessionPolicy {
    const val MAX_SESSION_MILLIS = 10 * 60 * 1000L
    const val PIPED_PROOF_WINDOW_MILLIS = 20_000L
    const val RESTART_DELAY_MILLIS = 120L
    const val RETRY_DELAY_MILLIS = 400L
    const val MAX_FAILURES = 4
    const val MAX_UNPROVEN_PIPED_FAILURES = 2

    fun next(
        state: SongSessionState,
        outcome: SongPhraseOutcome,
        nowMillis: Long,
        stopping: Boolean,
    ): Pair<SongSessionState, SongSessionStep> {
        val elapsed = nowMillis - state.startedAtMillis
        if (stopping || elapsed >= MAX_SESSION_MILLIS) return state to SongSessionStep.Finish
        val unprovenPipe = state.mode == SongCaptureMode.PIPED && !state.heardText
        return when (outcome) {
            SongPhraseOutcome.TEXT ->
                state.copy(heardText = true, consecutiveFailures = 0) to
                    SongSessionStep.Continue(RESTART_DELAY_MILLIS, recreateRecognizer = false)

            SongPhraseOutcome.SILENCE ->
                if (unprovenPipe && elapsed >= PIPED_PROOF_WINDOW_MILLIS) {
                    fallBack(state)
                } else {
                    state.copy(consecutiveFailures = 0) to
                        SongSessionStep.Continue(RESTART_DELAY_MILLIS, recreateRecognizer = false)
                }

            SongPhraseOutcome.BUSY, SongPhraseOutcome.FAILURE -> {
                val failures = state.consecutiveFailures + 1
                when {
                    unprovenPipe && failures >= MAX_UNPROVEN_PIPED_FAILURES -> fallBack(state)
                    failures >= MAX_FAILURES -> state to SongSessionStep.Fail
                    else -> state.copy(consecutiveFailures = failures) to
                        SongSessionStep.Continue(RETRY_DELAY_MILLIS, recreateRecognizer = true)
                }
            }
        }
    }

    private fun fallBack(state: SongSessionState) =
        SongSessionState(SongCaptureMode.MICROPHONE, state.startedAtMillis) to SongSessionStep.FallBackToMicrophone
}

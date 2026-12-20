package com.bookverse.contacts.speech

enum class TranscriptionProfile { DICTATION, CONTINUOUS, FILE }

internal enum class CapturePath { PIPED, MICROPHONE }

internal enum class PhraseOutcome { TEXT, SILENCE, BUSY, FAILURE }

internal data class TranscriptionSessionState(
    val profile: TranscriptionProfile,
    val path: CapturePath,
    val startedAtMillis: Long,
    val heardText: Boolean = false,
    val consecutiveFailures: Int = 0,
)

internal data class PhraseContext(
    val nowMillis: Long,
    val stopping: Boolean = false,
    val sourceExhausted: Boolean = false,
    val heardLoudAudio: Boolean = false,
)

internal sealed interface TranscriptionStep {
    data class Continue(val delayMillis: Long, val recreateRecognizer: Boolean) : TranscriptionStep
    data object FallBackToMicrophone : TranscriptionStep
    data object Finish : TranscriptionStep
    data object Fail : TranscriptionStep
}

internal object TranscriptionSessionPolicy {
    const val MAX_CONTINUOUS_MILLIS = 10 * 60 * 1000L
    const val PIPED_PROOF_WINDOW_MILLIS = 20_000L
    const val RESTART_DELAY_MILLIS = 120L
    const val RETRY_DELAY_MILLIS = 400L
    const val MAX_FAILURES = 4
    const val MAX_UNPROVEN_PIPED_FAILURES = 2

    private val restart = TranscriptionStep.Continue(RESTART_DELAY_MILLIS, recreateRecognizer = false)
    private val retry = TranscriptionStep.Continue(RETRY_DELAY_MILLIS, recreateRecognizer = true)

    fun next(
        state: TranscriptionSessionState,
        outcome: PhraseOutcome,
        context: PhraseContext,
    ): Pair<TranscriptionSessionState, TranscriptionStep> {
        val elapsed = context.nowMillis - state.startedAtMillis
        val continuousLimit = state.profile == TranscriptionProfile.CONTINUOUS && elapsed >= MAX_CONTINUOUS_MILLIS
        if (context.stopping || continuousLimit || context.sourceExhausted) {
            return state to TranscriptionStep.Finish
        }
        val unprovenPipe = state.path == CapturePath.PIPED && !state.heardText
        return when (outcome) {
            PhraseOutcome.TEXT -> {
                val heard = state.copy(heardText = true, consecutiveFailures = 0)
                heard to if (state.profile == TranscriptionProfile.DICTATION) TranscriptionStep.Finish else restart
            }

            PhraseOutcome.SILENCE -> when (state.profile) {
                TranscriptionProfile.DICTATION ->
                    if (unprovenPipe && context.heardLoudAudio) fallBack(state) else state to TranscriptionStep.Finish

                TranscriptionProfile.CONTINUOUS ->
                    if (unprovenPipe && elapsed >= PIPED_PROOF_WINDOW_MILLIS) {
                        fallBack(state)
                    } else {
                        state.copy(consecutiveFailures = 0) to restart
                    }

                TranscriptionProfile.FILE -> state.copy(consecutiveFailures = 0) to restart
            }

            PhraseOutcome.BUSY, PhraseOutcome.FAILURE -> {
                val failures = state.consecutiveFailures + 1
                when {
                    unprovenPipe && failures >= MAX_UNPROVEN_PIPED_FAILURES -> fallBack(state)
                    failures >= MAX_FAILURES -> state to TranscriptionStep.Fail
                    else -> state.copy(consecutiveFailures = failures) to retry
                }
            }
        }
    }

    private fun fallBack(state: TranscriptionSessionState) =
        if (state.profile == TranscriptionProfile.FILE) {
            state to TranscriptionStep.Fail
        } else {
            state.copy(path = CapturePath.MICROPHONE, heardText = false, consecutiveFailures = 0) to
                TranscriptionStep.FallBackToMicrophone
        }
}

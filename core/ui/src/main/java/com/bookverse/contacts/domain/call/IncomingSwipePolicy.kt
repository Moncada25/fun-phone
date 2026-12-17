package com.bookverse.contacts.domain.call

import kotlin.math.abs

enum class IncomingSwipeAction {
    ANSWER,
    REJECT,
}

object IncomingSwipePolicy {
    const val DISTANCE_THRESHOLD_FRACTION = 0.28f
    const val FLING_VELOCITY_THRESHOLD_PX = 700f
    const val END_REACHED_FRACTION = 0.9f

    fun actionFor(
        towardAnswerOffset: Float,
        maxDrag: Float,
        velocity: Float,
    ): IncomingSwipeAction? {
        if (maxDrag <= 0f) return null
        val threshold = maxDrag * DISTANCE_THRESHOLD_FRACTION
        val flung = abs(velocity) > FLING_VELOCITY_THRESHOLD_PX
        return when {
            towardAnswerOffset > threshold || (flung && towardAnswerOffset > 0f) -> IncomingSwipeAction.ANSWER
            towardAnswerOffset < -threshold || (flung && towardAnswerOffset < 0f) -> IncomingSwipeAction.REJECT
            else -> null
        }
    }

    fun actionAtEnd(
        towardAnswerOffset: Float,
        maxDrag: Float,
    ): IncomingSwipeAction? {
        if (maxDrag <= 0f) return null
        val end = maxDrag * END_REACHED_FRACTION
        return when {
            towardAnswerOffset >= end -> IncomingSwipeAction.ANSWER
            towardAnswerOffset <= -end -> IncomingSwipeAction.REJECT
            else -> null
        }
    }
}

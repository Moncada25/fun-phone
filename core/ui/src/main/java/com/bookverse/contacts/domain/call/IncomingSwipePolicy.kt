package com.bookverse.contacts.domain.call

enum class IncomingSwipeAction {
    ANSWER,
    REJECT,
}

object IncomingSwipePolicy {
    const val END_REACHED_FRACTION = 0.9f
    const val FULL_TRAVEL_FRACTION = 1f
    private const val FULL_TRAVEL_TOLERANCE_PX = 0.5f

    fun actionAtEnd(
        towardAnswerOffset: Float,
        maxDrag: Float,
        endFraction: Float = END_REACHED_FRACTION,
    ): IncomingSwipeAction? {
        if (maxDrag <= 0f) return null
        val end = maxDrag * endFraction - FULL_TRAVEL_TOLERANCE_PX
        return when {
            towardAnswerOffset >= end -> IncomingSwipeAction.ANSWER
            towardAnswerOffset <= -end -> IncomingSwipeAction.REJECT
            else -> null
        }
    }
}

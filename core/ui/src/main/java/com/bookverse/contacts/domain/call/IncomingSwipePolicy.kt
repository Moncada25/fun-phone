package com.bookverse.contacts.domain.call

enum class IncomingSwipeAction {
    ANSWER,
    REJECT,
}

object IncomingSwipePolicy {
    const val END_REACHED_FRACTION = 0.9f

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

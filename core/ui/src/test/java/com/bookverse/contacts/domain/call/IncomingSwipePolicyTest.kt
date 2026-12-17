package com.bookverse.contacts.domain.call

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IncomingSwipePolicyTest {
    private val maxDrag = 100f

    @Test
    fun answersWhenTheKnobReachesTheAnswerEnd() {
        assertEquals(
            IncomingSwipeAction.ANSWER,
            IncomingSwipePolicy.actionAtEnd(towardAnswerOffset = 90f, maxDrag = maxDrag),
        )
        assertEquals(
            IncomingSwipeAction.ANSWER,
            IncomingSwipePolicy.actionAtEnd(towardAnswerOffset = 100f, maxDrag = maxDrag),
        )
    }

    @Test
    fun rejectsWhenTheKnobReachesTheRejectEnd() {
        assertEquals(
            IncomingSwipeAction.REJECT,
            IncomingSwipePolicy.actionAtEnd(towardAnswerOffset = -90f, maxDrag = maxDrag),
        )
    }

    @Test
    fun snapsBackShortOfAnEnd() {
        assertNull(IncomingSwipePolicy.actionAtEnd(towardAnswerOffset = 89f, maxDrag = maxDrag))
        assertNull(IncomingSwipePolicy.actionAtEnd(towardAnswerOffset = -60f, maxDrag = maxDrag))
        assertNull(IncomingSwipePolicy.actionAtEnd(towardAnswerOffset = 0f, maxDrag = maxDrag))
    }

    @Test
    fun anUnmeasuredTrackNeverActs() {
        assertNull(IncomingSwipePolicy.actionAtEnd(towardAnswerOffset = 100f, maxDrag = 0f))
    }

    @Test
    fun theCircleActsOnlyAtTheFullTravel() {
        val full = IncomingSwipePolicy.FULL_TRAVEL_FRACTION
        assertEquals(
            IncomingSwipeAction.ANSWER,
            IncomingSwipePolicy.actionAtEnd(towardAnswerOffset = 100f, maxDrag = maxDrag, endFraction = full),
        )
        assertEquals(
            IncomingSwipeAction.REJECT,
            IncomingSwipePolicy.actionAtEnd(towardAnswerOffset = -100f, maxDrag = maxDrag, endFraction = full),
        )
        assertNull(IncomingSwipePolicy.actionAtEnd(towardAnswerOffset = 95f, maxDrag = maxDrag, endFraction = full))
        assertNull(IncomingSwipePolicy.actionAtEnd(towardAnswerOffset = -99f, maxDrag = maxDrag, endFraction = full))
    }
}

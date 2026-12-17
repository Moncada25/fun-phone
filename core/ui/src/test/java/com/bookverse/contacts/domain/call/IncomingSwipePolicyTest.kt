package com.bookverse.contacts.domain.call

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IncomingSwipePolicyTest {
    private val maxDrag = 100f

    @Test
    fun answersPastTheThresholdTowardAnswer() {
        assertEquals(
            IncomingSwipeAction.ANSWER,
            IncomingSwipePolicy.actionFor(towardAnswerOffset = 29f, maxDrag = maxDrag, velocity = 0f),
        )
    }

    @Test
    fun rejectsPastTheThresholdTowardReject() {
        assertEquals(
            IncomingSwipeAction.REJECT,
            IncomingSwipePolicy.actionFor(towardAnswerOffset = -29f, maxDrag = maxDrag, velocity = 0f),
        )
    }

    @Test
    fun shortSlowDragsSnapBack() {
        assertNull(IncomingSwipePolicy.actionFor(towardAnswerOffset = 27f, maxDrag = maxDrag, velocity = 100f))
        assertNull(IncomingSwipePolicy.actionFor(towardAnswerOffset = -27f, maxDrag = maxDrag, velocity = -100f))
    }

    @Test
    fun aFlingActsInTheDirectionTheKnobMoved() {
        assertEquals(
            IncomingSwipeAction.ANSWER,
            IncomingSwipePolicy.actionFor(towardAnswerOffset = 5f, maxDrag = maxDrag, velocity = 900f),
        )
        assertEquals(
            IncomingSwipeAction.REJECT,
            IncomingSwipePolicy.actionFor(towardAnswerOffset = -5f, maxDrag = maxDrag, velocity = -900f),
        )
    }

    @Test
    fun aFlingWithoutMovementDoesNothing() {
        assertNull(IncomingSwipePolicy.actionFor(towardAnswerOffset = 0f, maxDrag = maxDrag, velocity = 2000f))
    }

    @Test
    fun anUnmeasuredTrackNeverActs() {
        assertNull(IncomingSwipePolicy.actionFor(towardAnswerOffset = 50f, maxDrag = 0f, velocity = 2000f))
    }

    @Test
    fun theCircleActsOnlyWhenItReachesAnEnd() {
        assertEquals(
            IncomingSwipeAction.ANSWER,
            IncomingSwipePolicy.actionAtEnd(towardAnswerOffset = 90f, maxDrag = maxDrag),
        )
        assertEquals(
            IncomingSwipeAction.REJECT,
            IncomingSwipePolicy.actionAtEnd(towardAnswerOffset = -100f, maxDrag = maxDrag),
        )
    }

    @Test
    fun theCircleSnapsBackShortOfAnEnd() {
        assertNull(IncomingSwipePolicy.actionAtEnd(towardAnswerOffset = 89f, maxDrag = maxDrag))
        assertNull(IncomingSwipePolicy.actionAtEnd(towardAnswerOffset = -60f, maxDrag = maxDrag))
        assertNull(IncomingSwipePolicy.actionAtEnd(towardAnswerOffset = 100f, maxDrag = 0f))
    }
}

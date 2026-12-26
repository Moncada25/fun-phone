package com.bookverse.contacts.domain.call

import org.junit.Assert.assertEquals
import org.junit.Test

class HoldToConfirmPolicyTest {
    @Test
    fun ringFillsInStepWithTheHoldAndStaysWithinItsLimits() {
        assertEquals(0f, HoldToConfirmPolicy.progressAt(-10L), 0f)
        assertEquals(0f, HoldToConfirmPolicy.progressAt(0L), 0f)
        assertEquals(0.5f, HoldToConfirmPolicy.progressAt(HoldToConfirmPolicy.HOLD_MS / 2), 0.001f)
        assertEquals(1f, HoldToConfirmPolicy.progressAt(HoldToConfirmPolicy.HOLD_MS), 0f)
        assertEquals(1f, HoldToConfirmPolicy.progressAt(HoldToConfirmPolicy.HOLD_MS * 3), 0f)
    }
}

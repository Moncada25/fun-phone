package com.bookverse.contacts.domain.tools

import org.junit.Assert.assertEquals
import org.junit.Test

class ToolsGridPolicyTest {
    @Test
    fun phonesShowTwoColumnsAndWideWindowsShowMore() {
        assertEquals(2, ToolsGridPolicy.columns(availableWidthDp = 288f, fontScale = 1f))
        assertEquals(2, ToolsGridPolicy.columns(availableWidthDp = 379f, fontScale = 1f))
        assertEquals(4, ToolsGridPolicy.columns(availableWidthDp = 600f, fontScale = 1f))
        assertEquals(5, ToolsGridPolicy.columns(availableWidthDp = 1_200f, fontScale = 1f))
    }

    @Test
    fun largeTextUsesFewerColumnsAndNeverNone() {
        assertEquals(1, ToolsGridPolicy.columns(availableWidthDp = 379f, fontScale = 2f))
        assertEquals(1, ToolsGridPolicy.columns(availableWidthDp = 100f, fontScale = 1f))
    }

    @Test
    fun smallTextDoesNotSqueezeTheTiles() {
        assertEquals(2, ToolsGridPolicy.columns(availableWidthDp = 379f, fontScale = 0.8f))
    }
}

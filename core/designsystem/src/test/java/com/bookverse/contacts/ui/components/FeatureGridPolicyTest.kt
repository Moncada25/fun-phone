package com.bookverse.contacts.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class FeatureGridPolicyTest {
    @Test
    fun phonesShowFourColumnsAndWideWindowsShowSix() {
        assertEquals(4, FeatureGridPolicy.columns(availableWidthDp = 304f, fontScale = 1f, itemCount = 12))
        assertEquals(4, FeatureGridPolicy.columns(availableWidthDp = 356f, fontScale = 1f, itemCount = 12))
        assertEquals(6, FeatureGridPolicy.columns(availableWidthDp = 800f, fontScale = 1f, itemCount = 12))
    }

    @Test
    fun largeTextUsesFewerColumns() {
        assertEquals(3, FeatureGridPolicy.columns(availableWidthDp = 356f, fontScale = 1.3f, itemCount = 12))
        assertEquals(2, FeatureGridPolicy.columns(availableWidthDp = 356f, fontScale = 2f, itemCount = 12))
        assertEquals(1, FeatureGridPolicy.columns(availableWidthDp = 120f, fontScale = 2f, itemCount = 12))
    }

    @Test
    fun smallTextDoesNotSqueezeTheTiles() {
        assertEquals(4, FeatureGridPolicy.columns(availableWidthDp = 356f, fontScale = 0.8f, itemCount = 12))
    }

    @Test
    fun lastRowIsFullWheneverTheCountAllowsIt() {
        assertEquals(4, FeatureGridPolicy.columns(availableWidthDp = 390f, fontScale = 1f, itemCount = 12))
        assertEquals(5, FeatureGridPolicy.columns(availableWidthDp = 390f, fontScale = 1f, itemCount = 11))
    }
}

package com.bookverse.contacts.ui.navigation

import com.bookverse.contacts.settings.TransitionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScreenTransitionsTest {
    @Test
    fun everyStyleSettlesOnAnUntransformedScreen() {
        for (type in TransitionType.entries) {
            for (direction in listOf(1, -1)) {
                val effect = screenLayerEffect(type, visibility = 1f, entering = true, direction = direction)
                assertEquals(type.name, 1f, effect.alpha, 0.001f)
                assertEquals(type.name, 1f, effect.scale, 0.001f)
                assertEquals(type.name, 0f, effect.rotationY, 0.001f)
                assertEquals(type.name, 0f, effect.rotationZ, 0.001f)
                assertEquals(type.name, 0f, effect.translationXFraction, 0.001f)
                assertEquals(type.name, 0f, effect.blurFraction, 0.001f)
                assertTrue(type.name, effect.revealFraction == null || effect.revealFraction == 1f)
            }
        }
    }

    @Test
    fun everyStyleBuildsATransformForBothDirectionsAndDisabledMotion() {
        for (type in TransitionType.entries) {
            for (duration in listOf(0, 500)) {
                screenContentTransform(type, duration, direction = 1)
                screenContentTransform(type, duration, direction = -1)
            }
        }
    }

    @Test
    fun flipHidesEachFaceDuringTheOtherHalf() {
        val entering = screenLayerEffect(TransitionType.FLIP, visibility = 0.25f, entering = true, direction = 1)
        val exiting = screenLayerEffect(TransitionType.FLIP, visibility = 0.25f, entering = false, direction = 1)
        val start = screenLayerEffect(TransitionType.FLIP, visibility = 0.5f, entering = true, direction = 1)

        assertEquals(0f, entering.alpha)
        assertEquals(0f, exiting.alpha)
        assertEquals(-90f, start.rotationY, 0.001f)
    }

    @Test
    fun cubeHingesFacesOnTheSharedEdge() {
        val entering = screenLayerEffect(TransitionType.CUBE, visibility = 0f, entering = true, direction = 1)
        val exiting = screenLayerEffect(TransitionType.CUBE, visibility = 0f, entering = false, direction = 1)

        assertEquals(0f, entering.pivotX)
        assertEquals(1f, entering.translationXFraction, 0.001f)
        assertEquals(1f, exiting.pivotX)
        assertEquals(-1f, exiting.translationXFraction, 0.001f)
        assertEquals(90f, entering.rotationY, 0.001f)
        assertEquals(-90f, exiting.rotationY, 0.001f)
    }

    @Test
    fun cubeMirrorsWhenNavigatingBack() {
        val forward = screenLayerEffect(TransitionType.CUBE, visibility = 0.3f, entering = true, direction = 1)
        val back = screenLayerEffect(TransitionType.CUBE, visibility = 0.3f, entering = true, direction = -1)

        assertEquals(-forward.rotationY, back.rotationY, 0.001f)
        assertEquals(-forward.translationXFraction, back.translationXFraction, 0.001f)
        assertEquals(1f - forward.pivotX, back.pivotX)
    }

    @Test
    fun circleRevealClipsOnlyTheScreenDrawnOnTop() {
        val forwardEntering = screenLayerEffect(TransitionType.CIRCLE_REVEAL, 0.4f, entering = true, direction = 1)
        val forwardExiting = screenLayerEffect(TransitionType.CIRCLE_REVEAL, 0.4f, entering = false, direction = 1)
        val backEntering = screenLayerEffect(TransitionType.CIRCLE_REVEAL, 0.4f, entering = true, direction = -1)
        val backExiting = screenLayerEffect(TransitionType.CIRCLE_REVEAL, 0.4f, entering = false, direction = -1)

        assertNotEquals(null, forwardEntering.revealFraction)
        assertNull(forwardExiting.revealFraction)
        assertNull(backEntering.revealFraction)
        assertNotEquals(null, backExiting.revealFraction)
    }

    @Test
    fun layeredStylesKeepTheRevealingScreenOnTop() {
        for (type in listOf(TransitionType.CIRCLE_REVEAL, TransitionType.STACK)) {
            assertTrue(type.name, screenContentTransform(type, 500, direction = 1).targetContentZIndex > 0f)
            assertTrue(type.name, screenContentTransform(type, 500, direction = -1).targetContentZIndex < 0f)
        }
    }

    @Test
    fun zoomBlurAndRotateAnimateTheirNamedEffect() {
        val blur = screenLayerEffect(TransitionType.ZOOM_BLUR, visibility = 0f, entering = true, direction = 1)
        val rotate = screenLayerEffect(TransitionType.ROTATE, visibility = 0f, entering = true, direction = 1)

        assertEquals(1f, blur.blurFraction, 0.001f)
        assertNotEquals(0f, rotate.rotationZ)
    }

    @Test
    fun storedNamesOfExistingStylesStayStable() {
        val stored = listOf(
            "SCALE", "SLIDE", "FADE", "FLIP", "SHRINK", "EXPAND",
            "ELASTIC", "CIRCLE_REVEAL", "ROTATE", "ZOOM_BLUR", "WAVE",
        )
        for (name in stored) {
            assertEquals(name, TransitionType.fromName(name).name)
        }
        assertEquals(TransitionType.SLIDE, TransitionType.fromName("UNKNOWN"))
        assertEquals(TransitionType.SLIDE, TransitionType.fromName(null))
    }
}

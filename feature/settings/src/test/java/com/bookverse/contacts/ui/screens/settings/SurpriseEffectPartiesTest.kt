package com.bookverse.contacts.ui.screens.settings

import com.bookverse.contacts.settings.SurpriseEffect
import nl.dionsegijn.konfetti.core.PartySystem
import nl.dionsegijn.konfetti.core.models.CoreRectImpl
import nl.dionsegijn.konfetti.core.models.Shape
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SurpriseEffectPartiesTest {
    private val screen = CoreRectImpl(0f, 0f, 411f, 860f)

    @Test
    fun everyEffectKeepsMostOfItsParticlesOnScreen() {
        SurpriseEffect.concrete.forEach { effect ->
            listOf(60, 120).forEach { framesPerSecond ->
                val visible = visibleParticlesPerFrame(effect, framesPerSecond)
                val average = visible.take(framesPerSecond * 2).average()
                assertTrue("$effect at $framesPerSecond fps shows $average", average >= 40)
            }
        }
    }

    @Test
    fun confettiFillsTheScreenFromTheFirstSecond() {
        listOf(60, 120).forEach { framesPerSecond ->
            val visible = visibleParticlesPerFrame(SurpriseEffect.CONFETTI, framesPerSecond)
            assertTrue("$framesPerSecond fps", visible[framesPerSecond / 2] >= 200)
            assertTrue("$framesPerSecond fps", visible.max() >= 350)
        }
    }

    @Test
    fun everyEffectEndsBeforeItIsRemoved() {
        SurpriseEffect.concrete.forEach { effect ->
            assertEquals(effect.name, 0, visibleParticlesPerFrame(effect, 60).last())
        }
    }

    @Test
    fun everyEffectHasItsOwnLabel() {
        val labels = SurpriseEffect.entries.map(::surpriseEffectLabelRes)
        assertEquals(SurpriseEffect.entries.size, labels.toSet().size)
    }

    private fun visibleParticlesPerFrame(effect: SurpriseEffect, framesPerSecond: Int): List<Int> {
        val systems = surpriseParties(effect, heart = Shape.Circle, star = Shape.Circle)
            .map { party -> PartySystem(party = party, pixelDensity = 1f) }
        val frames = (SURPRISE_EFFECT_DURATION_MILLIS * framesPerSecond / 1_000).toInt()
        return List(frames) { frame ->
            val elapsedMillis = frame * 1_000 / framesPerSecond
            systems
                .filter { elapsedMillis >= it.party.delay }
                .sumOf { it.render(1f / framesPerSecond, screen).size }
        }
    }
}

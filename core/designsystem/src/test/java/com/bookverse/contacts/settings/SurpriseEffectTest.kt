package com.bookverse.contacts.settings

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class SurpriseEffectTest {
    @Test
    fun aChosenEffectAlwaysPlaysItself() {
        SurpriseEffect.concrete.forEach { effect ->
            assertEquals(effect, effect.resolve())
        }
    }

    @Test
    fun randomEventuallyPlaysEveryConcreteEffect() {
        val random = Random(7)
        val played = List(200) { SurpriseEffect.RANDOM.resolve(random) }.toSet()
        assertEquals(SurpriseEffect.concrete.toSet(), played)
    }

    @Test
    fun unknownNamesFallBackToConfetti() {
        assertEquals(SurpriseEffect.CONFETTI, SurpriseEffect.fromName(null))
        assertEquals(SurpriseEffect.CONFETTI, SurpriseEffect.fromName("LASERS"))
        assertEquals(SurpriseEffect.HEARTS, SurpriseEffect.fromName("HEARTS"))
    }
}

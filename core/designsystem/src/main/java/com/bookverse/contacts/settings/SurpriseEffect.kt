package com.bookverse.contacts.settings

import kotlin.random.Random

enum class SurpriseEffect {
    CONFETTI,
    FIREWORKS,
    HEARTS,
    STARS,
    RANDOM,
    ;

    fun resolve(random: Random = Random.Default): SurpriseEffect =
        if (this == RANDOM) concrete.random(random) else this

    companion object {
        val DEFAULT = CONFETTI
        val concrete = entries - RANDOM

        fun fromName(name: String?): SurpriseEffect = entries.firstOrNull { it.name == name } ?: DEFAULT
    }
}

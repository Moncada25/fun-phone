package com.bookverse.contacts.domain.games

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class FunBirdAutopilotTest {
    private val config = FunBirdConfig(
        stageWidth = 328f,
        stageHeight = 328f,
        groundHeight = 64f,
        edgePadding = 12f,
        gravity = 780f,
        flapImpulse = -250f,
        baseSpeed = 190f,
        obstacleWidth = 60f,
        baseGap = 176f,
        minGap = 124f,
        baseSpacing = 215f,
        birdX = 72f,
        birdWidth = 46f,
        birdHeight = 32f,
        pickupRadius = 11f,
    )
    private val seeds = 1..12

    private fun fly(seed: Int, obstacles: Int): FunBirdState {
        val engine = FunBirdEngine(config, Random(seed))
        var state = engine.start(engine.ready())
        val frame = 1f / 60f
        var frames = 0
        while (state.phase == FunBirdPhase.PLAYING && state.obstaclesPassed < obstacles && frames < 60 * 600) {
            val next = state.obstacles.firstOrNull { it.x + config.obstacleWidth > config.birdX - config.birdWidth / 2f }
            val band = next?.let(engine::safeBand)
            val lowest = band?.bottom ?: (config.floor * 0.6f)
            val roomAbove = band == null || state.birdY - 46f > band.top - config.birdHeight * 0.5f
            val sinking = state.birdY + state.birdVelocity * 0.1f > lowest - config.birdHeight * 0.6f
            if (sinking && (roomAbove || state.birdY > lowest)) state = engine.flap(state)
            state = engine.tick(state, frame)
            frames++
        }
        return state
    }

    @Test
    fun aSteadyPilotFliesThroughTheFirstTenLevelsOnEverySeed() {
        val passed = seeds.map { seed -> fly(seed, obstacles = 60).obstaclesPassed }

        assertEquals(seeds.map { 60 }, passed)
    }

    @Test
    fun aLongFlightReachesTopSpeedAndCollectsRewards() {
        val flights = seeds.map { seed -> fly(seed, obstacles = 150) }

        assertTrue(flights.count { it.obstaclesPassed >= 150 } >= 10)
        assertTrue(flights.all { it.coins > 0 && it.score > it.obstaclesPassed })
        assertTrue(flights.any { FunBirdLevels.speedFactor(it.level) == FunBirdLevels.MAX_SPEED_FACTOR })
    }
}

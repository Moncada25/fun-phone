package com.bookverse.contacts.domain.games

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class FunBirdEngineTest {
    private val config = FunBirdConfig(
        stageWidth = 360f,
        stageHeight = 360f,
        groundHeight = 60f,
        edgePadding = 12f,
        gravity = 780f,
        flapImpulse = -250f,
        baseSpeed = 150f,
        obstacleWidth = 56f,
        baseGap = 150f,
        minGap = 104f,
        baseSpacing = 190f,
        birdX = 72f,
        birdWidth = 40f,
        birdHeight = 28f,
        pickupRadius = 11f,
    )
    private val engine = FunBirdEngine(config, Random(7))
    private val frame = 1f / 60f

    private fun playing(
        birdY: Float = 150f,
        obstacles: List<FunBirdObstacle> = listOf(farGate()),
        pickups: List<FunBirdPickup> = emptyList(),
        hasShield: Boolean = false,
        doubleSecondsLeft: Float = 0f,
        obstaclesPassed: Int = 0,
        velocity: Float = 0f,
    ) = FunBirdState(
        phase = FunBirdPhase.PLAYING,
        birdY = birdY,
        birdVelocity = velocity,
        obstacles = obstacles,
        pickups = pickups,
        hasShield = hasShield,
        doubleSecondsLeft = doubleSecondsLeft,
        obstaclesPassed = obstaclesPassed,
        level = FunBirdLevels.levelFor(obstaclesPassed),
        nextId = 100,
    )

    private fun farGate() = FunBirdObstacle(1, FunBirdObstacleKind.GATE, x = 700f, center = 150f, gap = 150f)

    private fun gateBehindBird(center: Float = 150f) =
        FunBirdObstacle(2, FunBirdObstacleKind.GATE, x = -6f, center = center, gap = 150f)

    @Test
    fun everyLevelIsFasterUntilTheCapAndTheGapNeverGoesBelowItsFloor() {
        val speeds = (1..20).map(FunBirdLevels::speedFactor)

        assertEquals(1f, speeds.first(), 0.0001f)
        assertTrue(speeds.zipWithNext().take(10).all { (slower, faster) -> faster > slower })
        assertEquals(FunBirdLevels.MAX_SPEED_FACTOR, speeds.last(), 0.0001f)
        assertTrue(FunBirdLevels.gap(config, 2) < FunBirdLevels.gap(config, 1))
        assertEquals(config.minGap, FunBirdLevels.gap(config, 40), 0.0001f)
    }

    @Test
    fun aNewLevelStartsEverySixObstacles() {
        assertEquals(1, FunBirdLevels.levelFor(5))
        assertEquals(2, FunBirdLevels.levelFor(6))
        assertEquals(4, FunBirdLevels.levelFor(18))
    }

    @Test
    fun laterLevelsAddObstaclesToFlyOverAndUnder() {
        assertEquals(setOf(FunBirdObstacleKind.GATE), FunBirdLevels.kindWeights(1).keys)
        assertTrue(FunBirdObstacleKind.STANDING in FunBirdLevels.kindWeights(2))
        assertTrue(FunBirdObstacleKind.HANGING in FunBirdLevels.kindWeights(3))
        assertTrue(FunBirdObstacleKind.MOVING_GATE in FunBirdLevels.kindWeights(4))
        assertTrue((4..12).map(FunBirdLevels::kindWeights).toSet().size >= 3)
    }

    @Test
    fun aReadyGameWaitsAndStartsWithAFlap() {
        val ready = engine.ready()
        assertEquals(FunBirdPhase.READY, ready.phase)
        assertTrue(ready.obstacles.all { it.x > config.stageWidth })

        val idle = engine.tick(ready, frame)
        assertEquals(ready.obstacles, idle.obstacles)

        val started = engine.start(idle)
        assertEquals(FunBirdPhase.PLAYING, started.phase)
        assertEquals(listOf(FunBirdEvent.FLAP), started.events)
        assertTrue(engine.tick(started, frame).birdY < started.birdY)
    }

    @Test
    fun passingAnObstacleScoresAndThroughTheMiddleScoresMore() {
        val perfect = engine.tick(playing(obstacles = listOf(gateBehindBird(center = 150f), farGate())), frame)
        assertEquals(2, perfect.score)
        assertEquals(listOf(FunBirdEvent.PERFECT), perfect.events)

        val plain = engine.tick(playing(birdY = 195f, obstacles = listOf(gateBehindBird(), farGate())), frame)
        assertEquals(1, plain.score)
        assertEquals(1, plain.obstaclesPassed)

        val again = engine.tick(plain, frame)
        assertEquals(1, again.score)
    }

    @Test
    fun theSixthObstacleRaisesTheLevel() {
        val state = engine.tick(
            playing(birdY = 195f, obstacles = listOf(gateBehindBird(), farGate()), obstaclesPassed = 5),
            frame,
        )

        assertEquals(2, state.level)
        assertTrue(FunBirdEvent.LEVEL_UP in state.events)
    }

    @Test
    fun hittingAnObstacleEndsTheGameUnlessAShieldAbsorbsIt() {
        val wall = FunBirdObstacle(3, FunBirdObstacleKind.GATE, x = 60f, center = 260f, gap = 60f)

        val crashed = engine.tick(playing(obstacles = listOf(wall)), frame)
        assertEquals(FunBirdPhase.GAME_OVER, crashed.phase)
        assertEquals(listOf(FunBirdEvent.CRASH), crashed.events)

        val shielded = engine.tick(playing(obstacles = listOf(wall), hasShield = true), frame)
        assertEquals(FunBirdPhase.PLAYING, shielded.phase)
        assertFalse(shielded.hasShield)
        assertEquals(listOf(FunBirdEvent.SHIELD_LOST), shielded.events)
        assertEquals(FunBirdPhase.PLAYING, engine.tick(shielded, frame).phase)
    }

    @Test
    fun theGroundEndsTheGameAndAShieldBouncesTheBirdBackUp() {
        val low = config.floor - config.birdHeight / 2f

        assertEquals(FunBirdPhase.GAME_OVER, engine.tick(playing(birdY = low, velocity = 200f), frame).phase)

        val bounced = engine.tick(playing(birdY = low, velocity = 200f, hasShield = true), frame)
        assertEquals(FunBirdPhase.PLAYING, bounced.phase)
        assertTrue(bounced.birdVelocity < 0f)
    }

    @Test
    fun aHangingObstacleIsPassedByFlyingUnderIt() {
        val passage = FunBirdLevels.gap(config, 3) * FunBirdEngine.HANGING_PASSAGE
        val hanging = FunBirdObstacle(4, FunBirdObstacleKind.HANGING, x = 60f, length = config.floor - passage)

        assertFalse(engine.hits(hanging, birdY = config.floor - passage / 2f))
        assertTrue(engine.hits(hanging, birdY = 100f))
        assertEquals(config.floor - passage / 2f, engine.passageCenter(hanging), 0.001f)
    }

    @Test
    fun aStandingObstacleIsPassedByFlyingOverIt() {
        val standing = FunBirdObstacle(5, FunBirdObstacleKind.STANDING, x = 60f, length = 120f)

        assertFalse(engine.hits(standing, birdY = 80f))
        assertTrue(engine.hits(standing, birdY = config.floor - 60f))
    }

    @Test
    fun rewardsAddPointsAndPowerUps() {
        fun collect(kind: FunBirdPickupKind, doubleSecondsLeft: Float = 0f) = engine.tick(
            playing(pickups = listOf(FunBirdPickup(9, kind, config.birdX, 150f)), doubleSecondsLeft = doubleSecondsLeft),
            frame,
        )

        assertEquals(FunBirdEngine.COIN_POINTS, collect(FunBirdPickupKind.COIN).score)
        assertEquals(FunBirdEngine.GEM_POINTS, collect(FunBirdPickupKind.GEM).score)
        assertEquals(FunBirdEngine.COIN_POINTS * 2, collect(FunBirdPickupKind.COIN, doubleSecondsLeft = 3f).score)
        assertTrue(collect(FunBirdPickupKind.SHIELD).hasShield)
        assertTrue(collect(FunBirdPickupKind.DOUBLE).doubleActive)
        assertTrue(collect(FunBirdPickupKind.COIN).pickups.isEmpty())
    }

    @Test
    fun doublePointsRunOut() {
        var state = playing(doubleSecondsLeft = 0.05f)
        repeat(6) { state = engine.tick(state.copy(birdY = 150f, birdVelocity = 0f), frame) }

        assertFalse(state.doubleActive)
    }

    @Test
    fun everyGeneratedObstacleLeavesRoomToPass() {
        for (obstaclesPassed in listOf(0, 6, 12, 18, 30, 60, 120)) {
            var state = playing(obstacles = emptyList(), obstaclesPassed = obstaclesPassed)
            repeat(40) { state = engine.tick(state.copy(birdY = 150f, birdVelocity = 0f, obstacles = emptyList()), frame) }
            val generated = engine.tick(state.copy(birdY = 150f, birdVelocity = 0f, obstacles = emptyList()), frame).obstacles

            assertTrue(generated.isNotEmpty())
            generated.forEach { obstacle ->
                val room = obstacle.bottomStart(config.floor) - obstacle.topEnd()
                assertTrue("$obstacle leaves $room", room >= config.minGap * FunBirdEngine.HANGING_PASSAGE - 0.01f)
                assertTrue(obstacle.topEnd() >= 0f)
                assertTrue(obstacle.bottomStart(config.floor) <= config.floor)
            }
        }
    }

    @Test
    fun pausingFreezesTheGame() {
        val paused = engine.pause(playing())

        assertEquals(paused.copy(events = emptyList()), engine.tick(paused, frame))
        assertEquals(FunBirdPhase.PLAYING, engine.resume(paused).phase)
    }
}

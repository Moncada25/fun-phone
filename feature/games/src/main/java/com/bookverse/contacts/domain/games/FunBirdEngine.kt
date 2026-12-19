package com.bookverse.contacts.domain.games

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class FunBirdPhase { READY, PLAYING, PAUSED, GAME_OVER }

enum class FunBirdObstacleKind { GATE, MOVING_GATE, STANDING, HANGING }

enum class FunBirdPickupKind { COIN, GEM, SHIELD, DOUBLE }

enum class FunBirdEvent {
    FLAP,
    POINT,
    PERFECT,
    COIN,
    GEM,
    SHIELD_ON,
    SHIELD_LOST,
    DOUBLE_ON,
    LEVEL_UP,
    CRASH,
}

data class FunBirdConfig(
    val stageWidth: Float,
    val stageHeight: Float,
    val groundHeight: Float,
    val edgePadding: Float,
    val gravity: Float,
    val flapImpulse: Float,
    val baseSpeed: Float,
    val obstacleWidth: Float,
    val baseGap: Float,
    val minGap: Float,
    val baseSpacing: Float,
    val birdX: Float,
    val birdWidth: Float,
    val birdHeight: Float,
    val pickupRadius: Float,
) {
    val floor: Float get() = stageHeight - groundHeight
    val playableHeight: Float get() = floor - edgePadding * 2f
}

data class FunBirdObstacle(
    val id: Int,
    val kind: FunBirdObstacleKind,
    val x: Float,
    val center: Float = 0f,
    val gap: Float = 0f,
    val length: Float = 0f,
    val anchor: Float = center,
    val swing: Float = 0f,
    val swingPhase: Float = 0f,
    val passed: Boolean = false,
) {
    fun topEnd(): Float = when (kind) {
        FunBirdObstacleKind.GATE, FunBirdObstacleKind.MOVING_GATE -> center - gap / 2f
        FunBirdObstacleKind.HANGING -> length
        FunBirdObstacleKind.STANDING -> 0f
    }

    fun bottomStart(floor: Float): Float = when (kind) {
        FunBirdObstacleKind.GATE, FunBirdObstacleKind.MOVING_GATE -> center + gap / 2f
        FunBirdObstacleKind.STANDING -> floor - length
        FunBirdObstacleKind.HANGING -> floor
    }
}

data class FunBirdBand(val top: Float, val bottom: Float) {
    val middle: Float get() = (top + bottom) / 2f
}

data class FunBirdPickup(
    val id: Int,
    val kind: FunBirdPickupKind,
    val x: Float,
    val y: Float,
)

data class FunBirdState(
    val phase: FunBirdPhase = FunBirdPhase.READY,
    val birdY: Float = 0f,
    val birdVelocity: Float = 0f,
    val obstacles: List<FunBirdObstacle> = emptyList(),
    val pickups: List<FunBirdPickup> = emptyList(),
    val score: Int = 0,
    val level: Int = 1,
    val obstaclesPassed: Int = 0,
    val coins: Int = 0,
    val hasShield: Boolean = false,
    val doubleSecondsLeft: Float = 0f,
    val safeSecondsLeft: Float = 0f,
    val distance: Float = 0f,
    val elapsed: Float = 0f,
    val nextId: Int = 0,
    val lastBand: FunBirdBand? = null,
    val events: List<FunBirdEvent> = emptyList(),
) {
    val doubleActive: Boolean get() = doubleSecondsLeft > 0f
}

object FunBirdLevels {
    const val OBSTACLES_PER_LEVEL = 6
    const val MAX_SPEED_FACTOR = 1.8f
    private const val SPEED_STEP = 0.08f
    private const val GAP_STEP = 0.035f

    fun levelFor(obstaclesPassed: Int): Int = obstaclesPassed / OBSTACLES_PER_LEVEL + 1

    fun speedFactor(level: Int): Float = min(1f + SPEED_STEP * (level - 1), MAX_SPEED_FACTOR)

    fun gap(config: FunBirdConfig, level: Int): Float =
        max(config.baseGap * (1f - GAP_STEP * (level - 1)), config.minGap)

    fun spacing(config: FunBirdConfig, level: Int): Float = config.baseSpacing * sqrt(speedFactor(level))

    fun kindWeights(level: Int): Map<FunBirdObstacleKind, Int> = when {
        level <= 1 -> mapOf(FunBirdObstacleKind.GATE to 1)
        level == 2 -> mapOf(FunBirdObstacleKind.GATE to 3, FunBirdObstacleKind.STANDING to 2)
        level == 3 -> mapOf(
            FunBirdObstacleKind.GATE to 3,
            FunBirdObstacleKind.STANDING to 1,
            FunBirdObstacleKind.HANGING to 2,
        )
        level % 3 == 0 -> mapOf(
            FunBirdObstacleKind.GATE to 1,
            FunBirdObstacleKind.MOVING_GATE to 2,
            FunBirdObstacleKind.STANDING to 1,
            FunBirdObstacleKind.HANGING to 4,
        )
        level % 3 == 1 -> mapOf(
            FunBirdObstacleKind.GATE to 2,
            FunBirdObstacleKind.MOVING_GATE to 4,
            FunBirdObstacleKind.STANDING to 1,
            FunBirdObstacleKind.HANGING to 1,
        )
        else -> mapOf(
            FunBirdObstacleKind.GATE to 2,
            FunBirdObstacleKind.MOVING_GATE to 2,
            FunBirdObstacleKind.STANDING to 3,
            FunBirdObstacleKind.HANGING to 2,
        )
    }
}

class FunBirdEngine(
    val config: FunBirdConfig,
    private val random: Random = Random.Default,
) {
    fun ready(): FunBirdState {
        var state = FunBirdState(birdY = restY())
        var x = config.stageWidth * FIRST_OBSTACLE_AT
        repeat(INITIAL_OBSTACLES) {
            state = spawn(state, x)
            x = state.obstacles.last().x + FunBirdLevels.spacing(config, state.level)
        }
        return state
    }

    fun start(state: FunBirdState): FunBirdState {
        if (state.phase != FunBirdPhase.READY) return state
        return state.copy(
            phase = FunBirdPhase.PLAYING,
            birdVelocity = config.flapImpulse,
            events = listOf(FunBirdEvent.FLAP),
        )
    }

    fun flap(state: FunBirdState): FunBirdState {
        if (state.phase != FunBirdPhase.PLAYING) return state
        return state.copy(birdVelocity = config.flapImpulse, events = listOf(FunBirdEvent.FLAP))
    }

    fun pause(state: FunBirdState): FunBirdState =
        if (state.phase == FunBirdPhase.PLAYING) state.copy(phase = FunBirdPhase.PAUSED) else state

    fun resume(state: FunBirdState): FunBirdState =
        if (state.phase == FunBirdPhase.PAUSED) state.copy(phase = FunBirdPhase.PLAYING) else state

    fun tick(state: FunBirdState, deltaSeconds: Float): FunBirdState = when (state.phase) {
        FunBirdPhase.READY -> idle(state, deltaSeconds)
        FunBirdPhase.PLAYING -> play(state, deltaSeconds)
        FunBirdPhase.PAUSED, FunBirdPhase.GAME_OVER -> state.copy(events = emptyList())
    }

    private fun idle(state: FunBirdState, delta: Float): FunBirdState {
        val elapsed = state.elapsed + delta
        return state.copy(
            elapsed = elapsed,
            birdY = restY() + sin(elapsed * IDLE_BOB_SPEED) * config.birdHeight * IDLE_BOB_HEIGHT,
            distance = state.distance + config.baseSpeed * IDLE_SCROLL * delta,
            events = emptyList(),
        )
    }

    private fun play(state: FunBirdState, delta: Float): FunBirdState {
        val events = mutableListOf<FunBirdEvent>()
        val speed = config.baseSpeed * FunBirdLevels.speedFactor(state.level)
        val elapsed = state.elapsed + delta
        var velocity = state.birdVelocity + config.gravity * delta
        var birdY = state.birdY + velocity * delta
        var hasShield = state.hasShield
        var safeLeft = max(0f, state.safeSecondsLeft - delta)
        var doubleLeft = max(0f, state.doubleSecondsLeft - delta)
        var crashed = false

        val ceiling = config.birdHeight / 2f
        if (birdY < ceiling) {
            birdY = ceiling
            velocity = max(velocity, 0f)
        }
        val lowest = config.floor - config.birdHeight / 2f
        if (birdY >= lowest) {
            birdY = lowest
            if (hasShield) {
                hasShield = false
                safeLeft = SAFE_SECONDS
                velocity = config.flapImpulse
                events += FunBirdEvent.SHIELD_LOST
            } else {
                crashed = true
            }
        }

        val moved = state.obstacles.map { obstacle -> advance(obstacle, speed * delta, elapsed) }

        if (!crashed && safeLeft <= 0f && moved.any { hits(it, birdY) }) {
            if (hasShield) {
                hasShield = false
                safeLeft = SAFE_SECONDS
                events += FunBirdEvent.SHIELD_LOST
            } else {
                crashed = true
            }
        }

        var score = state.score
        var passedCount = state.obstaclesPassed
        val scored = moved.map { obstacle ->
            if (crashed || obstacle.passed || obstacle.x + config.obstacleWidth >= birdLeft()) {
                obstacle
            } else {
                passedCount++
                val perfect = isPerfect(obstacle, birdY)
                score += points(if (perfect) PASS_POINTS + PERFECT_BONUS else PASS_POINTS, doubleLeft)
                events += if (perfect) FunBirdEvent.PERFECT else FunBirdEvent.POINT
                obstacle.copy(passed = true)
            }
        }

        var coins = state.coins
        val remainingPickups = mutableListOf<FunBirdPickup>()
        state.pickups.forEach { pickup ->
            val advanced = pickup.copy(x = pickup.x - speed * delta)
            when {
                !crashed && touches(advanced, birdY) -> when (advanced.kind) {
                    FunBirdPickupKind.COIN -> {
                        coins++
                        score += points(COIN_POINTS, doubleLeft)
                        events += FunBirdEvent.COIN
                    }
                    FunBirdPickupKind.GEM -> {
                        coins++
                        score += points(GEM_POINTS, doubleLeft)
                        events += FunBirdEvent.GEM
                    }
                    FunBirdPickupKind.SHIELD -> {
                        hasShield = true
                        events += FunBirdEvent.SHIELD_ON
                    }
                    FunBirdPickupKind.DOUBLE -> {
                        doubleLeft = DOUBLE_SECONDS
                        events += FunBirdEvent.DOUBLE_ON
                    }
                }
                advanced.x + config.pickupRadius > 0f -> remainingPickups += advanced
            }
        }

        val level = FunBirdLevels.levelFor(passedCount)
        if (level > state.level) events += FunBirdEvent.LEVEL_UP
        if (crashed) events += FunBirdEvent.CRASH

        var next = state.copy(
            phase = if (crashed) FunBirdPhase.GAME_OVER else FunBirdPhase.PLAYING,
            birdY = birdY,
            birdVelocity = velocity,
            obstacles = scored.filter { it.x + config.obstacleWidth > 0f },
            pickups = remainingPickups,
            score = score,
            level = level,
            obstaclesPassed = passedCount,
            coins = coins,
            hasShield = hasShield,
            doubleSecondsLeft = doubleLeft,
            safeSecondsLeft = safeLeft,
            distance = state.distance + speed * delta,
            elapsed = elapsed,
            events = events,
        )
        if (!crashed) next = refill(next)
        return next
    }

    private fun refill(state: FunBirdState): FunBirdState {
        var current = state
        while (true) {
            val last = current.obstacles.lastOrNull()
            val spacing = FunBirdLevels.spacing(config, current.level)
            val nextX = if (last == null) config.stageWidth * FIRST_OBSTACLE_AT else last.x + spacing
            if (nextX > config.stageWidth * SPAWN_HORIZON) return current
            current = spawn(current, nextX)
        }
    }

    private fun spawn(state: FunBirdState, x: Float): FunBirdState {
        val level = state.level
        val gap = FunBirdLevels.gap(config, level)
        val kind = pickKind(level)
        val previous = state.lastBand
        val previousY = previous?.middle ?: restY()
        var nextId = state.nextId
        val obstacleId = nextId++

        val shape = when (kind) {
            FunBirdObstacleKind.GATE, FunBirdObstacleKind.MOVING_GATE -> {
                val swing = if (kind == FunBirdObstacleKind.MOVING_GATE) {
                    min(config.playableHeight * MOVING_SWING, (config.playableHeight - gap) / 2f).coerceAtLeast(0f)
                } else {
                    0f
                }
                val center = gateCenter(gap, swing, previousY)
                FunBirdObstacle(
                    id = obstacleId,
                    kind = kind,
                    x = x,
                    center = center,
                    gap = gap,
                    anchor = center,
                    swing = swing,
                    swingPhase = random.nextFloat() * FULL_TURN,
                )
            }
            FunBirdObstacleKind.STANDING -> FunBirdObstacle(
                id = obstacleId,
                kind = kind,
                x = x,
                length = config.playableHeight * (STANDING_MIN + random.nextFloat() * STANDING_RANGE),
            )
            FunBirdObstacleKind.HANGING -> FunBirdObstacle(
                id = obstacleId,
                kind = kind,
                x = x,
                length = config.floor - gap * HANGING_PASSAGE,
            )
        }

        val band = safeBand(shape)
        val spacing = FunBirdLevels.spacing(config, level)
        val extra = if (previous == null) 0f else max(0f, approachRoom(previous, band, level) - spacing)
        val obstacle = shape.copy(x = x + extra)
        val middleX = obstacle.x + config.obstacleWidth / 2f

        val pickups = mutableListOf<FunBirdPickup>()
        when (kind) {
            FunBirdObstacleKind.GATE -> if (random.nextFloat() < GATE_COIN_CHANCE) {
                pickups += FunBirdPickup(nextId++, FunBirdPickupKind.COIN, middleX, obstacle.center)
            }
            FunBirdObstacleKind.MOVING_GATE -> Unit
            FunBirdObstacleKind.STANDING -> if (random.nextFloat() < SIDE_REWARD_CHANCE) {
                pickups += FunBirdPickup(
                    nextId++,
                    FunBirdPickupKind.COIN,
                    middleX,
                    obstacle.bottomStart(config.floor) - config.birdHeight * REWARD_CLEARANCE,
                )
            }
            FunBirdObstacleKind.HANGING -> if (random.nextFloat() < SIDE_REWARD_CHANCE) {
                val reward = if (random.nextFloat() < GEM_CHANCE) FunBirdPickupKind.GEM else FunBirdPickupKind.COIN
                pickups += FunBirdPickup(nextId++, reward, middleX, passageCenter(obstacle))
            }
        }

        val shieldAround = state.hasShield || state.pickups.any { it.kind == FunBirdPickupKind.SHIELD }
        val roll = random.nextFloat()
        val betweenKind = when {
            previous == null -> null
            level >= POWER_UP_FROM_LEVEL && !shieldAround && roll < SHIELD_CHANCE -> FunBirdPickupKind.SHIELD
            level >= POWER_UP_FROM_LEVEL && roll < SHIELD_CHANCE + DOUBLE_CHANCE -> FunBirdPickupKind.DOUBLE
            roll < SHIELD_CHANCE + DOUBLE_CHANCE + TRAIL_COIN_CHANCE -> FunBirdPickupKind.COIN
            else -> null
        }
        if (betweenKind != null && previous != null) {
            val betweenX = obstacle.x - (spacing + extra - config.obstacleWidth) / 2f
            val betweenY = (previous.middle.coerceIn(band.top, band.bottom) + previous.middle) / 2f
            pickups += FunBirdPickup(nextId++, betweenKind, betweenX, betweenY)
        }

        return state.copy(
            obstacles = state.obstacles + obstacle,
            pickups = state.pickups + pickups,
            nextId = nextId,
            lastBand = band,
        )
    }

    fun safeBand(obstacle: FunBirdObstacle): FunBirdBand {
        val top = obstacle.topEnd() + obstacle.swing + config.birdHeight * BAND_MARGIN
        val bottom = obstacle.bottomStart(config.floor) - obstacle.swing - config.birdHeight * BAND_MARGIN
        return if (bottom <= top) FunBirdBand(passageCenter(obstacle), passageCenter(obstacle)) else FunBirdBand(top, bottom)
    }

    fun approachRoom(from: FunBirdBand, to: FunBirdBand, level: Int): Float {
        val climb = max(0f, from.bottom - to.bottom)
        val drop = max(0f, to.top - from.top)
        val climbSeconds = if (climb > 0f) REACTION_SECONDS + climb / (abs(config.flapImpulse) * CLIMB_RATE) else 0f
        val dropSeconds = if (drop > 0f) {
            abs(config.flapImpulse) / config.gravity * FLAP_HANG + sqrt(2f * drop / config.gravity)
        } else {
            0f
        }
        val speed = config.baseSpeed * FunBirdLevels.speedFactor(level)
        return speed * max(climbSeconds, dropSeconds) + config.obstacleWidth + config.birdWidth
    }

    private fun gateCenter(gap: Float, swing: Float, previousCenter: Float): Float {
        val lowest = config.edgePadding + gap / 2f + swing
        val highest = config.floor - config.edgePadding - gap / 2f - swing
        if (highest <= lowest) return config.floor / 2f
        val reach = config.playableHeight * MAX_CENTER_STEP
        val from = max(lowest, previousCenter - reach)
        val to = min(highest, previousCenter + reach)
        return if (to <= from) previousCenter.coerceIn(lowest, highest) else from + random.nextFloat() * (to - from)
    }

    private fun pickKind(level: Int): FunBirdObstacleKind {
        val weights = FunBirdLevels.kindWeights(level)
        var roll = random.nextInt(weights.values.sum())
        for ((kind, weight) in weights) {
            if (roll < weight) return kind
            roll -= weight
        }
        return FunBirdObstacleKind.GATE
    }

    private fun advance(obstacle: FunBirdObstacle, step: Float, elapsed: Float): FunBirdObstacle {
        val center = if (obstacle.kind == FunBirdObstacleKind.MOVING_GATE) {
            obstacle.anchor + obstacle.swing * sin(elapsed * MOVING_SPEED + obstacle.swingPhase)
        } else {
            obstacle.center
        }
        return obstacle.copy(x = obstacle.x - step, center = center)
    }

    fun passageCenter(obstacle: FunBirdObstacle): Float =
        (obstacle.topEnd() + obstacle.bottomStart(config.floor)) / 2f

    fun hits(obstacle: FunBirdObstacle, birdY: Float): Boolean {
        val halfWidth = config.birdWidth * HITBOX / 2f
        val halfHeight = config.birdHeight * HITBOX / 2f
        val overlapsX = config.birdX + halfWidth > obstacle.x &&
            config.birdX - halfWidth < obstacle.x + config.obstacleWidth
        if (!overlapsX) return false
        return birdY - halfHeight < obstacle.topEnd() || birdY + halfHeight > obstacle.bottomStart(config.floor)
    }

    private fun touches(pickup: FunBirdPickup, birdY: Float): Boolean {
        val reachX = config.pickupRadius + config.birdWidth / 2f
        val reachY = config.pickupRadius + config.birdHeight / 2f
        return abs(pickup.x - config.birdX) <= reachX && abs(pickup.y - birdY) <= reachY
    }

    private fun isPerfect(obstacle: FunBirdObstacle, birdY: Float): Boolean {
        val isGate = obstacle.kind == FunBirdObstacleKind.GATE || obstacle.kind == FunBirdObstacleKind.MOVING_GATE
        return isGate && abs(birdY - obstacle.center) <= obstacle.gap * PERFECT_BAND
    }

    private fun points(base: Int, doubleSecondsLeft: Float): Int = if (doubleSecondsLeft > 0f) base * 2 else base

    private fun birdLeft(): Float = config.birdX - config.birdWidth / 2f

    private fun restY(): Float = config.edgePadding + config.playableHeight * REST_HEIGHT

    companion object {
        const val PASS_POINTS = 1
        const val PERFECT_BONUS = 1
        const val COIN_POINTS = 2
        const val GEM_POINTS = 5
        const val DOUBLE_SECONDS = 8f
        const val SAFE_SECONDS = 1.2f
        const val HANGING_PASSAGE = 0.95f
        private const val HITBOX = 0.82f
        private const val REACTION_SECONDS = 0.28f
        private const val CLIMB_RATE = 0.7f
        private const val FLAP_HANG = 1.5f
        private const val BAND_MARGIN = 0.9f
        private const val PERFECT_BAND = 0.14f
        private const val INITIAL_OBSTACLES = 4
        private const val FIRST_OBSTACLE_AT = 1.15f
        private const val SPAWN_HORIZON = 2.2f
        private const val REST_HEIGHT = 0.45f
        private const val MAX_CENTER_STEP = 0.4f
        private const val MOVING_SWING = 0.12f
        private const val MOVING_SPEED = 1.7f
        private const val FULL_TURN = 6.2831855f
        private const val STANDING_MIN = 0.3f
        private const val STANDING_RANGE = 0.22f
        private const val REWARD_CLEARANCE = 1.4f
        private const val GATE_COIN_CHANCE = 0.45f
        private const val SIDE_REWARD_CHANCE = 0.75f
        private const val GEM_CHANCE = 0.35f
        private const val POWER_UP_FROM_LEVEL = 2
        private const val SHIELD_CHANCE = 0.09f
        private const val DOUBLE_CHANCE = 0.07f
        private const val TRAIL_COIN_CHANCE = 0.28f
        private const val IDLE_BOB_SPEED = 3.2f
        private const val IDLE_BOB_HEIGHT = 0.35f
        private const val IDLE_SCROLL = 0.5f
    }
}

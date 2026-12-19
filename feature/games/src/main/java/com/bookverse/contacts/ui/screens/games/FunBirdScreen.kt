package com.bookverse.contacts.ui.screens.games

import android.media.AudioAttributes
import android.media.SoundPool
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookverse.contacts.domain.games.FunBirdConfig
import com.bookverse.contacts.domain.games.FunBirdEngine
import com.bookverse.contacts.domain.games.FunBirdEvent
import com.bookverse.contacts.domain.games.FunBirdPhase
import com.bookverse.contacts.domain.games.FunBirdState
import com.bookverse.contacts.domain.games.GameCompletion
import com.bookverse.contacts.domain.games.GameId
import com.bookverse.contacts.domain.games.GameStatsRepository
import com.bookverse.contacts.domain.games.GameStatsSnapshot
import com.bookverse.contacts.feature.games.R
import com.bookverse.contacts.ui.components.AppScreenScaffold as Scaffold
import com.bookverse.contacts.ui.components.GamePauseAction
import com.bookverse.contacts.ui.components.GameSurfaceDefaults
import com.bookverse.contacts.ui.components.RetroGameInstructionsDialog
import com.bookverse.contacts.ui.components.ScoreCard
import com.bookverse.contacts.ui.components.ScoreCardEntry
import com.bookverse.contacts.ui.components.SecondaryTopBar
import com.bookverse.contacts.ui.components.retroGameDialogBlur
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RotateCcw
import kotlin.math.max
import kotlin.math.sin
import kotlinx.coroutines.delay

private const val MAX_FRAME_DELTA_SECONDS = 1f / 30f
private const val BANNER_MILLIS = 1300L
private const val SAFE_BLINK_SPEED = 22f
private const val PICKUP_PULSE_SPEED = 6f

private data class FunBirdBanner(val id: Int, val message: String)

private fun FunBirdState.hasUnrecordedScore(): Boolean = score > 0 && phase != FunBirdPhase.GAME_OVER

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FunBirdScreen(
    onBackClick: () -> Unit,
    gameStatsRepository: GameStatsRepository,
) {
    val scrollBehavior = com.bookverse.contacts.ui.components.rememberAppBarScrollBehavior(expandable = false)
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val resources = LocalResources.current
    val gameSession = rememberGameSessionRecorder(GameId.FUN_BIRD, gameStatsRepository)
    val stats by gameStatsRepository.stats.collectAsStateWithLifecycle(
        initialValue = GameStatsSnapshot(),
    )
    val context = LocalContext.current

    val soundPool = remember {
        SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
    }
    val flapSoundId = remember { mutableIntStateOf(-1) }
    val pointSoundId = remember { mutableIntStateOf(-1) }
    val hitSoundId = remember { mutableIntStateOf(-1) }

    LaunchedEffect(Unit) {
        try {
            context.assets.openFd("funbird_flap.wav").use {
                flapSoundId.intValue = soundPool.load(it, 1)
            }
            context.assets.openFd("funbird_point.wav").use {
                pointSoundId.intValue = soundPool.load(it, 1)
            }
            context.assets.openFd("funbird_hit.wav").use {
                hitSoundId.intValue = soundPool.load(it, 1)
            }
        } catch (_: Exception) {
            flapSoundId.intValue = -1
        }
    }

    DisposableEffect(Unit) {
        onDispose { soundPool.release() }
    }

    BackHandler { onBackClick() }

    var showInstructions by rememberSaveable { mutableStateOf(true) }
    val blurRadius = retroGameDialogBlur(showInstructions)
    var resetAfterInstructions by rememberSaveable { mutableStateOf(true) }
    var bestScore by rememberSaveable { mutableIntStateOf(0) }
    var layoutSize by remember { mutableStateOf(IntSize.Zero) }
    val engine = remember(layoutSize, density) {
        funBirdConfig(layoutSize, density)?.let { FunBirdEngine(it) }
    }
    val stateHolder = remember(engine) { mutableStateOf(engine?.ready()) }
    var state by stateHolder
    var previousStateHolder by remember { mutableStateOf(stateHolder) }
    LaunchedEffect(stateHolder) {
        previousStateHolder.value?.takeIf { it.hasUnrecordedScore() }?.let {
            gameSession.complete(GameCompletion(score = it.score))
        }
        previousStateHolder = stateHolder
    }
    var banner by remember { mutableStateOf<FunBirdBanner?>(null) }
    var bannerCount by remember { mutableIntStateOf(0) }
    var beatBest by remember { mutableStateOf(false) }

    LaunchedEffect(stats) {
        bestScore = max(bestScore, stats.games[GameId.FUN_BIRD]?.bestScore ?: 0)
    }

    LaunchedEffect(banner?.id) {
        if (banner != null) {
            delay(BANNER_MILLIS)
            banner = null
        }
    }

    val phase = state?.phase ?: FunBirdPhase.READY
    val score = state?.score ?: 0
    val level = state?.level ?: 1

    fun announce(message: String) {
        bannerCount += 1
        banner = FunBirdBanner(bannerCount, message)
    }

    fun accept(next: FunBirdState) {
        val bestBefore = bestScore
        next.events.forEach { event ->
            when (event) {
                FunBirdEvent.FLAP -> {
                    playFunBirdSound(flapSoundId.intValue, soundPool)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
                FunBirdEvent.POINT -> playFunBirdSound(pointSoundId.intValue, soundPool)
                FunBirdEvent.PERFECT -> {
                    playFunBirdSound(pointSoundId.intValue, soundPool, rate = 1.25f)
                    announce(resources.getString(R.string.fun_bird_perfect))
                }
                FunBirdEvent.COIN -> playFunBirdSound(pointSoundId.intValue, soundPool, rate = 1.5f)
                FunBirdEvent.GEM -> playFunBirdSound(pointSoundId.intValue, soundPool, rate = 1.8f)
                FunBirdEvent.SHIELD_ON -> {
                    playFunBirdSound(pointSoundId.intValue, soundPool, rate = 0.8f)
                    announce(resources.getString(R.string.fun_bird_shield))
                }
                FunBirdEvent.DOUBLE_ON -> {
                    playFunBirdSound(pointSoundId.intValue, soundPool, rate = 0.9f)
                    announce(resources.getString(R.string.fun_bird_double))
                }
                FunBirdEvent.SHIELD_LOST -> {
                    playFunBirdSound(hitSoundId.intValue, soundPool, rate = 1.4f)
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    announce(resources.getString(R.string.fun_bird_shield_lost))
                }
                FunBirdEvent.LEVEL_UP -> {
                    playFunBirdSound(pointSoundId.intValue, soundPool, rate = 0.7f)
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    announce(resources.getString(R.string.fun_bird_level_banner, next.level))
                }
                FunBirdEvent.CRASH -> {
                    beatBest = next.score > bestBefore && next.score > 0
                    gameSession.complete(GameCompletion(score = next.score))
                    playFunBirdSound(hitSoundId.intValue, soundPool)
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            }
        }
        bestScore = max(bestScore, next.score)
        state = next
    }

    fun resetGame() {
        val current = state
        val activeEngine = engine ?: return
        if (current != null && current.hasUnrecordedScore()) {
            gameSession.complete(GameCompletion(score = current.score))
        }
        banner = null
        beatBest = false
        state = activeEngine.ready()
    }

    fun startGame(from: FunBirdState) {
        val activeEngine = engine ?: return
        gameSession.start()
        beatBest = false
        accept(activeEngine.start(from))
    }

    fun resumeGame() {
        val current = state ?: return
        state = engine?.resume(current) ?: current
    }

    fun pauseGame() {
        val current = state ?: return
        state = engine?.pause(current) ?: current
    }

    fun handleFlap() {
        val current = state ?: return
        val activeEngine = engine ?: return
        when (current.phase) {
            FunBirdPhase.READY -> startGame(current)
            FunBirdPhase.PLAYING -> accept(activeEngine.flap(current))
            FunBirdPhase.PAUSED -> resumeGame()
            FunBirdPhase.GAME_OVER -> {
                banner = null
                startGame(activeEngine.ready())
            }
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        pauseGame()
    }

    val animating = !showInstructions && (phase == FunBirdPhase.READY || phase == FunBirdPhase.PLAYING)
    LaunchedEffect(engine, animating) {
        val activeEngine = engine ?: return@LaunchedEffect
        if (!animating) return@LaunchedEffect
        var lastFrameTime = 0L
        while (true) {
            val frameTime = withFrameNanos { it }
            val current = state ?: break
            if (current.phase != FunBirdPhase.READY && current.phase != FunBirdPhase.PLAYING) break
            if (lastFrameTime == 0L) {
                lastFrameTime = frameTime
                continue
            }
            val delta = ((frameTime - lastFrameTime) / 1_000_000_000f).coerceIn(0f, MAX_FRAME_DELTA_SECONDS)
            lastFrameTime = frameTime
            accept(activeEngine.tick(current, delta))
        }
    }

    val resetEnabled = phase != FunBirdPhase.READY || score > 0
    val style = funBirdThemeFor(level)

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            SecondaryTopBar(
                title = stringResource(R.string.fun_bird_title),
                onBackClick = onBackClick,
                scrollBehavior = scrollBehavior,
                actions = {
                    IconAction(
                        imageVector = Lucide.RotateCcw,
                        contentDescription = stringResource(R.string.cd_restart_game),
                        onClick = { resetGame() },
                        enabled = resetEnabled
                    )
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(GameSurfaceDefaults.ScreenPadding)
                .blur(blurRadius),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(GameSurfaceDefaults.SectionSpacing)
        ) {
            ScoreCard(
                entries = listOf(
                    ScoreCardEntry(
                        title = stringResource(R.string.score_label),
                        value = score.toString()
                    ),
                    ScoreCardEntry(
                        title = stringResource(R.string.fun_bird_level_label),
                        value = level.toString()
                    ),
                    ScoreCardEntry(
                        title = stringResource(R.string.best_score_label),
                        value = bestScore.toString()
                    )
                ),
                modifier = Modifier.fillMaxWidth()
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(GameSurfaceDefaults.BoardShape)
                    .background(GameSurfaceDefaults.boardColor)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(engine) {
                            detectTapGestures { handleFlap() }
                        }
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .onSizeChanged { layoutSize = it }
                    ) {
                        val current = state
                        val activeEngine = engine
                        if (current != null && activeEngine != null) {
                            drawFunBirdStage(current, activeEngine.config, style)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (state?.hasShield == true) FunBirdPill(stringResource(R.string.fun_bird_shield))
                        if (state?.doubleActive == true) FunBirdPill(stringResource(R.string.fun_bird_double))
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = banner != null && phase == FunBirdPhase.PLAYING,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 52.dp),
                        enter = fadeIn(animationSpec = tween(durationMillis = 140)) +
                            scaleIn(initialScale = 0.85f, animationSpec = tween(durationMillis = 200)),
                        exit = fadeOut(animationSpec = tween(durationMillis = 220))
                    ) {
                        FunBirdPill(
                            text = banner?.message.orEmpty(),
                            prominent = true,
                            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite }
                        )
                    }

                    val overlayTitle = when (phase) {
                        FunBirdPhase.READY -> stringResource(R.string.fun_bird_ready_message)
                        FunBirdPhase.PAUSED -> stringResource(R.string.fun_bird_paused_title)
                        FunBirdPhase.GAME_OVER -> stringResource(
                            if (beatBest) R.string.fun_bird_new_best else R.string.fun_bird_game_over_title,
                        )
                        FunBirdPhase.PLAYING -> null
                    }
                    val overlaySubtitle = when (phase) {
                        FunBirdPhase.READY -> stringResource(R.string.fun_bird_tap_hint)
                        FunBirdPhase.PAUSED -> stringResource(R.string.fun_bird_resume_hint)
                        FunBirdPhase.GAME_OVER -> stringResource(R.string.fun_bird_game_over)
                        FunBirdPhase.PLAYING -> null
                    }

                    androidx.compose.animation.AnimatedVisibility(
                        visible = overlayTitle != null,
                        enter = fadeIn(animationSpec = tween(durationMillis = 240)) +
                            scaleIn(initialScale = 0.9f, animationSpec = tween(durationMillis = 320)),
                        exit = fadeOut(animationSpec = tween(durationMillis = 160))
                    ) {
                        val overlayColor = MaterialTheme.colorScheme.surface.copy(
                            alpha = if (phase == FunBirdPhase.GAME_OVER) 0.88f else 0.72f,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(overlayColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                overlayTitle?.let {
                                    Text(
                                        text = it,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                overlaySubtitle?.let {
                                    Text(
                                        text = it,
                                        style = MaterialTheme.typography.bodyLarge,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (phase == FunBirdPhase.GAME_OVER) {
                                    Text(
                                        text = stringResource(R.string.fun_bird_final_score, score),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FunBirdPill(stringResource(R.string.fun_bird_level_reached, level))
                                        FunBirdPill(stringResource(R.string.fun_bird_coins, state?.coins ?: 0))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (phase == FunBirdPhase.PLAYING || phase == FunBirdPhase.PAUSED) {
                val paused = phase == FunBirdPhase.PAUSED
                GamePauseAction(
                    paused = paused,
                    onToggle = { if (paused) resumeGame() else pauseGame() },
                )
            }
        }
    }

    if (showInstructions) {
        RetroGameInstructionsDialog(
            title = stringResource(R.string.fun_bird_title),
            instructions = stringResource(R.string.fun_bird_instructions),
            onPlayClick = {
                showInstructions = false
                if (resetAfterInstructions) {
                    resetGame()
                } else if (phase == FunBirdPhase.PAUSED) {
                    resumeGame()
                }
                resetAfterInstructions = false
            },
            onDismiss = {
                showInstructions = false
                if (resetAfterInstructions) {
                    onBackClick()
                } else if (phase == FunBirdPhase.PAUSED) {
                    resumeGame()
                }
                resetAfterInstructions = false
            },
        )
    }
}

@Composable
private fun FunBirdPill(
    text: String,
    modifier: Modifier = Modifier,
    prominent: Boolean = false,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = if (prominent) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
        },
        contentColor = if (prominent) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = if (prominent) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

private fun funBirdConfig(size: IntSize, density: Density): FunBirdConfig? {
    if (size.width == 0 || size.height == 0) return null
    return with(density) {
        FunBirdConfig(
            stageWidth = size.width.toFloat(),
            stageHeight = size.height.toFloat(),
            groundHeight = 64.dp.toPx(),
            edgePadding = 12.dp.toPx(),
            gravity = 780.dp.toPx(),
            flapImpulse = -250.dp.toPx(),
            baseSpeed = 190.dp.toPx(),
            obstacleWidth = 60.dp.toPx(),
            baseGap = 176.dp.toPx(),
            minGap = 124.dp.toPx(),
            baseSpacing = 215.dp.toPx(),
            birdX = 72.dp.toPx(),
            birdWidth = 46.dp.toPx(),
            birdHeight = 32.dp.toPx(),
            pickupRadius = 11.dp.toPx(),
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFunBirdStage(
    state: FunBirdState,
    config: FunBirdConfig,
    style: FunBirdLevelStyle,
) {
    drawScenery(
        style = style,
        offset = (state.distance * 0.35f) % size.width,
        groundHeight = config.groundHeight
    )

    state.obstacles.forEach { obstacle ->
        drawObstacle(
            x = obstacle.x,
            width = config.obstacleWidth,
            topEnd = obstacle.topEnd(),
            bottomStart = obstacle.bottomStart(config.floor),
            groundHeight = config.groundHeight,
            pipeColor = style.pipeColor,
            pipeHighlight = style.pipeHighlight,
            pipeShadow = style.pipeShadow
        )
    }

    val pulse = sin(state.elapsed * PICKUP_PULSE_SPEED)
    state.pickups.forEach { pickup ->
        drawPickup(pickup.kind, Offset(pickup.x, pickup.y), config.pickupRadius, pulse)
    }

    val birdCenter = Offset(config.birdX, state.birdY)
    val blinking = state.safeSecondsLeft > 0f && sin(state.elapsed * SAFE_BLINK_SPEED) > 0f
    if (!blinking) {
        val tilt = if (state.phase == FunBirdPhase.READY) {
            0f
        } else {
            (state.birdVelocity / -config.flapImpulse * 24f).coerceIn(-24f, 58f)
        }
        rotate(degrees = tilt, pivot = birdCenter) {
            drawBird(
                center = birdCenter,
                bodyWidth = config.birdWidth,
                bodyHeight = config.birdHeight,
                headRadius = config.birdHeight * 0.47f,
                wingWidth = config.birdWidth * 0.6f,
                wingHeight = config.birdHeight * 0.75f,
                bodyColor = Color(0xFFFFEB3B),
                wingColor = Color(0xFFFBC02D),
                bellyColor = Color(0xFFFFFF8D),
                beakColor = Color(0xFFFF8F00),
                eyeColor = Color(0xFF263238),
                eyeHighlightColor = Color.White,
                crestColor = Color(0xFFFFC107),
                cheekColor = Color(0xFFFFCDD2)
            )
        }
    }
    if (state.hasShield) drawShieldAura(birdCenter, config.birdWidth * 0.78f, pulse)
}

private fun playFunBirdSound(soundId: Int, soundPool: SoundPool, rate: Float = 1f) {
    if (soundId == -1) return
    try {
        soundPool.play(soundId, 0.5f, 0.5f, 1, 0, rate.coerceIn(0.5f, 2f))
    } catch (_: IllegalStateException) {
        return
    }
}

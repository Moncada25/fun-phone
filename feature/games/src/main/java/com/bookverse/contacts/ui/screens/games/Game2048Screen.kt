package com.bookverse.contacts.ui.screens.games

import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import com.bookverse.contacts.feature.games.R
import com.bookverse.contacts.ui.components.AppScreenScaffold as Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookverse.contacts.domain.games.GameCompletion
import com.bookverse.contacts.domain.games.GameId
import com.bookverse.contacts.domain.games.GameStatsRepository
import com.bookverse.contacts.domain.games.GameStatsSnapshot
import com.bookverse.contacts.ui.components.GameResultDialog
import com.bookverse.contacts.ui.components.GameResultStat
import com.bookverse.contacts.ui.components.GameResultTone
import com.bookverse.contacts.ui.components.RetroGameInstructionsDialog
import com.bookverse.contacts.ui.components.ScoreCard
import com.bookverse.contacts.ui.components.ScoreCardEntry
import com.bookverse.contacts.ui.components.SecondaryTopBar
import com.bookverse.contacts.ui.components.retroGameDialogBlur
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RotateCcw
import kotlin.math.abs
import kotlin.random.Random
import androidx.compose.animation.animateColorAsState
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.bookverse.contacts.ui.components.GameBoard
import com.bookverse.contacts.ui.components.GameSurfaceDefaults

private const val GAME_2048_SIZE = 5

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun Game2048Screen(
    onBackClick: () -> Unit,
    gameStatsRepository: GameStatsRepository,
) {
    val backgroundColor = MaterialTheme.colorScheme.background
    val gameSession = rememberGameSessionRecorder(GameId.GAME_2048, gameStatsRepository)
    val stats by gameStatsRepository.stats.collectAsStateWithLifecycle(
        initialValue = GameStatsSnapshot(),
    )

    val size = GAME_2048_SIZE
    var showInstructions by rememberSaveable { mutableStateOf(true) }
    val blurRadius = retroGameDialogBlur(showInstructions)
    var gameOver by rememberSaveable { mutableStateOf(false) }
    var score by rememberSaveable { mutableIntStateOf(0) }
    var highScore by rememberSaveable { mutableIntStateOf(0) }
    var values by rememberSaveable(stateSaver = intGridSaver(GAME_2048_SIZE)) {
        mutableStateOf(Array(size) { IntArray(size) })
    }
    var ids by rememberSaveable(stateSaver = longGridSaver(GAME_2048_SIZE)) {
        mutableStateOf(Array(size) { LongArray(size) })
    }
    var nextId by rememberSaveable { mutableLongStateOf(1L) }

    fun empties(): List<Pair<Int, Int>> {
        val list = ArrayList<Pair<Int, Int>>()
        for (i in 0 until size) for (j in 0 until size) if (values[i][j] == 0) list += i to j
        return list
    }

    fun addRandomTile() {
        val e = empties()
        if (e.isEmpty()) return
        val (i, j) = e.random()
        values = values.map { it.clone() }.toTypedArray()
            .also { v -> v[i][j] = if (Random.nextFloat() < 0.9f) 2 else 4 }
        ids = ids.map { it.clone() }.toTypedArray().also { a -> a[i][j] = nextId++ }
    }

    fun startNew(recordSession: Boolean = true) {
        if (recordSession && score > 0 && !gameOver) gameSession.complete(GameCompletion(score = score))
        score = 0
        values = Array(size) { IntArray(size) }
        ids = Array(size) { LongArray(size) }
        nextId = 1L
        addRandomTile()
        addRandomTile()
        gameOver = false
        if (recordSession) gameSession.start()
    }

    data class Line(val v: IntArray, val id: LongArray) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (javaClass != other?.javaClass) return false

            other as Line

            if (!v.contentEquals(other.v)) return false
            if (!id.contentEquals(other.id)) return false

            return true
        }

        override fun hashCode(): Int {
            var result = v.contentHashCode()
            result = 31 * result + id.contentHashCode()
            return result
        }
    }

    fun mergeLeft(line: Line): Triple<IntArray, LongArray, Int> {
        val v = line.v
        val a = line.id
        val nonZero = ArrayList<Pair<Int, Long>>()
        for (k in v.indices) if (v[k] != 0) nonZero += v[k] to a[k]
        val resV = IntArray(size)
        val resA = LongArray(size)
        var i = 0
        var idx = 0
        var gain = 0
        while (idx < nonZero.size) {
            val (cv, cid) = nonZero[idx]
            if (idx + 1 < nonZero.size && nonZero[idx + 1].first == cv) {
                val nv = cv * 2
                resV[i] = nv
                resA[i] = cid
                gain += nv
                idx += 2
            } else {
                resV[i] = cv
                resA[i] = cid
                idx += 1
            }
            i++
        }
        return Triple(resV, resA, gain)
    }

    fun movesAvailable(): Boolean {
        if (empties().isNotEmpty()) return true
        for (i in 0 until size) for (j in 0 until size) {
            val v = values[i][j]
            if (i + 1 < size && values[i + 1][j] == v) return true
            if (j + 1 < size && values[i][j + 1] == v) return true
        }
        return false
    }

    fun move(dir: Dir): Boolean {
        var moved = false
        var gained = 0
        val newV = Array(size) { IntArray(size) }
        val newA = Array(size) { LongArray(size) }
        when (dir) {
            Dir.LEFT -> {
                for (i in 0 until size) {
                    val l = Line(IntArray(size) { values[i][it] }, LongArray(size) { ids[i][it] })
                    val (nv, na, g) = mergeLeft(l)
                    newV[i] = nv
                    newA[i] = na
                    if (!moved && !nv.contentEquals(values[i])) moved = true
                    gained += g
                }
            }

            Dir.RIGHT -> {
                for (i in 0 until size) {
                    val rv = IntArray(size) { values[i][size - 1 - it] }
                    val ra = LongArray(size) { ids[i][size - 1 - it] }
                    val (nv, na, g) = mergeLeft(Line(rv, ra))
                    val rowV = IntArray(size) { nv[size - 1 - it] }
                    val rowA = LongArray(size) { na[size - 1 - it] }
                    newV[i] = rowV
                    newA[i] = rowA
                    if (!moved && !rowV.contentEquals(values[i])) moved = true
                    gained += g
                }
            }

            Dir.UP -> {
                for (j in 0 until size) {
                    val cv = IntArray(size) { values[it][j] }
                    val ca = LongArray(size) { ids[it][j] }
                    val (nv, na, g) = mergeLeft(Line(cv, ca))
                    for (i in 0 until size) {
                        newV[i][j] = nv[i]
                        newA[i][j] = na[i]
                    }
                    if (!moved) {
                        var diff = false
                        for (i in 0 until size) if (values[i][j] != nv[i]) {
                            diff = true; break
                        }
                        if (diff) moved = true
                    }
                    gained += g
                }
            }

            Dir.DOWN -> {
                for (j in 0 until size) {
                    val cv = IntArray(size) { values[size - 1 - it][j] }
                    val ca = LongArray(size) { ids[size - 1 - it][j] }
                    val (nv, na, g) = mergeLeft(Line(cv, ca))
                    for (i in 0 until size) {
                        newV[size - 1 - i][j] = nv[i]
                        newA[size - 1 - i][j] = na[i]
                    }
                    if (!moved) {
                        var diff = false
                        for (i in 0 until size) if (values[i][j] != newV[i][j]) {
                            diff = true; break
                        }
                        if (diff) moved = true
                    }
                    gained += g
                }
            }
        }
        if (moved) {
            values = newV
            ids = newA
            score += gained
            if (score > highScore) {
                highScore = score
            }
            addRandomTile()
            if (!movesAvailable()) gameOver = true
        }
        return moved
    }

    LaunchedEffect(Unit) {
        if (values.all { row -> row.all { it == 0 } }) startNew(recordSession = false)
    }
    LaunchedEffect(stats) {
        highScore = maxOf(highScore, stats.games[GameId.GAME_2048]?.bestScore ?: 0)
    }
    LaunchedEffect(gameOver) {
        if (gameOver) gameSession.complete(GameCompletion(score = score))
    }
    BackHandler { onBackClick() }

    Scaffold(
        topBar = {
            SecondaryTopBar(
                title = stringResource(R.string.game_2048_title),
                onBackClick = onBackClick,
                actions = {
                    IconAction(
                        imageVector = Lucide.RotateCcw,
                        contentDescription = stringResource(R.string.cd_restart_game),
                        onClick = { startNew() }
                    )
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
                .padding(padding)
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
                        title = stringResource(R.string.best_score_label),
                        value = highScore.toString()
                    )
                ),
                modifier = Modifier.fillMaxWidth()
            )

            val colorScheme = MaterialTheme.colorScheme
            val slotColor = GameSurfaceDefaults.slotColor
            GameBoard(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) {
                @Suppress("COMPOSE_APPLIER_CALL_MISMATCH")
                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val cellSpacing = GameSurfaceDefaults.CellSpacing
                    val tileSize: Dp = (maxWidth - cellSpacing * (size - 1)) / size
                    val animSpec =
                        tween<Dp>(durationMillis = 140, easing = LinearOutSlowInEasing)
                    val density = LocalDensity.current
                    val threshold = with(density) { 24.dp.toPx() }
                    val tileShape = GameSurfaceDefaults.CellShape

                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .pointerInput(values) {
                                var dx = 0f
                                var dy = 0f
                                detectDragGestures(
                                    onDragEnd = {
                                        if (abs(dx) > abs(dy) && abs(dx) > threshold) {
                                            if (dx > 0) move(Dir.RIGHT) else move(Dir.LEFT)
                                        } else if (abs(dy) > threshold) {
                                            if (dy > 0) move(Dir.DOWN) else move(Dir.UP)
                                        }
                                        dx = 0f
                                        dy = 0f
                                    },
                                    onDrag = { _, dragAmount ->
                                        dx += dragAmount.x
                                        dy += dragAmount.y
                                    }
                                )
                            }
                    ) {
                        Column(
                            modifier = Modifier.matchParentSize(),
                            verticalArrangement = Arrangement.spacedBy(cellSpacing),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            repeat(size) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(cellSpacing),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    repeat(size) {
                                        Box(
                                            modifier = Modifier
                                                .size(tileSize)
                                                .clip(tileShape)
                                                .background(slotColor)
                                        )
                                    }
                                }
                            }
                        }

                        val tiles = remember(values, ids) {
                            buildList {
                                for (i in 0 until size) for (j in 0 until size) {
                                    val v = values[i][j]
                                    val id = ids[i][j]
                                    if (v != 0 && id != 0L) add(TileItem(id, v, i, j))
                                }
                            }
                        }

                        tiles.forEach { t ->
                            key(t.id) {
                                val xTarget = (tileSize + cellSpacing) * t.col
                                val yTarget = (tileSize + cellSpacing) * t.row
                                val animX by androidx.compose.animation.core.animateDpAsState(
                                    xTarget,
                                    animSpec,
                                    label = "x"
                                )
                                val animY by androidx.compose.animation.core.animateDpAsState(
                                    yTarget,
                                    animSpec,
                                    label = "y"
                                )
                                val (tileBackground, tileContent) = remember(t.value, colorScheme) {
                                    tileColors(t.value, colorScheme)
                                }
                                val animatedBackground by animateColorAsState(
                                    targetValue = tileBackground,
                                    label = "tile_background"
                                )
                                Box(
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                x = animX.roundToPx(),
                                                y = animY.roundToPx(),
                                            )
                                        }
                                        .size(tileSize)
                                        .clip(tileShape)
                                        .background(animatedBackground),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val base = when {
                                        t.value < 128 -> tileSize.value * 0.40f
                                        t.value < 1024 -> tileSize.value * 0.34f
                                        else -> tileSize.value * 0.28f
                                    }
                                    Text(
                                        text = t.value.toString(),
                                        color = tileContent,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = base.sp,
                                        style = MaterialTheme.typography.headlineLarge.copy(
                                            fontFeatureSettings = "tnum"
                                        ),
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showInstructions) {
        RetroGameInstructionsDialog(
            title = stringResource(R.string.game_2048_title),
            instructions = stringResource(R.string.game_2048_instructions_text),
            onPlayClick = {
                showInstructions = false
                gameSession.start()
            },
            onDismiss = { showInstructions = false; onBackClick() },
        )
    }

    if (gameOver) {
        GameResultDialog(
            title = stringResource(R.string.lose_title),
            tone = GameResultTone.LOSS,
            stats = listOf(
                GameResultStat(stringResource(R.string.score_label), score.toString()),
                GameResultStat(stringResource(R.string.best_score_label), highScore.toString()),
            ),
            newBest = score > 0 && score >= highScore,
            primaryText = stringResource(R.string.play_again),
            onPrimaryClick = { showInstructions = false; startNew() },
            onDismiss = { onBackClick() },
        )
    }
}

private enum class Dir { UP, DOWN, LEFT, RIGHT }

private data class TileItem(val id: Long, val value: Int, val row: Int, val col: Int)

private fun tileColors(value: Int, scheme: ColorScheme): Pair<Color, Color> {
    val level = (31 - Integer.numberOfLeadingZeros(value.coerceAtLeast(2))).coerceIn(1, 11)
    val progress = (level - 1) / 10f
    val background = when {
        progress < 0.4f -> lerp(
            scheme.surfaceContainerHighest,
            scheme.primaryContainer,
            progress / 0.4f,
        )
        progress < 0.8f -> lerp(
            scheme.primaryContainer,
            scheme.primary,
            (progress - 0.4f) / 0.4f,
        )
        else -> scheme.primary
    }
    val content = listOf(scheme.onSurface, scheme.onPrimaryContainer, scheme.onPrimary)
        .maxBy { contrastRatio(it, background) }
    return background to content
}

private fun contrastRatio(first: Color, second: Color): Float {
    val a = first.luminance() + 0.05f
    val b = second.luminance() + 0.05f
    return if (a > b) a / b else b / a
}

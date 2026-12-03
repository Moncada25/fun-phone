package com.bookverse.contacts.ui.screens.games

import android.annotation.SuppressLint
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.bookverse.contacts.feature.games.R
import com.bookverse.contacts.core.ui.R as CoreUiR
import com.bookverse.contacts.ui.components.AppScreenScaffold as Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.domain.games.GameCompletion
import com.bookverse.contacts.domain.games.GameId
import com.bookverse.contacts.domain.games.GameOutcome
import com.bookverse.contacts.domain.games.GameStatsRepository
import com.bookverse.contacts.ui.components.RetroGameInstructionsDialog
import com.bookverse.contacts.ui.components.ScoreCard
import com.bookverse.contacts.ui.components.ScoreCardEntry
import com.bookverse.contacts.ui.components.SecondaryTopBar
import com.bookverse.contacts.ui.components.retroGameDialogBlur
import kotlin.random.Random
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.bookverse.contacts.ui.components.GameBoard
import com.bookverse.contacts.ui.components.GamePrimaryAction
import com.bookverse.contacts.ui.components.GameSurfaceDefaults
import com.composables.icons.lucide.Bomb
import com.composables.icons.lucide.Flag
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RotateCcw
import com.composables.icons.lucide.Trophy

data class Cell(
    val row: Int,
    val col: Int,
    val isMine: Boolean = false,
    val isRevealed: Boolean = false,
    val isFlagged: Boolean = false,
    val adjacentMines: Int = 0
)

@SuppressLint("UnusedBoxWithConstraintsScope")
@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MinesweeperScreen(
    onBackClick: () -> Unit,
    gameStatsRepository: GameStatsRepository,
) {
    val scrollBehavior = com.bookverse.contacts.ui.components.rememberAppBarScrollBehavior(expandable = false)
    val haptic = LocalHapticFeedback.current
    val gameSession = rememberGameSessionRecorder(GameId.MINESWEEPER, gameStatsRepository)

    val gridSize = 10
    val totalMines = 15

    var board by remember { mutableStateOf(createBoard(gridSize, totalMines)) }
    var gameOver by remember { mutableStateOf(false) }
    var gameWon by remember { mutableStateOf(false) }
    var showInstructions by remember { mutableStateOf(true) }
    val blurRadius = retroGameDialogBlur(showInstructions)

    val flagsPlaced = board.flatten().count { it.isFlagged }

    LaunchedEffect(gameWon) {
        if (gameWon) {
            gameSession.complete(GameCompletion(outcome = GameOutcome.WIN))
        }
    }

    LaunchedEffect(gameOver) {
        if (gameOver && !gameWon) {
            gameSession.complete(GameCompletion(outcome = GameOutcome.LOSS))
        }
    }

    fun resetGame() {
        board = createBoard(gridSize, totalMines)
        gameOver = false
        gameWon = false
        gameSession.start()
    }

    BackHandler {
        onBackClick()
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            SecondaryTopBar(
                title = stringResource(R.string.minesweeper_title),
                onBackClick = onBackClick,
                scrollBehavior = scrollBehavior,
                actions = {
                    IconAction(
                        imageVector = Lucide.RotateCcw,
                        contentDescription = stringResource(R.string.cd_restart_game),
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            resetGame()
                        }
                    )
                }
            )
        }
    ) { paddingValues ->
        val columnScrollState = rememberScrollState()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(columnScrollState)
                .padding(GameSurfaceDefaults.ScreenPadding)
                .blur(blurRadius),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(GameSurfaceDefaults.SectionSpacing)
        ) {
            ScoreCard(
                entries = listOf(
                    ScoreCardEntry(
                        title = stringResource(R.string.minesweeper_mines_label),
                        value = stringResource(
                            R.string.minesweeper_mines_value,
                            flagsPlaced,
                            totalMines
                        )
                    )
                ),
                modifier = Modifier.fillMaxWidth()
            )

            val darkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
            GameBoard(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
                contentPadding = 8.dp
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(gridSize),
                    modifier = Modifier.fillMaxSize(),
                    userScrollEnabled = false,
                    horizontalArrangement = Arrangement.spacedBy(MINESWEEPER_CELL_SPACING),
                    verticalArrangement = Arrangement.spacedBy(MINESWEEPER_CELL_SPACING)
                ) {
                    items(gridSize * gridSize) { index ->
                        val row = index / gridSize
                        val col = index % gridSize
                        val cell = board[row][col]

                        CellItem(
                            cell = cell,
                            darkSurface = darkSurface,
                            onCellClick = {
                                if (!gameOver && !gameWon && !cell.isFlagged && !cell.isRevealed) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (cell.isMine) {
                                        gameOver = true
                                        board = revealAllMines(board)
                                    } else {
                                        board = revealCellImmutable(board, row, col, gridSize)
                                        if (checkWin(board, totalMines)) {
                                            gameWon = true
                                        }
                                    }
                                }
                            },
                            onCellLongClick = {
                                if (!gameOver && !gameWon && !cell.isRevealed) {
                                    val currentFlags = board.flatten().count { it.isFlagged }
                                    val canAddFlag =
                                        !cell.isFlagged && currentFlags < totalMines
                                    val canRemoveFlag = cell.isFlagged

                                    if (canAddFlag || canRemoveFlag) {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        board = board.map { rowList ->
                                            rowList.map { c ->
                                                if (c.row == row && c.col == col) {
                                                    c.copy(isFlagged = !c.isFlagged)
                                                } else c
                                            }
                                        }
                                    }
                                }
                            }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = gameOver || gameWon,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
                modifier = Modifier.fillMaxWidth()
            ) {
                MinesweeperResultPanel(
                    won = gameWon,
                    onReset = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        resetGame()
                    }
                )
            }
        }
    }

    if (showInstructions) {
        RetroGameInstructionsDialog(
            title = stringResource(R.string.minesweeper_title),
            instructions = stringResource(R.string.minesweeper_instructions_text),
            onPlayClick = {
                showInstructions = false
                gameSession.start()
            },
            onDismiss = { showInstructions = false; onBackClick() },
        )
    }
}

@Composable
private fun MinesweeperResultPanel(
    won: Boolean,
    onReset: () -> Unit,
) {
    val container = if (won) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.errorContainer
    }
    val content = if (won) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onErrorContainer
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        shape = GameSurfaceDefaults.BoardShape,
        color = container,
        contentColor = content,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (won) Lucide.Trophy else Lucide.Bomb,
                contentDescription = null,
                modifier = Modifier.size(28.dp),
            )
            Text(
                text = if (won) {
                    stringResource(R.string.minesweeper_win_message)
                } else {
                    stringResource(R.string.minesweeper_game_over)
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            GamePrimaryAction(
                text = stringResource(CoreUiR.string.reset_label),
                icon = Lucide.RotateCcw,
                onClick = onReset,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CellItem(
    cell: Cell,
    darkSurface: Boolean,
    onCellClick: () -> Unit,
    onCellLongClick: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    val cellColor by animateColorAsState(
        targetValue = when {
            cell.isRevealed && cell.isMine -> colors.errorContainer
            cell.isRevealed -> colors.surfaceContainerLow
            cell.isFlagged -> colors.primaryContainer
            else -> GameSurfaceDefaults.tileColor
        },
        label = "minesweeper_cell_color"
    )
    val cellShape = RoundedCornerShape(8.dp)

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(cellShape)
            .background(cellColor)
            .combinedClickable(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onCellClick()
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onCellLongClick()
                }
            ),
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(
            visible = cell.isFlagged && !cell.isRevealed,
            enter = scaleIn(spring()),
            exit = scaleOut()
        ) {
            Icon(
                imageVector = Lucide.Flag,
                contentDescription = stringResource(R.string.minesweeper_flagged),
                tint = colors.onPrimaryContainer,
                modifier = Modifier.size(16.dp)
            )
        }

        AnimatedVisibility(
            visible = cell.isRevealed && cell.isMine,
            enter = scaleIn(spring()),
            exit = scaleOut()
        ) {
            Icon(
                imageVector = Lucide.Bomb,
                contentDescription = null,
                tint = colors.onErrorContainer,
                modifier = Modifier.size(16.dp)
            )
        }

        AnimatedVisibility(
            visible = cell.isRevealed && cell.adjacentMines > 0 && !cell.isMine,
            enter = scaleIn(spring()),
            exit = scaleOut()
        ) {
            Text(
                text = cell.adjacentMines.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = getNumberColor(cell.adjacentMines, darkSurface)
            )
        }
    }
}

fun createBoard(size: Int, mineCount: Int): List<List<Cell>> {
    val cells = mutableListOf<MutableList<Cell>>()

    for (row in 0 until size) {
        val rowList = mutableListOf<Cell>()
        for (col in 0 until size) {
            rowList.add(Cell(row, col))
        }
        cells.add(rowList)
    }

    var minesPlaced = 0
    while (minesPlaced < mineCount) {
        val row = Random.nextInt(size)
        val col = Random.nextInt(size)
        if (!cells[row][col].isMine) {
            cells[row][col] = cells[row][col].copy(isMine = true)
            minesPlaced++
        }
    }

    for (row in 0 until size) {
        for (col in 0 until size) {
            if (!cells[row][col].isMine) {
                val count = countAdjacentMines(cells, row, col, size)
                cells[row][col] = cells[row][col].copy(adjacentMines = count)
            }
        }
    }

    return cells.map { it.toList() }
}

fun countAdjacentMines(board: List<List<Cell>>, row: Int, col: Int, size: Int): Int {
    var count = 0
    for (i in -1..1) {
        for (j in -1..1) {
            if (i == 0 && j == 0) continue
            val newRow = row + i
            val newCol = col + j
            if (newRow in 0 until size && newCol in 0 until size) {
                if (board[newRow][newCol].isMine) count++
            }
        }
    }
    return count
}

fun revealCellImmutable(board: List<List<Cell>>, row: Int, col: Int, size: Int): List<List<Cell>> {
    val newBoard = board.map { it.toMutableList() }.toMutableList()

    fun revealRecursive(r: Int, c: Int) {
        if (r !in 0 until size || c !in 0 until size) return

        val cell = newBoard[r][c]
        if (cell.isRevealed || cell.isFlagged || cell.isMine) return

        newBoard[r][c] = cell.copy(isRevealed = true)

        if (cell.adjacentMines == 0) {
            for (i in -1..1) {
                for (j in -1..1) {
                    if (i == 0 && j == 0) continue
                    revealRecursive(r + i, c + j)
                }
            }
        }
    }

    revealRecursive(row, col)
    return newBoard.map { it.toList() }
}

fun revealAllMines(board: List<List<Cell>>): List<List<Cell>> {
    return board.map { row ->
        row.map { cell ->
            if (cell.isMine) cell.copy(isRevealed = true) else cell
        }
    }
}

fun checkWin(board: List<List<Cell>>, totalMines: Int): Boolean {
    val allCells = board.flatten()
    val revealedSafeCells = allCells.count { !it.isMine && it.isRevealed }
    val totalSafeCells = allCells.size - totalMines
    return revealedSafeCells == totalSafeCells
}

fun getNumberColor(number: Int, darkSurface: Boolean = false): Color {
    val palette = if (darkSurface) MINESWEEPER_DARK_NUMBER_COLORS else MINESWEEPER_LIGHT_NUMBER_COLORS
    return palette[(number - 1).coerceIn(0, palette.lastIndex)]
}

private val MINESWEEPER_CELL_SPACING = 4.dp

private val MINESWEEPER_LIGHT_NUMBER_COLORS = listOf(
    Color(0xFF1976D2),
    Color(0xFF388E3C),
    Color(0xFFD32F2F),
    Color(0xFF7B1FA2),
    Color(0xFFE65100),
    Color(0xFF00838F),
    Color(0xFF424242),
    Color(0xFF212121),
)

private val MINESWEEPER_DARK_NUMBER_COLORS = listOf(
    Color(0xFF64B5F6),
    Color(0xFF81C784),
    Color(0xFFE57373),
    Color(0xFFCE93D8),
    Color(0xFFFFB74D),
    Color(0xFF4DD0E1),
    Color(0xFFBDBDBD),
    Color(0xFFEEEEEE),
)

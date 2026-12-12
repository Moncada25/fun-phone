package com.bookverse.contacts.ui.screens.games

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import com.bookverse.contacts.feature.games.R
import com.bookverse.contacts.ui.components.AppScreenScaffold as Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bookverse.contacts.domain.games.GameCompletion
import com.bookverse.contacts.domain.games.GameId
import com.bookverse.contacts.domain.games.GameOutcome
import com.bookverse.contacts.domain.games.GameStatsRepository
import com.bookverse.contacts.ui.components.GameResultDialog
import com.bookverse.contacts.ui.components.GameResultTone
import com.bookverse.contacts.ui.components.GameSetupDialog
import com.bookverse.contacts.ui.components.GameSetupOption
import com.bookverse.contacts.ui.components.ScoreCard
import com.bookverse.contacts.ui.components.ScoreCardEntry
import com.bookverse.contacts.ui.components.SecondaryTopBar
import com.bookverse.contacts.ui.components.retroGameDialogBlur
import com.bookverse.contacts.ui.viewmodel.SudokuViewModel
import com.bookverse.contacts.ui.viewmodel.SudokuViewModel.SudokuCell
import com.bookverse.contacts.ui.viewmodel.SudokuViewModel.SudokuDifficulty
import com.bookverse.contacts.ui.viewmodel.SudokuViewModel.SudokuUiState
import java.util.Locale
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import com.bookverse.contacts.ui.components.GameBoard
import com.bookverse.contacts.ui.components.GameSecondaryAction
import com.bookverse.contacts.ui.components.GameSurfaceDefaults
import com.composables.icons.lucide.Eraser
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RotateCcw

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SudokuScreen(
    onBackClick: () -> Unit,
    gameStatsRepository: GameStatsRepository,
) {
    val viewModel: SudokuViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val gameSession = rememberGameSessionRecorder(GameId.SUDOKU, gameStatsRepository)
    val accentColor = MaterialTheme.colorScheme.primary
    val backgroundColor = MaterialTheme.colorScheme.background
    val contentScrollState = rememberScrollState()

    var showDifficultyDialog by remember { mutableStateOf(true) }
    var setupSelectedIndex by remember { mutableIntStateOf(1) }

    val blurRadius = retroGameDialogBlur(showDifficultyDialog)

    val difficultyOptions = listOf(
        GameSetupOption(
            title = stringResource(R.string.sudoku_difficulty_easy),
            description = stringResource(R.string.sudoku_difficulty_easy_description),
        ),
        GameSetupOption(
            title = stringResource(R.string.sudoku_difficulty_medium),
            description = stringResource(R.string.sudoku_difficulty_medium_description),
        ),
        GameSetupOption(
            title = stringResource(R.string.sudoku_difficulty_hard),
            description = stringResource(R.string.sudoku_difficulty_hard_description),
        ),
    )
    val difficultyValues = listOf(
        SudokuDifficulty.EASY,
        SudokuDifficulty.MEDIUM,
        SudokuDifficulty.HARD
    )

    LaunchedEffect(uiState.showVictoryDialog) {
        if (uiState.showVictoryDialog) {
            gameSession.complete(
                GameCompletion(
                    outcome = GameOutcome.WIN,
                    durationSeconds = uiState.elapsedSeconds,
                )
            )
        }
    }

    BackHandler {
        onBackClick()
    }

    val formattedTime =
        remember(uiState.elapsedSeconds) { formatElapsedTime(uiState.elapsedSeconds) }
    val difficultyLabel = when (uiState.difficulty) {
        SudokuDifficulty.EASY -> stringResource(R.string.sudoku_difficulty_easy)
        SudokuDifficulty.MEDIUM -> stringResource(R.string.sudoku_difficulty_medium)
        SudokuDifficulty.HARD -> stringResource(R.string.sudoku_difficulty_hard)
    }

    Scaffold(
        topBar = {
            SecondaryTopBar(
                title = stringResource(R.string.sudoku_title),
                onBackClick = onBackClick,
                actions = {
                    IconAction(
                        imageVector = Lucide.RotateCcw,
                        contentDescription = stringResource(R.string.cd_restart_game),
                        onClick = {
                            viewModel.startNewGame(uiState.difficulty)
                            gameSession.start()
                        },
                    )
                },
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundColor)
                .padding(paddingValues)
                .verticalScroll(contentScrollState)
                .padding(GameSurfaceDefaults.ScreenPadding)
                .blur(blurRadius),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(GameSurfaceDefaults.SectionSpacing)
        ) {
            ScoreCard(
                entries = listOf(
                    ScoreCardEntry(
                        title = stringResource(R.string.time_label),
                        value = formattedTime
                    ),
                    ScoreCardEntry(
                        title = stringResource(R.string.sudoku_difficulty_label),
                        value = difficultyLabel
                    ),
                    ScoreCardEntry(
                        title = stringResource(R.string.sudoku_errors_label),
                        value = uiState.mistakes.toString()
                    )
                ),
                modifier = Modifier.fillMaxWidth()
            )
            SudokuBoard(
                uiState = uiState,
                onCellSelected = { row, col -> viewModel.selectCell(row, col) }
            )
            NumberPad(
                onNumberClick = { viewModel.inputNumber(it) }
            )
            GameSecondaryAction(
                text = stringResource(R.string.sudoku_clear_cell),
                icon = Lucide.Eraser,
                onClick = {
                    viewModel.clearCell()
                    viewModel.clearSelection()
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showDifficultyDialog) {
        GameSetupDialog(
            gameTitle = stringResource(R.string.sudoku_title),
            title = stringResource(R.string.sudoku_setup_title),
            instructions = stringResource(R.string.sudoku_instructions_text),
            options = difficultyOptions,
            selectedIndex = setupSelectedIndex,
            onOptionSelected = { setupSelectedIndex = it },
            accentColor = accentColor,
            onStart = {
                val difficulty = difficultyValues[setupSelectedIndex]
                showDifficultyDialog = false
                viewModel.startNewGame(difficulty)
                gameSession.start()
            },
            onDismiss = {
                showDifficultyDialog = false
                onBackClick()
            },
        )
    }

    if (uiState.showVictoryDialog) {
        GameResultDialog(
            title = stringResource(R.string.sudoku_victory_title),
            tone = GameResultTone.WIN,
            message = pluralStringResource(
                R.plurals.sudoku_victory_message,
                uiState.mistakes,
                formattedTime,
                uiState.mistakes,
            ),
            primaryText = stringResource(R.string.play_again),
            onPrimaryClick = {
                viewModel.dismissVictoryDialog()
                viewModel.startNewGame(uiState.difficulty)
                gameSession.start()
            },
            onDismiss = { viewModel.dismissVictoryDialog() },
        )
    }
}

@Composable
private fun SudokuBoard(
    uiState: SudokuUiState,
    onCellSelected: (Int, Int) -> Unit
) {
    val thinLineColor = MaterialTheme.colorScheme.outlineVariant
    val boxLineColor = MaterialTheme.colorScheme.outline
    GameBoard(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f),
        contentPadding = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .drawWithContent {
                    drawContent()
                    val cell = size.width / 9f
                    val thin = 1.dp.toPx()
                    val thick = 2.dp.toPx()
                    for (index in 1 until 9) {
                        val isBox = index % 3 == 0
                        val color = if (isBox) boxLineColor else thinLineColor
                        val stroke = if (isBox) thick else thin
                        val offset = cell * index
                        drawLine(
                            color = color,
                            start = Offset(offset, 0f),
                            end = Offset(offset, size.height),
                            strokeWidth = stroke
                        )
                        drawLine(
                            color = color,
                            start = Offset(0f, offset),
                            end = Offset(size.width, offset),
                            strokeWidth = stroke
                        )
                    }
                }
        ) {
            uiState.cells.chunked(9).forEach { rowCells ->
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    rowCells.forEach { cell ->
                        val isSelected = uiState.selectedCell == cell.row to cell.col
                        val isPeer = uiState.selectedCell?.let { selected ->
                            selected.first == cell.row ||
                                    selected.second == cell.col ||
                                    (selected.first / 3 == cell.row / 3 && selected.second / 3 == cell.col / 3)
                        } == true
                        val isInvalid = uiState.invalidCells.contains(cell.row to cell.col)
                        SudokuCellView(
                            cell = cell,
                            isSelected = isSelected,
                            isPeer = isPeer,
                            isInvalid = isInvalid,
                            onClick = { onCellSelected(cell.row, cell.col) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RowScope.SudokuCellView(
    cell: SudokuCell,
    isSelected: Boolean,
    isPeer: Boolean,
    isInvalid: Boolean,
    onClick: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val backgroundColor by animateColorAsState(
        targetValue = when {
            isInvalid -> colors.errorContainer
            isSelected -> colors.primaryContainer
            isPeer -> colors.surfaceContainerHigh
            else -> Color.Transparent
        },
        label = "sudoku_cell_background"
    )
    val textColor = when {
        isInvalid -> colors.onErrorContainer
        isSelected -> colors.onPrimaryContainer
        cell.isGiven -> colors.onSurface
        else -> colors.primary
    }

    Box(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .aspectRatio(1f)
            .background(backgroundColor)
            .clickable(enabled = true) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = cell.value?.toString() ?: "",
            color = textColor,
            style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = if (cell.isGiven) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
private fun NumberPad(
    onNumberClick: (Int) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(GameSurfaceDefaults.CellSpacing),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        listOf(
            listOf(1, 2, 3),
            listOf(4, 5, 6),
            listOf(7, 8, 9)
        ).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(GameSurfaceDefaults.CellSpacing)
            ) {
                row.forEach { number ->
                    NumberKeyButton(
                        label = number.toString(),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 56.dp),
                        onClick = { onNumberClick(number) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NumberKeyButton(
    label: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier,
        shape = GameSurfaceDefaults.CellShape,
        colors = ButtonDefaults.filledTonalButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold
        )
    }
}

private fun formatElapsedTime(seconds: Int): String {
    val minutesPart = seconds / 60
    val secondsPart = seconds % 60
    return String.format(Locale.ROOT, "%02d:%02d", minutesPart, secondsPart)
}

package com.bookverse.contacts.ui.screens.games

import android.media.AudioAttributes
import android.media.SoundPool
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Help
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.bookverse.contacts.feature.games.R
import com.bookverse.contacts.ui.components.AppScreenScaffold as Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bookverse.contacts.domain.games.GameCompletion
import com.bookverse.contacts.domain.games.GameId
import com.bookverse.contacts.domain.games.GameOutcome
import com.bookverse.contacts.domain.games.GameStatsRepository
import com.bookverse.contacts.domain.games.GameStatsSnapshot
import com.bookverse.contacts.settings.AnimationSpeed
import com.bookverse.contacts.ui.components.GameSetupDialog
import com.bookverse.contacts.ui.components.GameSetupOption
import com.bookverse.contacts.ui.components.GameResultDialog
import com.bookverse.contacts.ui.components.GameResultStat
import com.bookverse.contacts.ui.components.GameResultTone
import com.bookverse.contacts.ui.components.RetroGameOptionsDialog
import com.bookverse.contacts.ui.components.ScoreCard
import com.bookverse.contacts.ui.components.ScoreCardEntry
import com.bookverse.contacts.ui.components.SecondaryTopBar
import com.bookverse.contacts.ui.components.retroGameDialogBlur
import com.bookverse.contacts.ui.model.CardState
import com.bookverse.contacts.ui.model.MemoryCard
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.ui.viewmodel.BoardSize
import com.bookverse.contacts.ui.viewmodel.CardTheme
import com.bookverse.contacts.ui.viewmodel.MemoryGameViewModel
import com.bookverse.contacts.utils.VibrationUtils
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RotateCcw
import androidx.compose.ui.graphics.graphicsLayer
import com.bookverse.contacts.ui.components.GameBoard
import com.bookverse.contacts.ui.components.GameSurfaceDefaults
import com.bookverse.contacts.ui.components.GameInfoChip

private const val MEMORY_MIN_CARD_SIZE_DP = 48
private const val MEMORY_GRID_SPACING_DP = 6
private const val MEMORY_BOARD_PADDING_DP = 12

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun MemoryGameScreen(
    onBackClick: () -> Unit,
    appSettingsViewModel: AppSettingsViewModel,
    gameStatsRepository: GameStatsRepository,
) {
    val viewModel: MemoryGameViewModel = viewModel()
    val gameState by viewModel.uiState.collectAsStateWithLifecycle()
    val accentColor = MaterialTheme.colorScheme.primary
    val animationSpeed by appSettingsViewModel.animationSpeed.collectAsStateWithLifecycle()
    val vibrationDuration by appSettingsViewModel.vibrationDuration.collectAsStateWithLifecycle()
    val vibrationPattern by appSettingsViewModel.vibrationPattern.collectAsStateWithLifecycle()
    val stats by gameStatsRepository.stats.collectAsStateWithLifecycle(
        initialValue = GameStatsSnapshot(),
    )
    val context = LocalContext.current
    val gameSession = rememberGameSessionRecorder(GameId.MEMORY, gameStatsRepository)
    val scrollBehavior = com.bookverse.contacts.ui.components.rememberAppBarScrollBehavior(expandable = false)

    var bestMoves by remember { mutableIntStateOf(0) }
    var showWinDialog by remember { mutableStateOf(false) }
    var showBoardSizeDialog by remember { mutableStateOf(true) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var selectedTheme by remember { mutableStateOf(CardTheme.Emoji) }
    var selectedBoardSize by remember { mutableStateOf(BoardSize.SMALL) }

    val soundPool = remember {
        SoundPool.Builder()
            .setMaxStreams(2)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .build()
    }
    val matchSoundId = remember { mutableIntStateOf(-1) }

    LaunchedEffect(Unit) {
        val afd = context.assets.openFd("match_sound.ogg")
        matchSoundId.intValue = soundPool.load(afd, 1)
        afd.close()
    }

    DisposableEffect(Unit) {
        onDispose {
            soundPool.release()
        }
    }

    val cards = gameState.cards
    val moves = gameState.moves
    val isGameWon = gameState.isGameWon
    val isBoardLocked = gameState.isBoardLocked
    val lastMatchedName = gameState.lastMatchedName
    val matchedPairs = cards.count { it.state == CardState.MATCHED } / 2
    val totalPairs = cards.size / 2
    val anyDialogVisible = showBoardSizeDialog || showThemeDialog
    val blurRadius = retroGameDialogBlur(anyDialogVisible)
    val selectedThemeLabel = when (selectedTheme) {
        CardTheme.Emoji -> stringResource(R.string.memory_theme_emoji)
        CardTheme.Animals -> stringResource(R.string.memory_theme_animals)
        CardTheme.Food -> stringResource(R.string.memory_theme_food)
        CardTheme.Sports -> stringResource(R.string.memory_theme_sports)
        CardTheme.Nature -> stringResource(R.string.memory_theme_nature)
    }
    val selectedBoardSizeLabel = when (selectedBoardSize) {
        BoardSize.SMALL -> stringResource(R.string.memory_board_size_4x4)
        BoardSize.LARGE -> stringResource(R.string.memory_board_size_6x4)
    }

    fun exitGame() {
        gameSession.abandon()
        onBackClick()
    }

    fun startGame(theme: CardTheme, boardSize: BoardSize) {
        selectedTheme = theme
        selectedBoardSize = boardSize
        viewModel.setCardTheme(theme)
        viewModel.setBoardSize(boardSize)
        viewModel.resetGame()
    }

    fun restartGame() {
        showWinDialog = false
        viewModel.resetGame()
        gameSession.start()
    }

    fun onCardClick(card: MemoryCard) {
        if (isBoardLocked || card.state != CardState.HIDDEN || isGameWon) return
        VibrationUtils.vibrate(context, vibrationDuration, vibrationPattern)
        viewModel.onCardClicked(card)
    }

    LaunchedEffect(lastMatchedName) {
        if (lastMatchedName != null && matchSoundId.intValue != -1) {
            soundPool.play(matchSoundId.intValue, 0.5f, 0.5f, 1, 0, 1f)
        }
    }

    LaunchedEffect(isGameWon) {
        if (isGameWon) {
            showWinDialog = true
            if (moves > 0) {
                val currentBest = bestMoves
                if (currentBest == 0 || moves < currentBest) {
                    bestMoves = moves
                }
                gameSession.complete(
                    GameCompletion(
                        outcome = GameOutcome.WIN,
                        moves = moves,
                    ),
                )
            }
        }
    }

    LaunchedEffect(stats) {
        val storedBest = stats.games[GameId.MEMORY]?.bestMoves ?: 0
        if (storedBest > 0 && (bestMoves == 0 || storedBest < bestMoves)) {
            bestMoves = storedBest
        }
    }

    BackHandler { exitGame() }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            SecondaryTopBar(
                title = stringResource(R.string.memory_game_title),
                onBackClick = ::exitGame,
                scrollBehavior = scrollBehavior,
                actions = {
                    IconAction(
                        imageVector = Lucide.RotateCcw,
                        contentDescription = stringResource(R.string.cd_restart_game),
                        onClick = ::restartGame,
                    )
                },
            )
        },
    ) { paddingValues ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
                .blur(blurRadius),
        ) {
            if (maxWidth >= 600.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MemoryBoardStage(
                        cards = cards,
                        boardSize = selectedBoardSize,
                        matchedPairs = matchedPairs,
                        totalPairs = totalPairs,
                        isBoardLocked = isBoardLocked,
                        animationSpeed = animationSpeed,
                        boardSizeLabel = selectedBoardSizeLabel,
                        wideLayout = true,
                        onCardClick = { card -> onCardClick(card) },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    MemorySidePanel(
                        themeLabel = selectedThemeLabel,
                        moves = moves,
                        bestMoves = bestMoves,
                        matchedPairs = matchedPairs,
                        totalPairs = totalPairs,
                        modifier = Modifier
                            .widthIn(min = 240.dp, max = 320.dp)
                            .fillMaxHeight()
                            .verticalScroll(rememberScrollState()),
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(GameSurfaceDefaults.ScreenPadding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(GameSurfaceDefaults.SectionSpacing),
                ) {
                    GameInfoChip(
                        label = stringResource(R.string.memory_style_label),
                        value = selectedThemeLabel,
                    )
                    MemoryStatsCard(
                        moves = moves,
                        bestMoves = bestMoves,
                        matchedPairs = matchedPairs,
                        totalPairs = totalPairs,
                    )
                    MemoryBoardStage(
                        cards = cards,
                        boardSize = selectedBoardSize,
                        matchedPairs = matchedPairs,
                        totalPairs = totalPairs,
                        isBoardLocked = isBoardLocked,
                        animationSpeed = animationSpeed,
                        boardSizeLabel = selectedBoardSizeLabel,
                        wideLayout = false,
                        onCardClick = { card -> onCardClick(card) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.size(4.dp))
                }
            }
        }
    }

    if (showBoardSizeDialog) {
        GameSetupDialog(
            gameTitle = stringResource(R.string.memory_game_title),
            title = stringResource(R.string.memory_board_size_title),
            instructions = stringResource(R.string.memory_instructions_text),
            options = listOf(
                GameSetupOption(
                    title = stringResource(R.string.memory_board_size_4x4),
                    description = stringResource(R.string.memory_board_size_4x4_description),
                ),
                GameSetupOption(
                    title = stringResource(R.string.memory_board_size_6x4),
                    description = stringResource(R.string.memory_board_size_6x4_description),
                ),
            ),
            selectedIndex = if (selectedBoardSize == BoardSize.LARGE) 1 else 0,
            onOptionSelected = { index ->
                selectedBoardSize = if (index == 1) BoardSize.LARGE else BoardSize.SMALL
            },
            accentColor = accentColor,
            onStart = {
                showBoardSizeDialog = false
                showThemeDialog = true
            },
            onDismiss = ::exitGame,
        )
        return
    }

    if (showThemeDialog) {
        val themeOptions = listOf(
            stringResource(R.string.memory_theme_emoji),
            stringResource(R.string.memory_theme_animals),
            stringResource(R.string.memory_theme_food),
            stringResource(R.string.memory_theme_sports),
            stringResource(R.string.memory_theme_nature),
        )

        RetroGameOptionsDialog(
            title = stringResource(R.string.memory_theme_selection_title),
            options = themeOptions,
            onOptionSelected = { index ->
                val theme = when (index) {
                    1 -> CardTheme.Animals
                    2 -> CardTheme.Food
                    3 -> CardTheme.Sports
                    4 -> CardTheme.Nature
                    else -> CardTheme.Emoji
                }
                showThemeDialog = false
                startGame(theme, selectedBoardSize)
                gameSession.start()
            },
            onDismiss = {
                showThemeDialog = false
                showBoardSizeDialog = true
            },
        )
        return
    }

    if (showWinDialog) {
        GameResultDialog(
            title = stringResource(R.string.memory_win_message),
            tone = GameResultTone.WIN,
            stats = listOf(GameResultStat(stringResource(R.string.moves_label), moves.toString())),
            primaryText = stringResource(R.string.play_again),
            onPrimaryClick = ::restartGame,
            onDismiss = { showWinDialog = false },
        )
    }
}

@Composable
private fun MemorySidePanel(
    themeLabel: String,
    moves: Int,
    bestMoves: Int,
    matchedPairs: Int,
    totalPairs: Int,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        GameInfoChip(
            label = stringResource(R.string.memory_style_label),
            value = themeLabel,
        )
        MemoryStatsCard(
            moves = moves,
            bestMoves = bestMoves,
            matchedPairs = matchedPairs,
            totalPairs = totalPairs,
        )
        MemoryProgressCard(
            matchedPairs = matchedPairs,
            totalPairs = totalPairs,
        )
        MemoryRulesCard()
    }
}

@Composable
private fun MemoryStatsCard(
    moves: Int,
    bestMoves: Int,
    matchedPairs: Int,
    totalPairs: Int,
) {
    ScoreCard(
        entries = listOf(
            ScoreCardEntry(
                title = stringResource(R.string.moves_label),
                value = moves.toString(),
            ),
            ScoreCardEntry(
                title = stringResource(R.string.best_moves_label),
                value = bestMoves.toString(),
            ),
            ScoreCardEntry(
                title = stringResource(R.string.memory_pairs_label),
                value = stringResource(R.string.memory_pairs_value, matchedPairs, totalPairs),
            ),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun MemoryBoardStage(
    cards: List<MemoryCard>,
    boardSize: BoardSize,
    matchedPairs: Int,
    totalPairs: Int,
    isBoardLocked: Boolean,
    animationSpeed: AnimationSpeed,
    boardSizeLabel: String,
    wideLayout: Boolean,
    onCardClick: (MemoryCard) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        MemoryStageHeader(
            matchedPairs = matchedPairs,
            totalPairs = totalPairs,
            boardSizeLabel = boardSizeLabel,
        )
        MemoryBoard(
            cards = cards,
            boardSize = boardSize,
            matchedPairs = matchedPairs,
            totalPairs = totalPairs,
            isBoardLocked = isBoardLocked,
            animationSpeed = animationSpeed,
            onCardClick = onCardClick,
            modifier = if (wideLayout) {
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
            } else {
                Modifier.fillMaxWidth()
            },
        )
    }
}

@Composable
private fun MemoryStageHeader(
    matchedPairs: Int,
    totalPairs: Int,
    boardSizeLabel: String,
) {
    val progress = if (totalPairs > 0) {
        (matchedPairs.toFloat() / totalPairs).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        label = "memory_progress",
    )
    val progressDescription = stringResource(
        R.string.memory_progress_description,
        matchedPairs,
        totalPairs,
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = progressDescription
                liveRegion = LiveRegionMode.Polite
            },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(modifier = Modifier.weight(1f)) {
                MemoryStagePill(
                    label = stringResource(R.string.memory_board_size_short_label),
                    value = boardSizeLabel,
                    modifier = Modifier.weight(1f, fill = false),
                )
            }
            Text(
                text = "${(progress * 100).toInt()}%",
                style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape),
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            gapSize = 0.dp,
            drawStopIndicator = {},
        )
    }
}

@Composable
private fun MemoryStagePill(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MemoryProgressCard(
    matchedPairs: Int,
    totalPairs: Int,
) {
    val progress = if (totalPairs > 0) {
        (matchedPairs.toFloat() / totalPairs).coerceIn(0f, 1f)
    } else {
        0f
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = GameSurfaceDefaults.BoardShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.memory_progress_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(
                        R.string.memory_pairs_value,
                        matchedPairs,
                        totalPairs,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                gapSize = 0.dp,
                drawStopIndicator = {},
            )
        }
    }
}

@Composable
private fun MemoryRulesCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = GameSurfaceDefaults.BoardShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.memory_rules_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.memory_instructions_text),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 5,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun MemoryBoard(
    cards: List<MemoryCard>,
    boardSize: BoardSize,
    matchedPairs: Int,
    totalPairs: Int,
    isBoardLocked: Boolean,
    animationSpeed: AnimationSpeed,
    onCardClick: (MemoryCard) -> Unit,
    modifier: Modifier = Modifier,
) {
    val minBoardWidth = (
        MEMORY_MIN_CARD_SIZE_DP * boardSize.columns +
            MEMORY_GRID_SPACING_DP * (boardSize.columns - 1) +
            MEMORY_BOARD_PADDING_DP * 2
        ).dp
    val boardDescription = stringResource(
        R.string.memory_board_description,
        matchedPairs,
        totalPairs,
    )

    BoxWithConstraints(modifier = modifier) {
        val availableBoardSize = if (maxHeight != Dp.Infinity) {
            minOf(maxWidth, maxHeight)
        } else {
            maxWidth
        }
        val boardWidth = availableBoardSize.coerceAtLeast(minBoardWidth)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            contentAlignment = Alignment.Center,
        ) {
            GameBoard(
                modifier = Modifier
                    .width(boardWidth)
                    .aspectRatio(1f)
                    .semantics {
                        contentDescription = boardDescription
                        liveRegion = LiveRegionMode.Polite
                    },
                contentPadding = MEMORY_BOARD_PADDING_DP.dp,
            ) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(boardSize.columns),
                    modifier = Modifier.fillMaxSize(),
                    userScrollEnabled = false,
                    horizontalArrangement = Arrangement.spacedBy(MEMORY_GRID_SPACING_DP.dp),
                    verticalArrangement = Arrangement.spacedBy(MEMORY_GRID_SPACING_DP.dp),
                ) {
                    items(cards, key = { it.id }) { card ->
                        MemoryCardView(
                            card = card,
                            onClick = { onCardClick(card) },
                            animationSpeed = animationSpeed,
                            boardSize = boardSize,
                            enabled = !isBoardLocked,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MemoryCardView(
    card: MemoryCard,
    onClick: () -> Unit,
    animationSpeed: AnimationSpeed,
    boardSize: BoardSize,
    enabled: Boolean,
) {
    val isFlipped = card.state != CardState.HIDDEN
    val rotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = memoryFloatAnimationSpec(animationSpeed),
        label = "memory_card_flip_${card.id}",
    )
    val scale by animateFloatAsState(
        targetValue = when (card.state) {
            CardState.HIDDEN -> 1f
            CardState.VISIBLE -> 1f
            CardState.MATCHED -> 0.94f
        },
        animationSpec = memoryFloatAnimationSpec(animationSpeed),
        label = "memory_card_scale_${card.id}",
    )
    val cardStateLabel = when (card.state) {
        CardState.HIDDEN -> stringResource(R.string.memory_card_state_hidden)
        CardState.VISIBLE -> stringResource(R.string.memory_card_state_revealed)
        CardState.MATCHED -> stringResource(R.string.memory_card_state_matched)
    }
    val cardDescription = when (card.state) {
        CardState.HIDDEN -> stringResource(R.string.memory_card_hidden_description)
        CardState.VISIBLE -> stringResource(R.string.memory_card_revealed_description, card.name)
        CardState.MATCHED -> stringResource(R.string.memory_card_matched_description, card.name)
    }
    val cardColor = when {
        rotation <= 90f -> MaterialTheme.colorScheme.primaryContainer
        card.state == CardState.MATCHED -> GameSurfaceDefaults.slotColor
        else -> GameSurfaceDefaults.tileColor
    }
    val textStyle = when (boardSize) {
        BoardSize.SMALL -> MaterialTheme.typography.displayMedium
        BoardSize.LARGE -> MaterialTheme.typography.headlineLarge
    }
    val backIconSize = when (boardSize) {
        BoardSize.SMALL -> 28.dp
        BoardSize.LARGE -> 20.dp
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                rotationY = rotation
                cameraDistance = 12f * density
            }
            .clip(GameSurfaceDefaults.CellShape)
            .background(cardColor)
            .clickable(
                enabled = enabled && card.state == CardState.HIDDEN,
                role = Role.Button,
                onClickLabel = stringResource(R.string.memory_card_reveal_action),
                onClick = onClick,
            )
            .semantics {
                contentDescription = cardDescription
                stateDescription = cardStateLabel
            },
        contentAlignment = Alignment.Center,
    ) {
        if (rotation <= 90f) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Help,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                modifier = Modifier.size(backIconSize),
            )
        } else {
            MemoryCardFront(
                name = card.name,
                textStyle = textStyle,
                matched = card.state == CardState.MATCHED,
            )
        }
    }
}

@Composable
private fun MemoryCardFront(
    name: String,
    textStyle: androidx.compose.ui.text.TextStyle,
    matched: Boolean,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { rotationY = 180f }
            .padding(6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = name,
            style = textStyle,
            textAlign = TextAlign.Center,
            modifier = Modifier.graphicsLayer { alpha = if (matched) 0.55f else 1f },
        )
        if (matched) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
    }
}

private fun memoryFloatAnimationSpec(animationSpeed: AnimationSpeed): AnimationSpec<Float> =
    if (animationSpeed == AnimationSpeed.OFF) {
        snap()
    } else {
        tween(
            durationMillis = animationSpeed.durationMs,
            easing = FastOutSlowInEasing,
        )
    }

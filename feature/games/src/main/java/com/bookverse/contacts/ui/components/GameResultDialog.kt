package com.bookverse.contacts.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bookverse.contacts.feature.games.R
import com.bookverse.contacts.ui.theme.AppChrome
import com.composables.icons.lucide.Frown
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Trophy

enum class GameResultTone { WIN, LOSS }

@Immutable
data class GameResultStat(
    val label: String,
    val value: String,
)

@Composable
fun GameResultDialog(
    title: String,
    tone: GameResultTone,
    primaryText: String,
    onPrimaryClick: () -> Unit,
    onDismiss: () -> Unit,
    stats: List<GameResultStat> = emptyList(),
    message: String? = null,
    newBest: Boolean = false,
    secondaryText: String? = null,
    onSecondaryClick: () -> Unit = {},
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(dismissOnClickOutside = false, usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .widthIn(max = 420.dp)
                .testTag(GAME_RESULT_DIALOG_TAG),
            shape = RoundedCornerShape(AppChrome.sheetCorner),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                GameResultBadge(tone = tone)
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                if (newBest) {
                    Text(
                        text = stringResource(R.string.game_result_new_best),
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                            .testTag(GAME_RESULT_NEW_BEST_TAG),
                        style = arcadeLabelStyle,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
                if (stats.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        stats.forEach { stat ->
                            GameResultStatTile(stat = stat, modifier = Modifier.weight(1f))
                        }
                    }
                }
                message?.takeIf(String::isNotBlank)?.let { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AppButton(
                        text = primaryText,
                        onClick = onPrimaryClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(GAME_RESULT_PRIMARY_TAG),
                    )
                    if (secondaryText != null) {
                        AppButton(
                            text = secondaryText,
                            onClick = onSecondaryClick,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(GAME_RESULT_SECONDARY_TAG),
                            variant = AppButtonVariant.Secondary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GameResultBadge(tone: GameResultTone) {
    val colors = MaterialTheme.colorScheme
    val win = tone == GameResultTone.WIN
    Box(
        modifier = Modifier
            .size(72.dp)
            .background(if (win) colors.primaryContainer else colors.surfaceContainerHighest, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (win) Lucide.Trophy else Lucide.Frown,
            contentDescription = null,
            modifier = Modifier.size(34.dp),
            tint = if (win) colors.onPrimaryContainer else colors.onSurfaceVariant,
        )
    }
}

@Composable
private fun GameResultStatTile(
    stat: GameResultStat,
    modifier: Modifier = Modifier,
) {
    val description = "${stat.label}: ${stat.value}"
    Column(
        modifier = modifier
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 14.dp)
            .clearAndSetSemantics { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stat.label.uppercase(),
            style = arcadeLabelStyle,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = stat.value,
            style = arcadeScoreStyle,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

const val GAME_RESULT_DIALOG_TAG = "game_result_dialog"
const val GAME_RESULT_NEW_BEST_TAG = "game_result_new_best"
const val GAME_RESULT_PRIMARY_TAG = "game_result_primary"
const val GAME_RESULT_SECONDARY_TAG = "game_result_secondary"

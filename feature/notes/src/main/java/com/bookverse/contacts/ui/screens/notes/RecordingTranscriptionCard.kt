package com.bookverse.contacts.ui.screens.notes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.feature.notes.R
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppButtonVariant
import com.bookverse.contacts.ui.components.AppCard

internal const val RECORDING_TRANSCRIPTION_TEXT_TAG = "recording_transcription_text"

@Composable
internal fun RecordingTranscriptionCard(
    transcription: String,
    partial: String,
    isTranscribing: Boolean,
    progress: Float,
    languageName: String,
    canTranscribe: Boolean,
    onSelectLanguage: () -> Unit,
    onTranscribe: () -> Unit,
    onStop: () -> Unit,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visibleText = listOf(transcription, partial).filter(String::isNotBlank).joinToString(" ")
    AppCard(modifier = modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = stringResource(R.string.recording_transcription_title),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            if (visibleText.isBlank() && !isTranscribing) {
                Text(
                    text = stringResource(R.string.recording_transcription_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (isTranscribing) {
                Text(
                    text = stringResource(R.string.recording_transcribing),
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (visibleText.isNotBlank()) {
                SelectionContainer {
                    Text(
                        text = visibleText,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(RECORDING_TRANSCRIPTION_TEXT_TAG),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            if (isTranscribing) {
                AppButton(
                    text = stringResource(R.string.recording_transcription_stop),
                    onClick = onStop,
                    modifier = Modifier.fillMaxWidth(),
                    variant = AppButtonVariant.Secondary,
                    icon = Icons.Default.Stop,
                )
            } else if (canTranscribe) {
                AppButton(
                    text = languageName,
                    onClick = onSelectLanguage,
                    modifier = Modifier.fillMaxWidth(),
                    variant = AppButtonVariant.Secondary,
                    icon = Icons.Default.Language,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    AppButton(
                        text = stringResource(
                            if (transcription.isBlank()) {
                                R.string.recording_transcribe
                            } else {
                                R.string.recording_transcribe_again
                            },
                        ),
                        onClick = onTranscribe,
                        modifier = Modifier.weight(1f),
                        variant = if (transcription.isBlank()) AppButtonVariant.Primary else AppButtonVariant.Secondary,
                        icon = Icons.Default.TextFields,
                    )
                    if (transcription.isNotBlank()) {
                        AppButton(
                            text = stringResource(R.string.recording_transcription_copy),
                            onClick = onCopy,
                            modifier = Modifier.weight(1f),
                            variant = AppButtonVariant.Secondary,
                            icon = Icons.Default.ContentCopy,
                        )
                    }
                }
            } else if (transcription.isNotBlank()) {
                AppButton(
                    text = stringResource(R.string.recording_transcription_copy),
                    onClick = onCopy,
                    modifier = Modifier.fillMaxWidth(),
                    variant = AppButtonVariant.Secondary,
                    icon = Icons.Default.ContentCopy,
                )
            }
        }
    }
}

package com.bookverse.contacts.ui.screens.widgets

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.feature.widgets.R
import com.bookverse.contacts.ui.components.AppActionRow
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppButtonVariant
import com.bookverse.contacts.ui.components.AppScreenScaffold
import com.bookverse.contacts.ui.components.GroupedCard
import com.bookverse.contacts.ui.components.LoadingState
import com.bookverse.contacts.ui.components.RadioListRow
import com.bookverse.contacts.ui.components.SecondaryTopBar
import com.bookverse.contacts.ui.components.SectionHeader
import com.bookverse.contacts.ui.components.SwitchListRow
import com.bookverse.contacts.widget.WidgetColorSource
import com.bookverse.contacts.widget.WidgetConfigUiState
import com.bookverse.contacts.widget.WidgetKind
import com.bookverse.contacts.widget.WidgetOptions
import java.text.NumberFormat
import com.bookverse.contacts.core.ui.R as CoreUiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetConfigScreen(
    state: WidgetConfigUiState,
    onOptionsChange: (WidgetOptions) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppScreenScaffold(
        modifier = modifier,
        topBar = {
            SecondaryTopBar(
                title = stringResource(R.string.widget_config_title),
                onBackClick = onCancel,
            )
        },
        bottomBar = {
            AppActionRow(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                AppButton(
                    text = stringResource(CoreUiR.string.cancel),
                    onClick = onCancel,
                    modifier = Modifier.weight(1f),
                    variant = AppButtonVariant.Secondary,
                )
                AppButton(
                    text = stringResource(CoreUiR.string.save),
                    onClick = onSave,
                    modifier = Modifier.weight(1f),
                    enabled = !state.loading,
                    loading = state.saving,
                )
            }
        },
    ) { padding ->
        if (state.loading) {
            LoadingState(modifier = Modifier.fillMaxSize().padding(padding))
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                WidgetConfigOptions(state = state, onOptionsChange = onOptionsChange)
            }
        }
    }
}

@Composable
private fun WidgetConfigOptions(
    state: WidgetConfigUiState,
    onOptionsChange: (WidgetOptions) -> Unit,
) {
    val options = state.options
    val locale = LocalConfiguration.current.locales[0]
    val percentFormat = remember(locale) { NumberFormat.getPercentInstance(locale) }
    val numberFormat = remember(locale) { NumberFormat.getIntegerInstance(locale) }

    when (state.kind) {
        WidgetKind.NOTES -> {
            SectionHeader(text = stringResource(R.string.widget_config_notes_folder_title))
            GroupedCard(
                items = buildList<@Composable () -> Unit> {
                    add {
                        RadioListRow(
                            title = stringResource(R.string.widget_config_notes_all_folders),
                            selected = options.notesFolderId == null,
                            onClick = { onOptionsChange(options.copy(notesFolderId = null)) },
                        )
                    }
                    state.folders.forEach { folder ->
                        add {
                            RadioListRow(
                                title = folder.name,
                                selected = options.notesFolderId == folder.id,
                                onClick = { onOptionsChange(options.copy(notesFolderId = folder.id)) },
                            )
                        }
                    }
                },
            )
            SectionHeader(text = stringResource(R.string.widget_config_notes_count_title))
            GroupedCard(
                items = WidgetOptions.NOTES_COUNT_CHOICES.map { count ->
                    {
                        RadioListRow(
                            title = numberFormat.format(count),
                            selected = options.notesCount == count,
                            onClick = { onOptionsChange(options.copy(notesCount = count)) },
                        )
                    }
                },
            )
        }
        WidgetKind.FAVORITES -> {
            SectionHeader(text = stringResource(R.string.widget_config_content_title))
            GroupedCard(
                items = listOf {
                    SwitchListRow(
                        title = stringResource(R.string.widget_config_favorites_names),
                        checked = options.showFavoriteNames,
                        onCheckedChange = { onOptionsChange(options.copy(showFavoriteNames = it)) },
                    )
                },
            )
        }
        WidgetKind.RECENT_CALLS -> {
            SectionHeader(text = stringResource(R.string.widget_config_content_title))
            GroupedCard(
                items = listOf {
                    SwitchListRow(
                        title = stringResource(R.string.widget_config_calls_only_missed),
                        checked = options.onlyMissedCalls,
                        onCheckedChange = { onOptionsChange(options.copy(onlyMissedCalls = it)) },
                    )
                },
            )
        }
        WidgetKind.EXPENSES, null -> Unit
    }

    SectionHeader(text = stringResource(R.string.widget_config_color_title))
    GroupedCard(
        items = listOf(
            {
                RadioListRow(
                    title = stringResource(R.string.widget_config_color_system),
                    supportingText = stringResource(R.string.widget_config_color_system_description),
                    selected = options.colorSource == WidgetColorSource.SYSTEM,
                    onClick = { onOptionsChange(options.copy(colorSource = WidgetColorSource.SYSTEM)) },
                )
            },
            {
                RadioListRow(
                    title = stringResource(R.string.widget_config_color_accent),
                    supportingText = stringResource(R.string.widget_config_color_accent_description),
                    selected = options.colorSource == WidgetColorSource.APP_ACCENT,
                    onClick = { onOptionsChange(options.copy(colorSource = WidgetColorSource.APP_ACCENT)) },
                )
            },
        ),
    )

    SectionHeader(text = stringResource(R.string.widget_config_opacity_title))
    GroupedCard(
        items = WidgetOptions.OPACITY_CHOICES.map { opacity ->
            {
                RadioListRow(
                    title = percentFormat.format(opacity / 100.0),
                    selected = options.backgroundOpacity == opacity,
                    onClick = { onOptionsChange(options.copy(backgroundOpacity = opacity)) },
                )
            }
        },
    )
}

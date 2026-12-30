package com.bookverse.contacts.ui.screens.settings

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.domain.call.IncludedRingtone
import com.bookverse.contacts.domain.call.PlaylistRingtone
import com.bookverse.contacts.domain.call.RingtonePlaylist
import com.bookverse.contacts.domain.call.RingtonePlaylistPolicy
import com.bookverse.contacts.feature.settings.R
import com.bookverse.contacts.settings.OwnRingtoneStore
import com.bookverse.contacts.ui.components.AppButton
import com.bookverse.contacts.ui.components.AppButtonVariant
import com.bookverse.contacts.ui.components.CheckboxListRow
import com.bookverse.contacts.ui.components.GroupedCard
import com.bookverse.contacts.ui.components.ListRow
import com.bookverse.contacts.ui.screens.calls.RingtonePreview
import com.bookverse.contacts.ui.screens.calls.descriptionRes
import com.bookverse.contacts.ui.screens.calls.labelRes
import com.bookverse.contacts.ui.screens.calls.rememberRingtonePreview
import com.bookverse.contacts.ui.viewmodel.calls.AddRingtonesResult
import com.bookverse.contacts.ui.viewmodel.calls.CallSettingsUiState
import com.bookverse.contacts.ui.viewmodel.calls.CallSettingsViewModel
import com.bookverse.contacts.core.ui.R as CoreUiR

internal enum class RingtoneProblem { INVALID_FILE, LIMIT_REACHED, NO_PICKER }

@Composable
internal fun CallRingtoneSettings(
    state: CallSettingsUiState,
    viewModel: CallSettingsViewModel,
    onDismiss: () -> Unit,
) {
    var problem by rememberSaveable { mutableStateOf<RingtoneProblem?>(null) }
    val fallbackName = stringResource(CoreUiR.string.ringtone)
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        viewModel.addOwnRingtones(uris, fallbackName) { result ->
            problem = when (result) {
                AddRingtonesResult.ADDED -> null
                AddRingtonesResult.SOME_INVALID -> RingtoneProblem.INVALID_FILE
                AddRingtonesResult.LIMIT_REACHED -> RingtoneProblem.LIMIT_REACHED
            }
        }
    }
    CallRingtoneSheet(
        playlist = state.ringtonePlaylist,
        adding = state.addingRingtones,
        problem = problem,
        onRandomChanged = viewModel::setRandomRingtone,
        onIncludedChanged = viewModel::setIncludedRingtone,
        onAdd = {
            problem = try {
                picker.launch(AUDIO_MIME_TYPES)
                null
            } catch (_: ActivityNotFoundException) {
                RingtoneProblem.NO_PICKER
            }
        },
        onRemove = viewModel::removeOwnRingtone,
        onDismiss = onDismiss,
    )
}

@Composable
internal fun CallRingtoneSheet(
    playlist: RingtonePlaylist,
    adding: Boolean,
    problem: RingtoneProblem?,
    onRandomChanged: (Boolean) -> Unit,
    onIncludedChanged: (IncludedRingtone, Boolean) -> Unit,
    onAdd: () -> Unit,
    onRemove: (PlaylistRingtone.Own) -> Unit,
    onDismiss: () -> Unit,
) {
    val preview = rememberRingtonePreview()
    SettingsSheetScaffold(
        title = stringResource(CoreUiR.string.ringtone),
        subtitle = stringResource(R.string.call_ringtone_description),
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            RingtoneModeOptions(
                random = playlist.random,
                onRandomChanged = { random ->
                    preview.stop()
                    onRandomChanged(random)
                },
            )
            if (playlist.random) {
                if (playlist.ringtones.isEmpty()) {
                    RingtoneNote(text = stringResource(R.string.call_ringtone_empty))
                }
                IncludedRingtones(
                    included = playlist.included,
                    preview = preview,
                    onIncludedChanged = onIncludedChanged,
                )
                OwnRingtones(
                    own = playlist.own,
                    adding = adding,
                    problem = problem,
                    preview = preview,
                    onAdd = {
                        preview.stop()
                        onAdd()
                    },
                    onRemove = { ringtone ->
                        if (preview.playing == ringtone) preview.stop()
                        onRemove(ringtone)
                    },
                )
            }
        }
    }
}

@Composable
private fun RingtoneModeOptions(random: Boolean, onRandomChanged: (Boolean) -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SettingsChoiceRow(
            label = stringResource(CoreUiR.string.contact_ringtone_default),
            supportingText = stringResource(R.string.call_ringtone_default_description),
            selected = !random,
            onClick = { onRandomChanged(false) },
            modifier = Modifier.testTag(CALL_RINGTONE_DEFAULT_TAG),
            leadingContent = { Icon(imageVector = Icons.Outlined.PhoneAndroid, contentDescription = null) },
        )
        SettingsChoiceRow(
            label = stringResource(R.string.call_ringtone_random),
            supportingText = stringResource(R.string.call_ringtone_random_description),
            selected = random,
            onClick = { onRandomChanged(true) },
            modifier = Modifier.testTag(CALL_RINGTONE_RANDOM_TAG),
            leadingContent = { Icon(imageVector = Icons.Outlined.Shuffle, contentDescription = null) },
        )
    }
}

@Composable
private fun IncludedRingtones(
    included: Set<IncludedRingtone>,
    preview: RingtonePreview,
    onIncludedChanged: (IncludedRingtone, Boolean) -> Unit,
) {
    SettingsSheetSectionTitle(
        text = stringResource(CoreUiR.string.contact_ringtone_included),
        description = stringResource(R.string.call_ringtone_included_hint),
        modifier = Modifier.padding(top = 8.dp),
    )
    GroupedCard(
        items = IncludedRingtone.entries.map { ringtone ->
            {
                val name = stringResource(ringtone.labelRes)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CheckboxListRow(
                        title = name,
                        supportingText = stringResource(ringtone.descriptionRes),
                        checked = ringtone in included,
                        onCheckedChange = { playable -> onIncludedChanged(ringtone, playable) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag(includedRingtoneTag(ringtone)),
                    )
                    RingtonePreviewButton(PlaylistRingtone.Included(ringtone), name, preview)
                }
            }
        },
        dividerInset = RINGTONE_DIVIDER_INSET,
    )
}

@Composable
private fun OwnRingtones(
    own: List<PlaylistRingtone.Own>,
    adding: Boolean,
    problem: RingtoneProblem?,
    preview: RingtonePreview,
    onAdd: () -> Unit,
    onRemove: (PlaylistRingtone.Own) -> Unit,
) {
    SettingsSheetSectionTitle(
        text = stringResource(R.string.call_ringtone_own_title),
        description = stringResource(
            R.string.call_ringtone_own_description,
            RingtonePlaylistPolicy.MAX_OWN_RINGTONES,
        ),
        modifier = Modifier.padding(top = 8.dp),
    )
    GroupedCard(
        items = own.map { ringtone ->
            {
                ListRow(
                    title = ringtone.name,
                    trailing = {
                        Row {
                            RingtonePreviewButton(ringtone, ringtone.name, preview)
                            IconButton(
                                onClick = { onRemove(ringtone) },
                                modifier = Modifier.testTag(removeOwnRingtoneTag(ringtone)),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = stringResource(R.string.call_ringtone_remove, ringtone.name),
                                )
                            }
                        }
                    },
                )
            }
        },
        dividerInset = RINGTONE_DIVIDER_INSET,
    )
    problem?.let { RingtoneNote(text = ringtoneProblemText(it), isError = true) }
    AppButton(
        text = stringResource(if (adding) R.string.call_ringtone_adding else R.string.call_ringtone_add),
        onClick = onAdd,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(CALL_RINGTONE_ADD_TAG),
        variant = AppButtonVariant.Secondary,
        icon = Icons.Default.Add,
        enabled = RingtonePlaylistPolicy.remainingSlots(own) > 0,
        loading = adding,
    )
}

@Composable
private fun RingtonePreviewButton(ringtone: PlaylistRingtone, name: String, preview: RingtonePreview) {
    val playing = preview.playing == ringtone
    IconButton(onClick = { preview.toggle(ringtone) }) {
        Icon(
            imageVector = if (playing) Icons.Outlined.StopCircle else Icons.Outlined.PlayCircle,
            contentDescription = stringResource(
                if (playing) CoreUiR.string.contact_ringtone_stop else CoreUiR.string.contact_ringtone_play,
                name,
            ),
        )
    }
}

@Composable
private fun RingtoneNote(text: String, isError: Boolean = false) {
    Text(
        text = text,
        modifier = Modifier
            .padding(horizontal = 4.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodySmall,
        color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ringtoneProblemText(problem: RingtoneProblem): String = when (problem) {
    RingtoneProblem.INVALID_FILE ->
        stringResource(R.string.call_ringtone_add_error, OwnRingtoneStore.MAX_SOURCE_MEGABYTES)
    RingtoneProblem.LIMIT_REACHED ->
        stringResource(R.string.call_ringtone_limit, RingtonePlaylistPolicy.MAX_OWN_RINGTONES)
    RingtoneProblem.NO_PICKER -> stringResource(R.string.call_ringtone_no_picker)
}

@Composable
internal fun callRingtoneLabel(playlist: RingtonePlaylist): String = if (playlist.random) {
    stringResource(R.string.call_ringtone_random_value, playlist.ringtones.size)
} else {
    stringResource(CoreUiR.string.contact_ringtone_default)
}

internal fun includedRingtoneTag(ringtone: IncludedRingtone): String = "call_ringtone_${ringtone.name}"

internal fun removeOwnRingtoneTag(ringtone: PlaylistRingtone.Own): String = "call_ringtone_remove_${ringtone.id}"

internal const val CALL_RINGTONE_DEFAULT_TAG = "call_ringtone_default"
internal const val CALL_RINGTONE_RANDOM_TAG = "call_ringtone_random"
internal const val CALL_RINGTONE_ADD_TAG = "call_ringtone_add"
private val RINGTONE_DIVIDER_INSET = 16.dp
private val AUDIO_MIME_TYPES = arrayOf("audio/*", "application/ogg")

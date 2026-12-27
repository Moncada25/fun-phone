package com.bookverse.contacts.ui.components

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import androidx.core.net.toUri
import com.bookverse.contacts.domain.call.ContactRingtone
import com.bookverse.contacts.domain.call.IncludedRingtone
import com.bookverse.contacts.feature.contacts.R
import com.bookverse.contacts.ui.screens.settings.SettingsChoiceRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal fun Uri?.toContactRingtone(): ContactRingtone = ContactRingtone.fromStoredValue(this?.toString())

internal fun ContactRingtone.toUri(): Uri? = toStoredValue()?.toUri()

@Composable
internal fun contactRingtoneLabel(ringtone: ContactRingtone): String = when (ringtone) {
    ContactRingtone.Default -> stringResource(R.string.contact_ringtone_default)
    ContactRingtone.Silent -> stringResource(R.string.contact_ringtone_silent)
    is ContactRingtone.Included -> stringResource(ringtone.ringtone.labelRes())
    is ContactRingtone.Custom -> ringtoneTitle(ringtone) ?: stringResource(R.string.ringtone)
}

@Composable
internal fun ContactRingtoneSheet(
    selected: ContactRingtone,
    onSelected: (ContactRingtone) -> Unit,
    onDismiss: () -> Unit,
) {
    val pickerTitle = stringResource(R.string.select_ringtone)
    val pickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            onSelected(ContactRingtone.fromPickerResult(result.data?.pickedRingtone()?.toString()))
            onDismiss()
        }
    }

    val packageName = LocalContext.current.packageName
    val preview = rememberRingtonePreview()

    fun select(ringtone: ContactRingtone) {
        onSelected(ringtone)
        onDismiss()
    }

    var choosingIncluded by rememberSaveable { mutableStateOf(false) }

    fun returnToOptions() {
        preview.stop()
        choosingIncluded = false
    }

    ButtonSheetScaffold(
        title = stringResource(if (choosingIncluded) R.string.contact_ringtone_included else R.string.ringtone),
        subtitle = if (choosingIncluded) null else stringResource(R.string.contact_ringtone_description),
        navigationIcon = if (choosingIncluded) {
            { SheetBackButton(onClick = ::returnToOptions) }
        } else {
            null
        },
        onDismiss = onDismiss,
    ) {
        if (choosingIncluded) {
            BackHandler(onBack = ::returnToOptions)
            IncludedRingtoneList(
                selected = (selected as? ContactRingtone.Included)?.ringtone,
                preview = preview,
                onSelected = { select(ContactRingtone.Included(it, packageName)) },
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .selectableGroup(),
            )
            return@ButtonSheetScaffold
        }
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SettingsChoiceRow(
                label = stringResource(R.string.contact_ringtone_default),
                supportingText = ringtoneTitle(ContactRingtone.Default),
                selected = selected == ContactRingtone.Default,
                onClick = { select(ContactRingtone.Default) },
                leadingContent = { RingtoneOptionIcon(Icons.Outlined.PhoneAndroid) },
            )
            SettingsChoiceRow(
                label = stringResource(R.string.contact_ringtone_choose),
                supportingText = if (selected is ContactRingtone.Custom) {
                    contactRingtoneLabel(selected)
                } else {
                    stringResource(R.string.contact_ringtone_choose_description)
                },
                selected = selected is ContactRingtone.Custom,
                onClick = { pickerLauncher.launch(ringtonePickerIntent(pickerTitle, selected)) },
                leadingContent = { RingtoneOptionIcon(Icons.Outlined.LibraryMusic) },
            )
            SettingsChoiceRow(
                label = stringResource(R.string.contact_ringtone_included),
                supportingText = if (selected is ContactRingtone.Included) {
                    contactRingtoneLabel(selected)
                } else {
                    stringResource(R.string.contact_ringtone_included_description)
                },
                selected = selected is ContactRingtone.Included,
                onClick = { choosingIncluded = true },
                leadingContent = { RingtoneOptionIcon(Icons.Outlined.MusicNote) },
            )
            SettingsChoiceRow(
                label = stringResource(R.string.contact_ringtone_silent),
                supportingText = stringResource(R.string.contact_ringtone_silent_description),
                selected = selected == ContactRingtone.Silent,
                onClick = { select(ContactRingtone.Silent) },
                leadingContent = { RingtoneOptionIcon(Icons.AutoMirrored.Outlined.VolumeOff) },
            )
        }
    }
}

@Composable
private fun IncludedRingtoneList(
    selected: IncludedRingtone?,
    preview: RingtonePreview,
    onSelected: (IncludedRingtone) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        IncludedRingtone.entries.forEach { ringtone ->
            IncludedRingtoneRow(
                ringtone = ringtone,
                selected = ringtone == selected,
                playing = ringtone == preview.playing,
                onSelect = { onSelected(ringtone) },
                onTogglePreview = { preview.toggle(ringtone) },
            )
        }
    }
}

@Composable
private fun IncludedRingtoneRow(
    ringtone: IncludedRingtone,
    selected: Boolean,
    playing: Boolean,
    onSelect: () -> Unit,
    onTogglePreview: () -> Unit,
) {
    val name = stringResource(ringtone.labelRes())
    Row(verticalAlignment = Alignment.CenterVertically) {
        SettingsChoiceRow(
            label = name,
            supportingText = stringResource(ringtone.descriptionRes()),
            selected = selected,
            onClick = onSelect,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = onTogglePreview) {
            Icon(
                imageVector = if (playing) Icons.Outlined.StopCircle else Icons.Outlined.PlayCircle,
                contentDescription = stringResource(
                    if (playing) R.string.contact_ringtone_stop else R.string.contact_ringtone_play,
                    name,
                ),
            )
        }
    }
}

@StringRes
private fun IncludedRingtone.labelRes(): Int = when (this) {
    IncludedRingtone.DAWN -> R.string.contact_ringtone_dawn
    IncludedRingtone.FOREST -> R.string.contact_ringtone_forest
    IncludedRingtone.CRYSTAL -> R.string.contact_ringtone_crystal
    IncludedRingtone.NEON -> R.string.contact_ringtone_neon
    IncludedRingtone.BREEZE -> R.string.contact_ringtone_breeze
    IncludedRingtone.CLASSIC -> R.string.contact_ringtone_classic
    IncludedRingtone.PULSE -> R.string.contact_ringtone_pulse
    IncludedRingtone.FIESTA -> R.string.contact_ringtone_fiesta
}

@StringRes
private fun IncludedRingtone.descriptionRes(): Int = when (this) {
    IncludedRingtone.DAWN -> R.string.contact_ringtone_dawn_description
    IncludedRingtone.FOREST -> R.string.contact_ringtone_forest_description
    IncludedRingtone.CRYSTAL -> R.string.contact_ringtone_crystal_description
    IncludedRingtone.NEON -> R.string.contact_ringtone_neon_description
    IncludedRingtone.BREEZE -> R.string.contact_ringtone_breeze_description
    IncludedRingtone.CLASSIC -> R.string.contact_ringtone_classic_description
    IncludedRingtone.PULSE -> R.string.contact_ringtone_pulse_description
    IncludedRingtone.FIESTA -> R.string.contact_ringtone_fiesta_description
}

@Composable
private fun RingtoneOptionIcon(imageVector: ImageVector) {
    Icon(imageVector = imageVector, contentDescription = null)
}

@Composable
private fun ringtoneTitle(ringtone: ContactRingtone): String? {
    val context = LocalContext.current
    val title by produceState<String?>(initialValue = null, ringtone) {
        value = withContext(Dispatchers.IO) { loadRingtoneTitle(context, ringtone) }
    }
    return title
}

private fun loadRingtoneTitle(context: Context, ringtone: ContactRingtone): String? {
    val uri = when (ringtone) {
        ContactRingtone.Default ->
            RingtoneManager.getActualDefaultRingtoneUri(context, RingtoneManager.TYPE_RINGTONE)
        is ContactRingtone.Custom -> ringtone.uri.toUri()
        ContactRingtone.Silent, is ContactRingtone.Included -> null
    } ?: return null
    return runCatching { RingtoneManager.getRingtone(context, uri)?.getTitle(context) }.getOrNull()
}

private fun ringtonePickerIntent(title: String, selected: ContactRingtone): Intent {
    val existing = when (selected) {
        ContactRingtone.Default -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        ContactRingtone.Silent, is ContactRingtone.Included, is ContactRingtone.Custom -> selected.toUri()
    }
    return Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
        .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_RINGTONE)
        .putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE, title)
        .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existing)
        .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
        .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
}

private fun Intent.pickedRingtone(): Uri? =
    IntentCompat.getParcelableExtra(this, RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)

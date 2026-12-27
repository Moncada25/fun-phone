package com.bookverse.contacts.ui.components

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import androidx.core.net.toUri
import com.bookverse.contacts.domain.call.ContactRingtone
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

    fun select(ringtone: ContactRingtone) {
        onSelected(ringtone)
        onDismiss()
    }

    ButtonSheetScaffold(
        title = stringResource(R.string.ringtone),
        subtitle = stringResource(R.string.contact_ringtone_description),
        onDismiss = onDismiss,
    ) {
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
        ContactRingtone.Silent -> null
        is ContactRingtone.Custom -> ringtone.uri.toUri()
    } ?: return null
    return runCatching { RingtoneManager.getRingtone(context, uri)?.getTitle(context) }.getOrNull()
}

private fun ringtonePickerIntent(title: String, selected: ContactRingtone): Intent {
    val existing = when (selected) {
        ContactRingtone.Default -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        ContactRingtone.Silent -> null
        is ContactRingtone.Custom -> selected.uri.toUri()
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

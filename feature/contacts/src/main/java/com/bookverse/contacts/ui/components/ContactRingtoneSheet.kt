package com.bookverse.contacts.ui.components

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import com.bookverse.contacts.domain.call.ContactRingtone
import com.bookverse.contacts.feature.contacts.R

internal fun Uri?.toContactRingtone(): ContactRingtone = ContactRingtone.fromStoredValue(this?.toString())

internal fun ContactRingtone.toUri(): Uri? = toStoredValue()?.toUri()

@Composable
internal fun ContactRingtoneSheet(
    selected: ContactRingtone,
    onSelected: (ContactRingtone) -> Unit,
    onDismiss: () -> Unit,
) {
    RingtoneSheet(
        subtitle = stringResource(R.string.contact_ringtone_description),
        selected = selected,
        onSelected = { ringtone ->
            onSelected(ringtone)
            onDismiss()
        },
        onDismiss = onDismiss,
    )
}

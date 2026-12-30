package com.bookverse.contacts.ui.screens.contacts

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContactPage
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.bookverse.contacts.feature.contacts.R
import com.bookverse.contacts.ui.components.OptionsDialog

@Composable
internal fun ContactShareOptionsDialog(
    onShareQr: () -> Unit,
    onShareVCard: (() -> Unit)?,
    onCopyToSim: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val options = listOfNotNull(
        Triple(stringResource(R.string.share_qr), Icons.Default.QrCode2, onShareQr),
        onShareVCard?.let { Triple(stringResource(R.string.share_vcard), Icons.Default.ContactPage, it) },
        onCopyToSim?.let { Triple(stringResource(R.string.sim_contact_copy), Icons.Default.SimCard, it) },
    )
    OptionsDialog(
        title = stringResource(R.string.share_contact),
        options = options.map { it.first },
        icons = options.map { it.second },
        onOptionSelected = { index ->
            onDismiss()
            options[index].third()
        },
        onDismiss = onDismiss,
    )
}

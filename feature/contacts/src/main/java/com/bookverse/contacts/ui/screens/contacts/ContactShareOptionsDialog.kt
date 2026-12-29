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
    onShareVCard: () -> Unit,
    onCopyToSim: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    OptionsDialog(
        title = stringResource(R.string.share_contact),
        options = listOfNotNull(
            stringResource(R.string.share_qr),
            stringResource(R.string.share_vcard),
            onCopyToSim?.let { stringResource(R.string.sim_contact_copy) },
        ),
        icons = listOfNotNull(
            Icons.Default.QrCode2,
            Icons.Default.ContactPage,
            onCopyToSim?.let { Icons.Default.SimCard },
        ),
        onOptionSelected = { index ->
            onDismiss()
            when (index) {
                0 -> onShareQr()
                1 -> onShareVCard()
                2 -> onCopyToSim?.invoke()
            }
        },
        onDismiss = onDismiss,
    )
}

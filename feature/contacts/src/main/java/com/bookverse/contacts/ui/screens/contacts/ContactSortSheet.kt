package com.bookverse.contacts.ui.screens.contacts

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.bookverse.contacts.domain.contacts.ContactSortOrder
import com.bookverse.contacts.feature.contacts.R
import com.bookverse.contacts.ui.screens.settings.SettingsSelectionSheet

@StringRes
internal fun ContactSortOrder.labelRes(): Int = when (this) {
    ContactSortOrder.FIRST_NAME -> R.string.contact_sort_first_name
    ContactSortOrder.LAST_NAME -> R.string.contact_sort_last_name
    ContactSortOrder.RECENTLY_ADDED -> R.string.contact_sort_recently_added
    ContactSortOrder.ACCOUNT -> R.string.contact_sort_account
}

@Composable
internal fun ContactSortSheet(
    selected: ContactSortOrder,
    onSelect: (ContactSortOrder) -> Unit,
    onDismiss: () -> Unit,
) {
    SettingsSelectionSheet(
        onDismiss = onDismiss,
        title = stringResource(R.string.contact_sort_title),
        options = ContactSortOrder.entries,
        selectedOption = selected,
        onSelected = onSelect,
        optionKey = ContactSortOrder::name,
        optionLabel = { order -> stringResource(order.labelRes()) },
    )
}

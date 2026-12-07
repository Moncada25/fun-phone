package com.bookverse.contacts.ui.screens.history

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.bookverse.contacts.feature.dialer.R
import com.bookverse.contacts.ui.components.EmptyState

@Composable
internal fun HistoryNoResults(
    isSearch: Boolean,
    modifier: Modifier = Modifier,
) {
    EmptyState(
        title = stringResource(
            if (isSearch) {
                R.string.history_search_empty_title
            } else {
                R.string.history_filter_empty_title
            },
        ),
        modifier = modifier,
        icon = Icons.Default.FilterList,
        description = stringResource(
            if (isSearch) {
                R.string.history_search_empty_description
            } else {
                R.string.history_filter_empty_description
            },
        ),
    )
}

package com.bookverse.contacts.ui.screens.expenses

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.domain.expenses.ExpenseNoteSuggestion
import com.bookverse.contacts.feature.expenses.R
import com.bookverse.contacts.ui.components.AppFilterChip

@Composable
internal fun FrequentNotesRow(
    suggestions: List<ExpenseNoteSuggestion>,
    onSelected: (ExpenseNoteSuggestion) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = stringResource(R.string.expense_frequent_notes_label),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(suggestions, key = { it.note }) { suggestion ->
                AppFilterChip(
                    selected = false,
                    onClick = { onSelected(suggestion) },
                    label = suggestion.note,
                    showCheckmark = false,
                )
            }
        }
    }
}

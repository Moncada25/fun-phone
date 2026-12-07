package com.bookverse.contacts.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.data.model.ContactTag
import com.bookverse.contacts.ui.theme.tagColorOrDefault

@Composable
fun TagFilterBar(
    tags: List<ContactTag>,
    selectedTagIds: Set<Long>,
    onTagToggle: (Long) -> Unit,
    onClearFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = tags.isNotEmpty(),
        modifier = modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background),
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
        ) {
            if (selectedTagIds.isNotEmpty()) {
                item {
                    AppFilterChip(
                        selected = false,
                        onClick = onClearFilter,
                        label = stringResource(R.string.all_filter),
                    )
                }
            }

            items(
                items = tags,
                key = { it.id },
            ) { tag ->
                val tagColor = tagColorOrDefault(tag.colorHex)
                AppFilterChip(
                    selected = selectedTagIds.contains(tag.id),
                    onClick = { onTagToggle(tag.id) },
                    label = tag.name,
                    leadingIcon = {
                        Canvas(
                            modifier = Modifier.size(12.dp),
                        ) {
                            drawCircle(color = tagColor)
                        }
                    },
                )
            }
        }
    }
}

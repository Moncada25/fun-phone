package com.bookverse.contacts.ui.screens.contacts

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.mapSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.feature.contacts.R
import com.bookverse.contacts.ui.components.ContactAvatarText
import com.bookverse.contacts.ui.components.FastScroller
import com.bookverse.contacts.ui.components.SearchableSelectionDialog
import com.bookverse.contacts.ui.components.SelectionDialogRow
import com.bookverse.contacts.utils.ContactDisplay
import com.bookverse.contacts.utils.avatarLabel
import com.bookverse.contacts.utils.groupContactsAlphabetically
import com.bookverse.contacts.utils.initialInfo
import java.util.Locale
import com.bookverse.contacts.core.ui.R as CoreUiR

private val favoriteDraftSaver = mapSaver<SnapshotStateMap<String, Boolean>>(
    save = { it.toMap() },
    restore = { saved ->
        mutableStateMapOf<String, Boolean>().apply {
            saved.forEach { (id, selected) -> put(id, selected as Boolean) }
        }
    },
)

@Composable
internal fun AddFavoritesDialog(
    contacts: List<Contact>,
    loadContactPhoto: suspend (Uri) -> Bitmap?,
    onDismiss: () -> Unit,
    onAddFavorites: (List<String>) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val changes = rememberSaveable(saver = favoriteDraftSaver) { mutableStateMapOf<String, Boolean>() }
    val selectedIds = contacts.filter { changes[it.id] ?: it.isFavorite }.mapTo(mutableSetOf()) { it.id }
    val sorted = remember(contacts) {
        contacts.sortedWith(
            compareBy<Contact> { it.initialInfo().category }
                .thenBy { it.initialInfo().sortKey }
                .thenBy { it.name.lowercase(Locale.ROOT) },
        )
    }
    val filter = query.trim()
    val filtered = remember(sorted, filter) {
        if (filter.isEmpty()) sorted else sorted.filter { contact ->
            contact.name.contains(filter, ignoreCase = true) || contact.phones.any { it.number.contains(filter) }
        }
    }
    val sections = remember(sorted) {
        var position = 0
        groupContactsAlphabetically(sorted).map { group ->
            val start = position
            position += group.contacts.size
            group.label to start
        }
    }
    val listState = rememberLazyListState()
    SearchableSelectionDialog(
        title = stringResource(R.string.add_favorites_cta),
        subtitle = pluralStringResource(R.plurals.add_favorites_count, selectedIds.size, selectedIds.size),
        query = query,
        onQueryChange = { query = it },
        searchLabel = stringResource(R.string.search_contacts),
        onDismiss = onDismiss,
        actions = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text(stringResource(CoreUiR.string.cancel))
                }
                Button(
                    onClick = {
                        onAddFavorites(selectedIds.toList())
                        onDismiss()
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(CoreUiR.string.apply))
                }
            }
        },
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (filtered.isEmpty()) {
                Text(
                    text = stringResource(if (contacts.isEmpty()) CoreUiR.string.contacts_empty else CoreUiR.string.no_contacts_found),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    items(filtered, key = { it.id }) { contact ->
                        val selected = contact.id in selectedIds
                        SelectionDialogRow(
                            label = contact.name,
                            supportingText = contact.phones.firstOrNull()?.number,
                            selected = selected,
                            multiple = true,
                            onClick = {
                                if (selected == contact.isFavorite) {
                                    changes[contact.id] = !selected
                                } else {
                                    changes.remove(contact.id)
                                }
                            },
                            leadingContent = { FavoritePickerAvatar(contact, loadContactPhoto) },
                        )
                    }
                }
                if (filter.isEmpty() && contacts.size > 10) {
                    FastScroller(
                        listState = listState,
                        sections = sections,
                        modifier = Modifier.align(Alignment.CenterEnd).padding(end = 4.dp),
                        accentColor = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun FavoritePickerAvatar(contact: Contact, loadContactPhoto: suspend (Uri) -> Bitmap?) {
    val uri = contact.photoUri
    val bitmap by produceState<Bitmap?>(null, uri) {
        value = uri?.let { loadContactPhoto(it) }
    }
    Box(
        modifier = Modifier.fillMaxSize().clip(CircleShape).background(ContactDisplay.getRandomColor(contact.name))
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        val photo = bitmap
        if (photo == null) {
            ContactAvatarText(
                text = contact.avatarLabel(),
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
        } else {
            Image(photo.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
}

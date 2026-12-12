package com.bookverse.contacts.ui.screens.settings

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.feature.settings.R
import com.bookverse.contacts.ui.components.AppCard
import com.bookverse.contacts.ui.components.AppCardDefaults
import com.bookverse.contacts.ui.components.ContactAvatarText
import com.bookverse.contacts.ui.components.IconTileSize
import com.bookverse.contacts.ui.components.ListRow
import com.bookverse.contacts.ui.components.SearchFieldSurface
import com.bookverse.contacts.utils.contactAvatarLabel
import com.bookverse.contacts.core.ui.R as CoreUiR
import com.bookverse.contacts.ui.components.StateViewSize
import com.bookverse.contacts.ui.components.EmptyState

internal fun filterSpeedDialContacts(
    contacts: List<Contact>,
    query: String,
): List<Contact> {
    val matchingContacts = if (query.isEmpty()) {
        contacts
    } else {
        contacts.filter { contact -> contact.name.contains(query, ignoreCase = true) }
    }
    return matchingContacts.sortedBy { contact -> contact.name }
}

internal fun resolveSpeedDialContact(
    contacts: List<Contact>,
    contactId: String?,
): Contact? = contactId?.let { id -> contacts.firstOrNull { contact -> contact.id == id } }
@Composable
internal fun SpeedDialConfigSheet(
    onDismiss: () -> Unit,
    contacts: List<Contact>,
    speedDialContacts: Map<Int, String>,
    onAssignmentChanged: (Int, String?) -> Unit,
    loadContactPhoto: suspend (Uri) -> Bitmap?,
) {
    var selectedNumber by remember { mutableStateOf<Int?>(null) }
    val pickerNumber = selectedNumber

    SettingsSheetScaffold(
        title = stringResource(
            if (pickerNumber == null) {
                R.string.speed_dial_configure
            } else {
                R.string.speed_dial_assign_contact
            },
        ),
        subtitle = if (pickerNumber == null) stringResource(R.string.speed_dial_description) else null,
        onDismiss = onDismiss,
        confirmDismiss = {
            if (selectedNumber == null) {
                true
            } else {
                selectedNumber = null
                false
            }
        },
    ) {
        if (pickerNumber == null) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(10) { number ->
                    val isVoicemail = number == 1
                    val assignedContact = resolveSpeedDialContact(
                        contacts = contacts,
                        contactId = speedDialContacts[number],
                    )
                    SpeedDialNumberItem(
                        number = number,
                        assignedContact = assignedContact,
                        isDisabled = isVoicemail,
                        onClick = {
                            if (!isVoicemail) selectedNumber = number
                        },
                        onRemove = {
                            if (!isVoicemail) onAssignmentChanged(number, null)
                        },
                    )
                }
            }
        } else {
            ContactPickerContent(
                contacts = contacts,
                loadContactPhoto = loadContactPhoto,
                onContactSelected = { contact ->
                    onAssignmentChanged(pickerNumber, contact.id)
                    selectedNumber = null
                },
            )
        }
    }
}
@Composable
private fun SpeedDialNumberItem(
    number: Int,
    assignedContact: Contact?,
    isDisabled: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val assigned = !isDisabled && assignedContact != null
    AppCard(contentPadding = PaddingValues(0.dp)) {
        ListRow(
            title = when {
                isDisabled -> stringResource(CoreUiR.string.voicemail)
                assignedContact != null -> assignedContact.name
                else -> stringResource(R.string.speed_dial_not_assigned)
            },
            supportingText = when {
                isDisabled -> stringResource(R.string.speed_dial_voicemail_reserved)
                else -> assignedContact?.phones?.firstOrNull()?.number
            },
            onClick = onClick,
            enabled = !isDisabled,
            titleMaxLines = 1,
            supportingMaxLines = 1,
            leading = {
                Box(
                    modifier = Modifier
                        .size(IconTileSize.Medium.container)
                        .clip(CircleShape)
                        .background(if (assigned) colors.primaryContainer else colors.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = number.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            isDisabled -> colors.onSurface.copy(alpha = 0.38f)
                            assigned -> colors.onPrimaryContainer
                            else -> colors.onSurface
                        },
                    )
                }
            },
            trailing = if (assigned) {
                {
                    IconButton(onClick = onRemove) {
                        Icon(
                            imageVector = Icons.Default.Block,
                            contentDescription = stringResource(R.string.speed_dial_remove_contact),
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            } else {
                null
            },
        )
    }
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.ContactPickerContent(
    contacts: List<Contact>,
    loadContactPhoto: suspend (Uri) -> Bitmap?,
    onContactSelected: (Contact) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    var searchQuery by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    val filteredContacts = remember(contacts, searchQuery) {
        filterSpeedDialContacts(contacts, searchQuery)
    }

    SearchFieldSurface(
        legacyColor = MaterialTheme.colorScheme.surface,
        allowBackdrop = false,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
    ) {
        BasicTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            singleLine = true,
            textStyle = LocalTextStyle.current.copy(
                color = colors.onSurface,
                fontSize = 16.sp,
            ),
            cursorBrush = SolidColor(colors.primary),
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Sentences,
            ),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { innerTextField ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.PersonSearch,
                        contentDescription = stringResource(CoreUiR.string.search),
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = stringResource(CoreUiR.string.search),
                                color = colors.onSurfaceVariant,
                                fontSize = 16.sp,
                            )
                        }
                        innerTextField()
                    }
                }
            },
        )
    }

    Spacer(modifier = Modifier.height(14.dp))

    if (filteredContacts.isEmpty()) {
        EmptyState(
            title = stringResource(CoreUiR.string.no_contacts_found),
            size = StateViewSize.Inline,
        )
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f, fill = false),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(
                items = filteredContacts,
                key = Contact::id,
            ) { contact ->
                ContactPickerItem(
                    contact = contact,
                    loadContactPhoto = loadContactPhoto,
                    onClick = { onContactSelected(contact) },
                )
            }
        }
    }
}
@Composable
private fun ContactPickerItem(
    contact: Contact,
    loadContactPhoto: suspend (Uri) -> Bitmap?,
    onClick: () -> Unit,
) {
    val photoUri = contact.photoUri
    val photoBitmap by produceState<Bitmap?>(initialValue = null, key1 = photoUri) {
        value = photoUri?.let { loadContactPhoto(it) }
    }

    ListRow(
        title = contact.name,
        supportingText = contact.phones.firstOrNull()?.number,
        onClick = onClick,
        titleMaxLines = 1,
        supportingMaxLines = 1,
        modifier = Modifier.clip(AppCardDefaults.InnerShape),
        leading = {
            val avatarBitmap = photoBitmap
            if (avatarBitmap != null) {
                Image(
                    bitmap = avatarBitmap.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier
                        .size(IconTileSize.Medium.container)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop,
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(IconTileSize.Medium.container)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    contentAlignment = Alignment.Center,
                ) {
                    ContactAvatarText(
                        text = contact.name.contactAvatarLabel(emptyLabel = "?"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        },
    )
}

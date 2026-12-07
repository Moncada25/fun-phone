package com.bookverse.contacts.ui.screens.dialer

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.PersonAddAlt1
import androidx.compose.material.icons.outlined.Whatsapp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.contentColorFor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.core.ui.R as CoreUiR
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.feature.dialer.R
import com.bookverse.contacts.ui.components.AppCard
import com.bookverse.contacts.ui.components.EmptyState
import com.bookverse.contacts.ui.components.GroupedCard
import com.bookverse.contacts.ui.components.IconTileSize
import com.bookverse.contacts.ui.components.ListRow
import com.bookverse.contacts.ui.components.NumberKeypad
import com.bookverse.contacts.ui.components.SectionHeader
import com.bookverse.contacts.ui.components.StateViewSize
import com.bookverse.contacts.ui.theme.AccentBarStyle
import com.bookverse.contacts.ui.theme.CallAcceptColor
import com.bookverse.contacts.ui.theme.chromePolicy
import com.bookverse.contacts.utils.ContactDisplay

@Composable
internal fun DialerScreenLayout(
    modifier: Modifier = Modifier,
    accentColor: Color,
    accentBarStyle: AccentBarStyle,
    fontType: String,
    dtmfTonesEnabled: String,
    vibrationDuration: Int,
    vibrationPattern: String,
    phoneFieldValue: TextFieldValue,
    dialedNumber: String,
    suggestionEntries: List<DialerSuggestionEntry>,
    filteredContacts: List<DialerContactSearchIndex>,
    unknownTitle: String,
    onValueChange: (TextFieldValue) -> Unit,
    registerEditText: (DialerEditText) -> Unit,
    onContactCall: (String) -> Unit,
    onAddContact: () -> Unit,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onDelete: () -> Unit,
    onLongDelete: () -> Unit,
    onDigit: (String) -> Unit,
    onOneLongPress: () -> Unit,
    onNumberLongPress: (Int) -> Unit,
    loadContactPhoto: suspend (Uri) -> Bitmap?,
    numberContext: DialerNumberContext = DialerNumberContext(),
    onCountryClick: (() -> Unit)? = null,
    onMatchedContactClick: (() -> Unit)? = null,
) {
    BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.BottomCenter,
    ) {
        val compactHeight = maxHeight < 680.dp
        val availableHeight = maxHeight
        val fontScale = LocalDensity.current.fontScale
        val keypadSpacing = if (compactHeight) 4.dp else 8.dp
        val compactButtonSize = if (compactHeight && fontScale < 1.5f) 52.dp else null

        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            DialerResultsArea(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                dialedNumber = dialedNumber,
                suggestionEntries = suggestionEntries,
                filteredContacts = filteredContacts,
                unknownTitle = unknownTitle,
                loadContactPhoto = loadContactPhoto,
                onContactCall = onContactCall,
                onAddContact = onAddContact,
            )

            DialerControlPanel(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = availableHeight),
                accentColor = accentColor,
                accentBarStyle = accentBarStyle,
                fontType = fontType,
                dtmfTonesEnabled = dtmfTonesEnabled,
                vibrationDuration = vibrationDuration,
                vibrationPattern = vibrationPattern,
                phoneFieldValue = phoneFieldValue,
                dialedNumber = dialedNumber,
                numberContext = numberContext,
                onCountryClick = onCountryClick,
                onMatchedContactClick = onMatchedContactClick,
                onValueChange = onValueChange,
                registerEditText = registerEditText,
                onAddContact = onAddContact,
                onCall = onCall,
                onWhatsApp = onWhatsApp,
                onDelete = onDelete,
                onLongDelete = onLongDelete,
                onDigit = onDigit,
                onOneLongPress = onOneLongPress,
                onNumberLongPress = onNumberLongPress,
                keypadButtonSize = compactButtonSize,
                keypadSpacing = keypadSpacing,
            )
        }
    }
}

@Composable
internal fun DialerResultsArea(
    modifier: Modifier,
    contentPadding: PaddingValues = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
    modern: Boolean = false,
    dialedNumber: String,
    suggestionEntries: List<DialerSuggestionEntry>,
    filteredContacts: List<DialerContactSearchIndex>,
    unknownTitle: String,
    loadContactPhoto: suspend (Uri) -> Bitmap?,
    onContactCall: (String) -> Unit,
    onAddContact: () -> Unit,
) {
    val showAddContactCta = dialedNumber.isNotBlank() && dialedNumber.none { it == '*' || it == '#' }

    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(if (modern) 2.dp else 8.dp),
    ) {
        if (dialedNumber.isEmpty()) {
            item(key = "dialer_suggestions_title") {
                SectionHeader(text = stringResource(R.string.dialer_suggestions_title))
            }

            if (suggestionEntries.isEmpty()) {
                item(key = "dialer_no_recent_operations") {
                    DialerEmptySuggestions()
                }
            } else {
                item(key = "dialer_suggestions") {
                    GroupedCard(
                        items = suggestionEntries.map { entry ->
                            @Composable {
                                key(entry.key) {
                                    DialerContactRow(
                                        contact = entry.contact,
                                        number = entry.number,
                                        unknownTitle = unknownTitle,
                                        loadContactPhoto = loadContactPhoto,
                                        onCall = { onContactCall(entry.number) },
                                    )
                                }
                            }
                        },
                    )
                }
            }
        } else if (filteredContacts.isEmpty()) {
            if (showAddContactCta) {
                item(key = "dialer_add_contact") {
                    DialerAddContactCard(
                        number = dialedNumber,
                        onClick = onAddContact,
                    )
                }
            }
        } else {
            item(key = "dialer_contacts_title") {
                SectionHeader(text = stringResource(R.string.dialer_contacts_title))
            }

            item(key = "dialer_contacts") {
                GroupedCard(
                    items = filteredContacts.map { entry ->
                        @Composable {
                            key(entry.contact.id) {
                                DialerContactRow(
                                    contact = entry.contact,
                                    number = entry.primaryPhone,
                                    unknownTitle = unknownTitle,
                                    highlightQuery = dialedNumber,
                                    loadContactPhoto = loadContactPhoto,
                                    onCall = {
                                        if (entry.primaryPhone.isNotEmpty()) {
                                            onContactCall(entry.primaryPhone)
                                        }
                                    },
                                )
                            }
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun DialerControlPanel(
    modifier: Modifier,
    accentColor: Color,
    accentBarStyle: AccentBarStyle,
    fontType: String,
    dtmfTonesEnabled: String,
    vibrationDuration: Int,
    vibrationPattern: String,
    phoneFieldValue: TextFieldValue,
    dialedNumber: String,
    numberContext: DialerNumberContext,
    onCountryClick: (() -> Unit)?,
    onMatchedContactClick: (() -> Unit)?,
    onValueChange: (TextFieldValue) -> Unit,
    registerEditText: (DialerEditText) -> Unit,
    onAddContact: () -> Unit,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onDelete: () -> Unit,
    onLongDelete: () -> Unit,
    onDigit: (String) -> Unit,
    onOneLongPress: () -> Unit,
    onNumberLongPress: (Int) -> Unit,
    keypadButtonSize: androidx.compose.ui.unit.Dp?,
    keypadSpacing: androidx.compose.ui.unit.Dp,
) {
    val colorScheme = MaterialTheme.colorScheme
    var expanded by rememberSaveable { mutableStateOf(true) }
    val isMinimal = accentBarStyle.chromePolicy.neutralControls
    val density = LocalDensity.current
    val dialerTextSize = if (keypadButtonSize != null) {
        MaterialTheme.typography.headlineLarge.fontSize
    } else {
        MaterialTheme.typography.displaySmall.fontSize * 0.8f
    }
    val panelShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    val panelBorder = BorderStroke(1.dp, colorScheme.outline.copy(alpha = 0.18f))

    Surface(
        modifier = modifier,
        shape = panelShape,
        color = colorScheme.surface,
        contentColor = colorScheme.onSurface,
        tonalElevation = if (isMinimal) 0.dp else 2.dp,
        border = panelBorder,
    ) {
        Column(
            modifier = Modifier
                .dialerPanelScroll(expanded) { expanded = it }
                .padding(
                    start = if (keypadButtonSize != null) 12.dp else 20.dp,
                    end = if (keypadButtonSize != null) 12.dp else 20.dp,
                    top = if (keypadButtonSize != null) 12.dp else 18.dp,
                    bottom = if (keypadButtonSize != null) 16.dp else 24.dp,
                ),
            verticalArrangement = Arrangement.spacedBy(if (keypadButtonSize != null) 10.dp else 16.dp),
        ) {
            if (!numberContext.isEmpty || onCountryClick != null) {
                DialerNumberContextRow(
                    context = numberContext,
                    modifier = Modifier.fillMaxWidth(),
                    onCountryClick = onCountryClick,
                    onContactClick = onMatchedContactClick,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val canAddContact = dialedNumber.isNotEmpty()
                IconButton(
                    onClick = onAddContact,
                    enabled = canAddContact,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PersonAddAlt1,
                        contentDescription = stringResource(R.string.add_contact),
                        tint = if (canAddContact) {
                            accentColor
                        } else {
                            colorScheme.onSurface.copy(alpha = 0.38f)
                        },
                        modifier = Modifier.size(26.dp),
                    )
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = colorScheme.onSurface.copy(alpha = 0.05f),
                    contentColor = colorScheme.onSurface,
                    tonalElevation = 0.dp
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        DialerNumberEditor(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .focusable(true),
                            value = phoneFieldValue,
                            onValueChange = onValueChange,
                            registerEditText = registerEditText,
                            textColor = colorScheme.onSurface.toArgb(),
                            textSizePx = with(density) { dialerTextSize.toPx() },
                            cursorColor = accentColor.toArgb(),
                            selectionBackgroundColor = accentColor.copy(alpha = 0.4f).toArgb(),
                        )
                    }
                }

                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    DialerDeleteButton(
                        enabled = canAddContact,
                        tint = accentColor,
                        onClick = onDelete,
                        onLongClick = onLongDelete,
                    )
                }
            }

            CollapsibleDialerKeypad(expanded) {
                NumberKeypad(
                    modifier = Modifier.fillMaxWidth(),
                    onKeyPressed = onDigit,
                    onOneLongPress = onOneLongPress,
                    onNumberLongPress = onNumberLongPress,
                    vibrationDuration = vibrationDuration,
                    vibrationPattern = vibrationPattern,
                    accentColor = accentColor,
                    fontType = fontType,
                    accentBarStyle = accentBarStyle,
                    dtmfTonesEnabled = dtmfTonesEnabled,
                    buttonSize = keypadButtonSize,
                    keySpacing = keypadSpacing,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DialerActionButton(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.Whatsapp,
                    label = stringResource(CoreUiR.string.recent_type_whatsapp),
                    iconContentDescription = stringResource(CoreUiR.string.whatsapp_action),
                    containerColor = if (isMinimal) {
                        colorScheme.surface
                    } else {
                        accentColor.copy(alpha = 0.14f)
                    },
                    contentColor = colorScheme.onSurface,
                    onClick = onWhatsApp,
                )
                DialerActionButton(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.Call,
                    label = stringResource(CoreUiR.string.call),
                    containerColor = CallAcceptColor,
                    contentColor = contentColorFor(CallAcceptColor),
                    onClick = onCall,
                )
            }
        }
    }
}

@Composable
private fun DialerActionButton(
    modifier: Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    iconContentDescription: String = label,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 52.dp)
            .semantics { role = Role.Button },
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = iconContentDescription,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun DialerEmptySuggestions() {
    AppCard {
        EmptyState(
            title = stringResource(R.string.no_recent_operations),
            size = StateViewSize.Inline,
        )
    }
}

@Composable
private fun DialerAddContactCard(
    number: String,
    onClick: () -> Unit,
) {
    AppCard(
        modifier = Modifier.semantics { role = Role.Button },
        onClick = onClick,
        contentPadding = PaddingValues(0.dp),
    ) {
        ListRow(
            title = stringResource(R.string.add_contact),
            supportingText = number,
            leadingIcon = Icons.Outlined.PersonAddAlt1,
        )
    }
}

@Composable
private fun DialerContactRow(
    contact: Contact,
    number: String,
    unknownTitle: String,
    loadContactPhoto: suspend (Uri) -> Bitmap?,
    onCall: () -> Unit,
    highlightQuery: String? = null,
) {
    val highlightColor = MaterialTheme.colorScheme.primary
    ListRow(
        title = contact.name.ifBlank { unknownTitle },
        supportingText = number,
        supportingAnnotatedText = highlightQuery?.takeIf { it.isNotEmpty() }?.let {
            ContactDisplay.highlightText(number, it, highlightColor)
        },
        leading = {
            ContactAvatar(
                contact = contact,
                loadContactPhoto = loadContactPhoto,
                modifier = Modifier.size(IconTileSize.Medium.container),
            )
        },
        trailing = if (number.isNotBlank()) {
            {
                IconButton(
                    onClick = onCall,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Call,
                        contentDescription = stringResource(CoreUiR.string.call),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        } else {
            null
        },
    )
}

@Composable
private fun ContactAvatar(
    contact: Contact,
    loadContactPhoto: suspend (Uri) -> Bitmap?,
    modifier: Modifier = Modifier,
) {
    val placeholderColor = remember(contact.id, contact.name) {
        ContactDisplay.getRandomColor(contact.name)
    }
    val photoUri = contact.photoUri
    if (photoUri != null) {
        val photoState by produceState<Bitmap?>(initialValue = null, key1 = photoUri) {
            value = loadContactPhoto(photoUri)
        }
        if (photoState != null) {
            Image(
                bitmap = photoState!!.asImageBitmap(),
                contentDescription = stringResource(
                    CoreUiR.string.contact_photo_description,
                    contact.name,
                ),
                modifier = modifier.clip(CircleShape),
                contentScale = ContentScale.Crop,
            )
            return
        }
    }

    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(placeholderColor),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Default.Person,
            contentDescription = stringResource(
                R.string.contact_avatar_placeholder,
                contact.name,
            ),
            modifier = Modifier.size(22.dp),
            tint = contentColorFor(placeholderColor),
        )
    }
}

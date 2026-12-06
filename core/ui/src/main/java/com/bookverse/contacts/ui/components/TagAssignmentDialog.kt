package com.bookverse.contacts.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.bookverse.contacts.core.ui.R
import com.bookverse.contacts.data.model.ContactTag
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Tags

@Composable
fun TagAssignmentDialog(
    allTags: List<ContactTag>,
    assignedTagIds: Set<Long>,
    onApply: (Set<Long>) -> Unit,
    onCreateTag: (name: String, colorHex: String) -> Unit,
    onDismiss: () -> Unit,
    appSettingsViewModel: AppSettingsViewModel,
) {
    var localSelectedIds by remember { mutableStateOf(assignedTagIds) }
    var searchQuery by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }

    val filteredTags by remember(allTags, searchQuery) {
        derivedStateOf {
            if (searchQuery.isEmpty()) {
                allTags
            } else {
                allTags.filter { it.name.contains(searchQuery, ignoreCase = true) }
            }
        }
    }

    ButtonSheetScaffold(
        title = pluralStringResource(
            R.plurals.tags_selected_count,
            localSelectedIds.size,
            localSelectedIds.size,
        ),
        onDismiss = onDismiss,
    ) {
        TextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = null,
            placeholder = stringResource(R.string.search_tags),
            modifier = Modifier.fillMaxWidth(),
            leadingIcon = {
                Icon(
                    imageVector = Lucide.Tags,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
            },
        )
        Spacer(modifier = Modifier.height(16.dp))
        val emptyMessage = when {
            allTags.isEmpty() -> stringResource(R.string.no_tags_available)
            filteredTags.isEmpty() -> stringResource(R.string.no_tags_found)
            else -> null
        }
        if (emptyMessage != null) {
            Text(
                text = emptyMessage,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(
                    items = filteredTags,
                    key = { it.id },
                ) { tag ->
                    TagAssignmentItem(
                        tag = tag,
                        isSelected = tag.id in localSelectedIds,
                        onToggle = {
                            localSelectedIds = if (tag.id in localSelectedIds) {
                                localSelectedIds - tag.id
                            } else {
                                localSelectedIds + tag.id
                            }
                        },
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
        AppActionRow {
            AppButton(
                text = stringResource(R.string.action_create_short),
                onClick = { showCreateDialog = true },
                modifier = Modifier.weight(1f),
                variant = AppButtonVariant.Secondary,
            )
            AppButton(
                text = stringResource(R.string.apply),
                onClick = {
                    onApply(localSelectedIds)
                    onDismiss()
                },
                modifier = Modifier.weight(1f),
            )
        }
    }

    if (showCreateDialog) {
        TagFormDialog(
            tag = null,
            appSettingsViewModel = appSettingsViewModel,
            onDismiss = { showCreateDialog = false },
            onSave = { name, colorHex ->
                onCreateTag(name, colorHex)
                showCreateDialog = false
            },
        )
    }
}

@Composable
private fun TagAssignmentItem(
    tag: ContactTag,
    isSelected: Boolean,
    onToggle: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val tagColor = try {
        Color(tag.colorHex.toColorInt())
    } catch (_: IllegalArgumentException) {
        colors.onSurfaceVariant
    }
    val contentColor = if (isSelected) colors.onPrimaryContainer else colors.onSurface

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(
                value = isSelected,
                role = Role.Checkbox,
                onValueChange = { onToggle() },
            ),
        shape = RoundedCornerShape(16.dp),
        color = if (isSelected) colors.primaryContainer else colors.surface,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(tagColor.copy(alpha = 0.2f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Lucide.Tags,
                    contentDescription = null,
                    tint = tagColor,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text = tag.name,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Checkbox(
                checked = isSelected,
                onCheckedChange = null,
            )
        }
    }
}

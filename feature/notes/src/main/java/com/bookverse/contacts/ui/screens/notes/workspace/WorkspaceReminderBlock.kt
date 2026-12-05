package com.bookverse.contacts.ui.screens.notes.workspace

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.data.notes.ReminderData
import com.bookverse.contacts.data.notes.repeats
import com.bookverse.contacts.feature.notes.R
import com.bookverse.contacts.ui.screens.notes.reminderRepeatLabel
import com.bookverse.contacts.ui.theme.AppChrome
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun WorkspaceReminderBlock(
    reminder: ReminderData,
    onEdit: () -> Unit,
    onOptions: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val formatter = remember { DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT) }
    val whenText = formatter.format(Instant.ofEpochMilli(reminder.date).atZone(ZoneId.systemDefault()))
    val detail = if (reminder.repeats) "$whenText · ${reminderRepeatLabel(reminder)}" else whenText
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppChrome.groupCorner))
            .background(scheme.surfaceContainer)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.workspace_reminder_edit),
                onClick = onEdit,
            )
            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(40.dp).background(scheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Default.Notifications,
                contentDescription = null,
                tint = scheme.onPrimaryContainer,
                modifier = Modifier.size(22.dp),
            )
        }
        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                text = reminder.message,
                style = MaterialTheme.typography.bodyLarge,
                color = scheme.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
        }
        WorkspaceBlockOptionsButton(onClick = onOptions)
    }
}

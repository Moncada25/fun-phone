package com.bookverse.contacts.ui.screens.tools

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bookverse.contacts.domain.holidays.ReminderAgendaEntry
import com.bookverse.contacts.feature.tools.R
import com.bookverse.contacts.settings.LocaleController

@Composable
internal fun AgendaReminderRow(
    reminder: ReminderAgendaEntry,
    accentColor: Color,
    onClick: () -> Unit,
) {
    val locale = LocaleController.effectiveLocale(LocalContext.current)
    val title = if (reminder.isLocked) {
        stringResource(R.string.holidays_locked_reminder)
    } else {
        reminder.title.ifBlank { stringResource(R.string.holidays_reminder_badge) }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = if (reminder.isLocked) Icons.Default.Lock else Icons.Default.NotificationsActive,
            contentDescription = null,
            tint = accentColor,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = HolidayDateFormatter.eventClockTime(reminder.occurrenceMillis, locale),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
        Text(
            text = stringResource(R.string.holidays_reminder_badge),
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
        )
    }
}

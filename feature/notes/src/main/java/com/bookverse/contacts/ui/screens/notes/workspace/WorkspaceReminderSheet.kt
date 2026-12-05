package com.bookverse.contacts.ui.screens.notes.workspace

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.bookverse.contacts.core.ui.R as CoreUiR
import com.bookverse.contacts.data.notes.ReminderData
import com.bookverse.contacts.data.notes.ReminderRepeat
import com.bookverse.contacts.feature.notes.R
import com.bookverse.contacts.service.NotificationService
import com.bookverse.contacts.ui.components.ButtonSheetScaffold
import com.bookverse.contacts.ui.components.DatePickerDialog
import com.bookverse.contacts.ui.components.MessageDialog
import com.bookverse.contacts.ui.components.TextField
import com.bookverse.contacts.ui.components.TimePickerDialog
import com.bookverse.contacts.ui.screens.notes.ReminderPermissionAction
import com.bookverse.contacts.ui.screens.notes.reminderRepeatLabel
import com.bookverse.contacts.ui.screens.notes.resolveReminderPermissionAction
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private const val DEFAULT_REMINDER_LEAD_MILLIS = 60L * 60L * 1000L
private val ADVANCE_OPTIONS = listOf(0, 5, 10, 15, 30, 60)

private enum class ReminderGateDialog { NOTIFICATION_PERMISSION, NOTIFICATION_SETTINGS, EXACT_ALARM, SILENT_CHANNEL }

@Composable
internal fun advanceLabel(minutes: Int): String = when (minutes) {
    0 -> stringResource(R.string.no_advance_notification)
    5 -> stringResource(R.string.advance_5_min)
    10 -> stringResource(R.string.advance_10_min)
    15 -> stringResource(R.string.advance_15_min)
    30 -> stringResource(R.string.advance_30_min)
    60 -> stringResource(R.string.advance_1_hour)
    else -> "$minutes ${stringResource(R.string.advance_notification_suffix)}"
}

@Composable
fun WorkspaceReminderSheet(
    initial: ReminderData?,
    onSave: (WorkspaceReminderDraft) -> Unit,
    onRemove: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val start = remember(initial) {
        workspaceReminderDraft(initial, System.currentTimeMillis() + DEFAULT_REMINDER_LEAD_MILLIS)
    }
    var message by rememberSaveable(initial?.id) { mutableStateOf(start.message) }
    var dateMillis by rememberSaveable(initial?.id) { mutableStateOf(start.dateMillis) }
    var repeat by rememberSaveable(initial?.id) { mutableStateOf(start.repeat) }
    var advanceMinutes by rememberSaveable(initial?.id) { mutableIntStateOf(start.advanceMinutes) }
    var error by remember { mutableStateOf<WorkspaceReminderError?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var gateDialog by remember { mutableStateOf<ReminderGateDialog?>(null) }
    var settingsResult by remember { mutableIntStateOf(0) }

    val draft = WorkspaceReminderDraft(message, dateMillis, repeat, advanceMinutes)
    val advanceOptions = remember(start.advanceMinutes) { (ADVANCE_OPTIONS + start.advanceMinutes).distinct().sorted() }

    fun channelIds(): List<String> = buildList {
        add(NotificationService.ALARM_CHANNEL_ID)
        if (advanceMinutes > 0) add(NotificationService.ADVANCE_CHANNEL_ID)
    }

    fun permissionAction(
        notificationGranted: Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED,
    ): ReminderPermissionAction {
        NotificationService.createNotificationChannels(context)
        return resolveReminderPermissionAction(
            requiresNotificationPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
            notificationPermissionGranted = notificationGranted,
            notificationChannelsEnabled = channelIds().all { NotificationService.isReminderChannelEnabled(context, it) },
            requiresExactAlarmPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
            exactAlarmPermissionGranted = NotificationService.canScheduleExactAlarms(context),
        )
    }

    fun apply(action: ReminderPermissionAction) {
        when (action) {
            ReminderPermissionAction.REQUEST_NOTIFICATION_PERMISSION ->
                gateDialog = ReminderGateDialog.NOTIFICATION_PERMISSION
            ReminderPermissionAction.OPEN_NOTIFICATION_SETTINGS ->
                gateDialog = ReminderGateDialog.NOTIFICATION_SETTINGS
            ReminderPermissionAction.REQUEST_EXACT_ALARM_PERMISSION ->
                gateDialog = ReminderGateDialog.EXACT_ALARM
            ReminderPermissionAction.SAVE ->
                if (channelIds().all { NotificationService.isReminderChannelAudible(context, it) }) {
                    onSave(draft)
                } else {
                    gateDialog = ReminderGateDialog.SILENT_CHANNEL
                }
        }
    }

    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { settingsResult++ }
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            gateDialog = null
            apply(permissionAction(notificationGranted = true))
        }
    }
    LaunchedEffect(settingsResult) {
        if (settingsResult > 0) apply(permissionAction())
    }

    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    val timeFormatter = remember { DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT) }
    val zoned = Instant.ofEpochMilli(dateMillis).atZone(ZoneId.systemDefault())

    ButtonSheetScaffold(
        title = stringResource(R.string.reminder),
        onDismiss = onDismiss,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).imePadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextField(
                value = message,
                onValueChange = {
                    message = it
                    error = null
                },
                label = stringResource(R.string.workspace_reminder_message_hint),
                modifier = Modifier.fillMaxWidth(),
                singleLine = false,
                isError = error == WorkspaceReminderError.EMPTY_MESSAGE,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    colors = neutralTonalColors(),
                ) {
                    Icon(Icons.Default.DateRange, contentDescription = stringResource(CoreUiR.string.select_date))
                    Spacer(Modifier.width(8.dp))
                    Text(dateFormatter.format(zoned), maxLines = 1)
                }
                FilledTonalButton(
                    onClick = { showTimePicker = true },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    colors = neutralTonalColors(),
                ) {
                    Icon(Icons.Default.AccessTime, contentDescription = stringResource(CoreUiR.string.select_time))
                    Spacer(Modifier.width(8.dp))
                    Text(timeFormatter.format(zoned), maxLines = 1)
                }
            }
            SectionLabel(stringResource(R.string.reminder_repeat))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ReminderRepeat.entries.forEach { option ->
                    FilterChip(
                        selected = repeat == option,
                        onClick = { repeat = option },
                        label = { Text(reminderRepeatLabel(option)) },
                        modifier = Modifier.heightIn(min = 48.dp).semantics { role = Role.RadioButton },
                    )
                }
            }
            SectionLabel(stringResource(R.string.advance_notifications))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                advanceOptions.forEach { option ->
                    FilterChip(
                        selected = advanceMinutes == option,
                        onClick = { advanceMinutes = option },
                        label = { Text(advanceLabel(option)) },
                        modifier = Modifier.heightIn(min = 48.dp).semantics { role = Role.RadioButton },
                    )
                }
            }
            error?.let { current ->
                Text(
                    text = stringResource(
                        when (current) {
                            WorkspaceReminderError.EMPTY_MESSAGE -> R.string.workspace_reminder_empty_message
                            WorkspaceReminderError.DATE_IN_PAST -> R.string.reminder_validation_past_date_message
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (onRemove != null) {
                    TextButton(
                        onClick = onRemove,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Text(stringResource(R.string.workspace_reminder_remove))
                    }
                }
                Button(
                    onClick = {
                        error = draft.validate(System.currentTimeMillis())
                        if (error == null) apply(permissionAction())
                    },
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text(stringResource(CoreUiR.string.save))
                }
            }
        }
    }

    if (showDatePicker) {
        DatePickerDialog(
            selectedDate = dateMillis,
            onDateSelected = {
                dateMillis = it
                error = null
            },
            onDismiss = { showDatePicker = false },
        )
    }
    if (showTimePicker) {
        TimePickerDialog(
            selectedDate = dateMillis,
            onTimeSelected = {
                dateMillis = it
                error = null
            },
            onDismiss = { showTimePicker = false },
        )
    }

    when (gateDialog) {
        ReminderGateDialog.NOTIFICATION_PERMISSION -> MessageDialog(
            title = stringResource(R.string.reminder_notification_permission_title),
            message1 = stringResource(R.string.reminder_notification_permission_message),
            buttonText = stringResource(CoreUiR.string.grant_permission),
            onButtonClick = {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            },
            onDismiss = { gateDialog = null },
        )
        ReminderGateDialog.NOTIFICATION_SETTINGS -> MessageDialog(
            title = stringResource(R.string.reminder_notification_settings_title),
            message1 = stringResource(R.string.reminder_notification_settings_message),
            buttonText = stringResource(CoreUiR.string.open_settings),
            onButtonClick = {
                gateDialog = null
                settingsLauncher.launch(NotificationService.createNotificationSettingsIntent(context))
            },
            onDismiss = { gateDialog = null },
        )
        ReminderGateDialog.EXACT_ALARM -> MessageDialog(
            title = stringResource(R.string.reminder_exact_alarm_permission_title),
            message1 = stringResource(R.string.reminder_exact_alarm_permission_message),
            buttonText = stringResource(CoreUiR.string.action_continue),
            onButtonClick = {
                gateDialog = null
                NotificationService.createAlarmPermissionIntent(context)?.let(settingsLauncher::launch)
            },
            secondaryButtonText = stringResource(R.string.reminder_save_without_alarm),
            onSecondaryButtonClick = {
                gateDialog = null
                onSave(draft)
            },
            onDismiss = { gateDialog = null },
        )
        ReminderGateDialog.SILENT_CHANNEL -> MessageDialog(
            title = stringResource(R.string.reminder_silent_channel_title),
            message1 = stringResource(R.string.reminder_silent_channel_message),
            buttonText = stringResource(CoreUiR.string.save),
            onButtonClick = {
                gateDialog = null
                onSave(draft)
            },
            secondaryButtonText = stringResource(CoreUiR.string.open_settings),
            onSecondaryButtonClick = {
                gateDialog = null
                settingsLauncher.launch(NotificationService.createNotificationSettingsIntent(context))
            },
            onDismiss = { gateDialog = null },
        )
        null -> Unit
    }
}

@Composable
private fun neutralTonalColors() = ButtonDefaults.filledTonalButtonColors(
    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
    contentColor = MaterialTheme.colorScheme.onSurface,
)

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

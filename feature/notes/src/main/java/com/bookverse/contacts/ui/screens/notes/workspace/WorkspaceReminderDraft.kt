package com.bookverse.contacts.ui.screens.notes.workspace

import androidx.compose.runtime.Immutable
import com.bookverse.contacts.data.notes.ReminderData
import com.bookverse.contacts.data.notes.ReminderRepeat
import com.bookverse.contacts.data.notes.ReminderType
import com.bookverse.contacts.data.notes.effectiveRepeat

@Immutable
data class WorkspaceReminderDraft(
    val message: String,
    val dateMillis: Long,
    val repeat: ReminderRepeat,
    val advanceMinutes: Int,
)

enum class WorkspaceReminderError { EMPTY_MESSAGE, DATE_IN_PAST }

fun workspaceReminderDraft(existing: ReminderData?, defaultDateMillis: Long): WorkspaceReminderDraft =
    if (existing == null) {
        WorkspaceReminderDraft("", defaultDateMillis, ReminderRepeat.NONE, 0)
    } else {
        WorkspaceReminderDraft(
            message = existing.message,
            dateMillis = existing.date,
            repeat = existing.effectiveRepeat,
            advanceMinutes = existing.advanceNotificationMinutes,
        )
    }

fun WorkspaceReminderDraft.validate(now: Long): WorkspaceReminderError? = when {
    message.isBlank() -> WorkspaceReminderError.EMPTY_MESSAGE
    dateMillis <= now && repeat == ReminderRepeat.NONE -> WorkspaceReminderError.DATE_IN_PAST
    else -> null
}

fun WorkspaceReminderDraft.toReminderData(
    noteId: Long,
    now: Long,
    existing: ReminderData? = null,
): ReminderData = ReminderData(
    id = existing?.id ?: 0,
    noteId = noteId,
    date = dateMillis,
    interval = 0,
    message = message.trim(),
    creationDate = existing?.creationDate ?: now,
    type = ReminderType.SINGLE_EVENT,
    advanceNotificationMinutes = advanceMinutes.coerceAtLeast(0),
    repeatMode = repeat,
)

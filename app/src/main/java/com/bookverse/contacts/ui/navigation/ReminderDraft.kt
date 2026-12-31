package com.bookverse.contacts.ui.navigation

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver

@Immutable
data class ReminderDraft(val title: String, val message: String, val date: Long)

internal val ReminderDraftSaver: Saver<ReminderDraft?, Any> = listSaver(
    save = { draft -> if (draft == null) emptyList() else listOf(draft.title, draft.message, draft.date) },
    restore = { saved ->
        saved.takeIf { it.isNotEmpty() }?.let { (title, message, date) ->
            ReminderDraft(title as String, message as String, date as Long)
        }
    },
)

package com.bookverse.contacts.ui.navigation

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import com.bookverse.contacts.domain.notes.SharedNoteDraft

internal val SharedNoteSaver: Saver<SharedNoteDraft?, Any> = listSaver(
    save = { draft ->
        if (draft == null) emptyList() else listOf(draft.id, draft.subject, draft.text, draft.shortened)
    },
    restore = { saved ->
        saved.takeIf { it.isNotEmpty() }?.let { (id, subject, text, shortened) ->
            SharedNoteDraft(id as String, subject as String, text as String, shortened as Boolean)
        }
    },
)

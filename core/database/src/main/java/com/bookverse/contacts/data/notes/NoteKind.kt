package com.bookverse.contacts.data.notes

enum class NoteKind {
    TEXT,
    CHECKLIST,
    REMINDER,
    RECORDING,
    WORKSPACE,
}

val Note.kind: NoteKind
    get() = when {
        isWorkspace -> NoteKind.WORKSPACE
        isReminder -> NoteKind.REMINDER
        isRecording -> NoteKind.RECORDING
        isChecklist -> NoteKind.CHECKLIST
        else -> NoteKind.TEXT
    }

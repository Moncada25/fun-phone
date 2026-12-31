package com.bookverse.contacts.ui.screens.notes

class NoteEditorHandle {
    private var saveChanges: (() -> Unit)? = null

    fun saveOpenNote() {
        saveChanges?.invoke()
    }

    internal fun attach(save: () -> Unit) {
        saveChanges = save
    }

    internal fun detach(save: () -> Unit) {
        if (saveChanges === save) saveChanges = null
    }
}

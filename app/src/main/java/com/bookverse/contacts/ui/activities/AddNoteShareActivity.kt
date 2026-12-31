package com.bookverse.contacts.ui.activities

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.bookverse.contacts.domain.notes.PendingSharedNote
import com.bookverse.contacts.domain.notes.SharedNotePolicy
import com.bookverse.contacts.ui.navigation.DynamicShortcuts
import com.bookverse.contacts.ui.navigation.HomeShortcutDestination
import java.util.UUID

class AddNoteShareActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val draft = SharedNotePolicy.draft(
            id = UUID.randomUUID().toString(),
            action = intent?.action,
            mimeType = intent?.type,
            subject = intent?.getCharSequenceExtra(Intent.EXTRA_SUBJECT)?.toString(),
            text = intent?.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString(),
        )
        if (draft != null) {
            PendingSharedNote.offer(draft)
            startActivity(DynamicShortcuts.launchIntent(this, HomeShortcutDestination.SHARED_NOTE))
        }
        finish()
    }
}

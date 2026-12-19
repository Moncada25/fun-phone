package com.bookverse.contacts.ui.activities

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.bookverse.contacts.domain.expenses.PendingSharedExpense
import com.bookverse.contacts.ui.navigation.DynamicShortcuts
import com.bookverse.contacts.ui.navigation.HomeShortcutDestination
import com.bookverse.contacts.ui.navigation.resolveSharedExpenseText

class AddExpenseShareActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = resolveSharedExpenseText(intent?.action, intent?.type, intent?.getStringExtra(Intent.EXTRA_TEXT))
        if (text != null) {
            PendingSharedExpense.offer(text)
            startActivity(DynamicShortcuts.launchIntent(this, HomeShortcutDestination.NEW_EXPENSE))
        }
        finish()
    }
}

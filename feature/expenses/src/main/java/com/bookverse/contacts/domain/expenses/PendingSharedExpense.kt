package com.bookverse.contacts.domain.expenses

import java.util.concurrent.atomic.AtomicReference

object PendingSharedExpense {
    private val text = AtomicReference<String?>(null)

    fun offer(value: String) {
        text.set(value)
    }

    fun take(): String? = text.getAndSet(null)
}

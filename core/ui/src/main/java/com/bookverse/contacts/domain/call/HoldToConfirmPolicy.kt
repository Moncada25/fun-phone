package com.bookverse.contacts.domain.call

object HoldToConfirmPolicy {
    const val HOLD_MS = 700L

    fun progressAt(elapsedMs: Long): Float = (elapsedMs.toFloat() / HOLD_MS).coerceIn(0f, 1f)
}

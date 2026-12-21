package com.bookverse.contacts.service

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.withTimeoutOrNull

internal suspend fun isBlockedWithinDeadline(
    scope: CoroutineScope,
    timeoutMillis: Long,
    lookup: suspend () -> Boolean,
): Boolean {
    val pending = scope.async {
        try {
            lookup()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            false
        }
    }
    return try {
        withTimeoutOrNull(timeoutMillis) { pending.await() } ?: false
    } finally {
        pending.cancel()
    }
}

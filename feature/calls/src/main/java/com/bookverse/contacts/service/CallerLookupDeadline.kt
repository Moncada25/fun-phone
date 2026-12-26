package com.bookverse.contacts.service

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.coroutineContext

internal suspend fun <T : Any> awaitCallerWithinDeadline(
    pending: Deferred<T?>,
    timeoutMillis: Long,
): T? = try {
    withTimeoutOrNull(timeoutMillis) { pending.await() }
} catch (cancellation: CancellationException) {
    coroutineContext.ensureActive()
    null
}

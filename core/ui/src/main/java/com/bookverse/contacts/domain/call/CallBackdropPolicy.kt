package com.bookverse.contacts.domain.call

object CallBackdropPolicy {
    fun <T> next(
        shown: ResolvedCallBackground<T>?,
        requested: ResolvedCallBackground<T>?,
        callerSettled: Boolean,
    ): ResolvedCallBackground<T>? = when {
        shown == null -> requested
        callerSettled && requested != null -> requested
        else -> shown
    }
}

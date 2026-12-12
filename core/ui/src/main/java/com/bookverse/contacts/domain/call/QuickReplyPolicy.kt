package com.bookverse.contacts.domain.call

import com.google.gson.Gson
import com.google.gson.JsonParser

object QuickReplyPolicy {
    const val MAX_REPLIES = 6

    fun normalize(replies: List<String>): List<String> =
        replies
            .mapNotNull(RejectMessagePolicy::sanitize)
            .distinctBy { it.lowercase() }
            .take(MAX_REPLIES)

    fun canAdd(replies: List<String>): Boolean = replies.size < MAX_REPLIES

    fun encode(replies: List<String>): String = Gson().toJson(normalize(replies))

    fun decode(stored: String?): List<String>? {
        if (stored.isNullOrBlank()) return null
        return runCatching {
            JsonParser.parseString(stored).asJsonArray
                .mapNotNull { element ->
                    element.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isString }?.asString
                }
        }.getOrNull()?.let(::normalize)
    }
}

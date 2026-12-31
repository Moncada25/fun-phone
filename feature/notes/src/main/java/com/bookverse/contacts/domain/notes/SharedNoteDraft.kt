package com.bookverse.contacts.domain.notes

import androidx.compose.runtime.Immutable
import java.util.concurrent.atomic.AtomicReference

@Immutable
data class SharedNoteDraft(
    val id: String,
    val subject: String,
    val text: String,
    val shortened: Boolean = false,
) {
    val body: String
        get() = when {
            subject.isEmpty() -> text
            text.isEmpty() -> subject
            text.lineSequence().first().trim() == subject -> text
            else -> "$subject\n\n$text"
        }
}

object SharedNotePolicy {
    const val TEXT_LIMIT = 20_000
    const val SUBJECT_LIMIT = 100
    private const val ACTION_SEND = "android.intent.action.SEND"
    private const val PLAIN_TEXT = "text/plain"
    private val WHITESPACE = Regex("\\s+")

    fun draft(
        id: String,
        action: String?,
        mimeType: String?,
        subject: String?,
        text: String?,
    ): SharedNoteDraft? {
        val baseType = mimeType?.substringBefore(';')?.trim()?.lowercase()
        if (action != ACTION_SEND || baseType != PLAIN_TEXT) return null
        val title = subject.orEmpty().trim().replace(WHITESPACE, " ").take(SUBJECT_LIMIT).trimEnd()
        val content = text.orEmpty().replace("\r\n", "\n").trim()
        if (title.isEmpty() && content.isEmpty()) return null
        return SharedNoteDraft(
            id = id,
            subject = title,
            text = content.take(TEXT_LIMIT),
            shortened = content.length > TEXT_LIMIT,
        )
    }
}

object PendingSharedNote {
    private val draft = AtomicReference<SharedNoteDraft?>(null)

    fun offer(value: SharedNoteDraft) {
        draft.set(value)
    }

    fun take(): SharedNoteDraft? = draft.getAndSet(null)
}

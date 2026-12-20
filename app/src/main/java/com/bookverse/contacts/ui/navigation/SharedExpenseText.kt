package com.bookverse.contacts.ui.navigation

import android.content.Intent

internal const val SHARED_EXPENSE_TEXT_LIMIT = 4000

internal fun resolveSharedExpenseText(action: String?, mimeType: String?, text: String?): String? {
    val baseType = mimeType?.substringBefore(';')?.trim()?.lowercase()
    if (action != Intent.ACTION_SEND || baseType != "text/plain") return null
    return text?.trim()?.take(SHARED_EXPENSE_TEXT_LIMIT)?.takeIf { it.isNotEmpty() }
}

package com.bookverse.contacts.data.password

import com.bookverse.contacts.data.model.PasswordsSortOrder
import java.text.Collator
import java.util.Locale

fun sortCredentials(
    credentials: List<PasswordCredential>,
    order: PasswordsSortOrder,
    locale: Locale = Locale.getDefault(),
): List<PasswordCredential> {
    val collator = Collator.getInstance(locale).apply { strength = Collator.PRIMARY }
    val byName = Comparator<PasswordCredential> { first, second ->
        collator.compare(first.name.trim(), second.name.trim())
    }
    return when (order) {
        PasswordsSortOrder.NAME -> credentials.sortedWith(byName.thenByDescending { it.updatedAt })
        PasswordsSortOrder.MODIFIED ->
            credentials.sortedWith(compareByDescending<PasswordCredential> { it.updatedAt }.then(byName))
        PasswordsSortOrder.CREATED ->
            credentials.sortedWith(compareByDescending<PasswordCredential> { it.createdAt }.then(byName))
    }
}

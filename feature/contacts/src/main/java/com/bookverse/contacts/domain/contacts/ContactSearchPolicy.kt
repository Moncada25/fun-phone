package com.bookverse.contacts.domain.contacts

import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.utils.DuplicateDetector
import com.bookverse.contacts.utils.initialInfo

object ContactSearchPolicy {
    fun filterAndSort(
        contacts: List<Contact>,
        query: String,
        allowedContactIds: Set<String>? = null,
    ): List<Contact> {
        val normalizedQuery = query.trim()
        val alphabeticalComparator = Comparator<Contact> { first, second ->
            val firstInfo = first.initialInfo()
            val secondInfo = second.initialInfo()
            firstInfo.category.compareTo(secondInfo.category)
                .takeIf { it != 0 }
                ?: firstInfo.sortKey.compareTo(secondInfo.sortKey, ignoreCase = true)
                    .takeIf { it != 0 }
                ?: first.name.compareTo(second.name, ignoreCase = true)
        }

        val matchingContacts = if (normalizedQuery.isEmpty()) {
            contacts.sortedWith(alphabeticalComparator)
        } else {
            val foldedQuery = DuplicateDetector.normalizeName(normalizedQuery)
            val queryDigits = normalizedQuery.filter(Char::isDigit)
                .takeIf { normalizedQuery.all { char -> char.isDigit() || char in PHONE_PUNCTUATION } }
                .orEmpty()
            contacts
                .map { contact -> contact to DuplicateDetector.normalizeName(contact.name) }
                .filter { (contact, foldedName) ->
                    foldedName.contains(foldedQuery) ||
                        contact.phones.any { phone ->
                            phone.number.contains(normalizedQuery, ignoreCase = true) ||
                                (queryDigits.isNotEmpty() && phone.number.filter(Char::isDigit).contains(queryDigits))
                        } ||
                        contact.email?.contains(normalizedQuery, ignoreCase = true) == true ||
                        contact.company?.let(DuplicateDetector::normalizeName)?.contains(foldedQuery) == true
                }
                .sortedWith(
                    compareBy<Pair<Contact, String>> { (_, foldedName) -> searchRank(foldedName, foldedQuery) }
                        .thenComparing { first, second -> alphabeticalComparator.compare(first.first, second.first) },
                )
                .map { it.first }
        }

        return allowedContactIds?.let { ids ->
            matchingContacts.filter { it.id in ids }
        } ?: matchingContacts
    }

    private fun searchRank(foldedName: String, foldedQuery: String): Int = when {
        foldedName == foldedQuery -> 0
        foldedName.startsWith(foldedQuery) -> 1
        foldedName.contains(foldedQuery) -> 2
        else -> 3
    }

    private const val PHONE_PUNCTUATION = " +-()."
}

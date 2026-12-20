package com.bookverse.contacts.ui.screens.contacts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.domain.birthday.BirthdayNamePolicy
import java.time.LocalDate
import java.time.ZoneId

@Composable
internal fun rememberBirthdayDisplayName(contact: Contact): String {
    val today = LocalDate.now()
    return remember(contact.name, contact.birthday, today) {
        BirthdayNamePolicy.displayName(contact.name, contact.birthday, today, ZoneId.systemDefault())
    }
}

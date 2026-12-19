package com.bookverse.contacts.domain.contacts

import com.bookverse.contacts.data.model.Contact

data class ContactFieldEdit(
    val writePhones: Boolean,
    val writeEmail: Boolean,
    val writeBirthday: Boolean,
)

object ContactFieldEditPolicy {
    fun resolve(previous: Contact?, desired: Contact): ContactFieldEdit = ContactFieldEdit(
        writePhones = previous == null || previous.phones != desired.phones,
        writeEmail = previous == null || previous.email.orEmpty() != desired.email.orEmpty(),
        writeBirthday = previous == null || previous.birthday != desired.birthday,
    )
}

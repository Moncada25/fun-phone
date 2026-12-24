package com.bookverse.contacts.domain.contacts

import com.bookverse.contacts.data.model.ContactAccount

object ContactAccountPromptPolicy {
    fun shouldAsk(alreadyChosen: Boolean, accounts: List<ContactAccount>): Boolean =
        !alreadyChosen && accounts.any { !it.isLocal }
}

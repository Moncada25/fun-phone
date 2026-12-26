package com.bookverse.contacts.domain.contacts

import com.bookverse.contacts.data.model.ContactAccount
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactAccountPromptPolicyTest {
    private val device = ContactAccount.LOCAL_ACCOUNT
    private val synced = ContactAccount(name = "ada@example.com", type = "com.google")

    @Test
    fun asksOnlyWhenThereIsAnAccountToChooseAndNothingWasChosen() {
        assertTrue(ContactAccountPromptPolicy.shouldAsk(alreadyChosen = false, listOf(device, synced)))
        assertFalse(ContactAccountPromptPolicy.shouldAsk(alreadyChosen = true, listOf(device, synced)))
        assertFalse(ContactAccountPromptPolicy.shouldAsk(alreadyChosen = false, listOf(device)))
        assertFalse(ContactAccountPromptPolicy.shouldAsk(alreadyChosen = false, emptyList()))
    }
}

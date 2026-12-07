package com.bookverse.contacts.ui.feedback

import com.bookverse.contacts.ui.components.SnackbarType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class UiMessageChannelTest {
    @Test
    fun messagesSentBeforeCollectionAreDeliveredInOrder() = runTest {
        val channel = UiMessageChannel()

        channel.send(UiMessage(messageRes = 1))
        channel.send(2, SnackbarType.Error, "file.json")

        val received = channel.messages.take(2).toList()
        assertEquals(
            listOf(
                UiMessage(messageRes = 1),
                UiMessage(messageRes = 2, args = listOf("file.json"), type = SnackbarType.Error),
            ),
            received,
        )
    }

    @Test
    fun eachMessageIsDeliveredOnlyOnce() = runTest {
        val channel = UiMessageChannel()
        channel.send(UiMessage(messageRes = 1))
        channel.send(UiMessage(messageRes = 2))

        assertEquals(1, channel.messages.first().messageRes)
        assertEquals(2, channel.messages.first().messageRes)
    }

    @Test
    fun pluralMessagesCarryTheQuantityAsFirstArgument() {
        val message = UiMessage.plural(pluralRes = 3, quantity = 4, type = SnackbarType.Success)

        assertEquals(3, message.pluralRes)
        assertEquals(4, message.quantity)
        assertEquals(listOf<Any>(4), message.args)
        assertEquals(SnackbarType.Success, message.type)
    }
}

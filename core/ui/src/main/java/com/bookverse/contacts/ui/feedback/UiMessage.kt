package com.bookverse.contacts.ui.feedback

import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalResources
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.bookverse.contacts.ui.components.AppSnackbarState
import com.bookverse.contacts.ui.components.SnackbarType
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow

@Immutable
data class UiMessage(
    @param:StringRes val messageRes: Int = 0,
    val args: List<Any> = emptyList(),
    val type: SnackbarType = SnackbarType.Info,
    @param:PluralsRes val pluralRes: Int = 0,
    val quantity: Int = 0,
) {
    fun resolve(resources: Resources): String = when {
        pluralRes != 0 -> resources.getQuantityString(pluralRes, quantity, *args.toTypedArray())
        args.isEmpty() -> resources.getString(messageRes)
        else -> resources.getString(messageRes, *args.toTypedArray())
    }

    companion object {
        fun plural(
            @PluralsRes pluralRes: Int,
            quantity: Int,
            type: SnackbarType = SnackbarType.Info,
            args: List<Any> = listOf(quantity),
        ): UiMessage = UiMessage(args = args, type = type, pluralRes = pluralRes, quantity = quantity)
    }
}

class UiMessageChannel {
    private val channel = Channel<UiMessage>(Channel.BUFFERED)

    val messages: Flow<UiMessage> = channel.receiveAsFlow()

    fun send(message: UiMessage) {
        channel.trySend(message)
    }

    fun send(
        @StringRes messageRes: Int,
        type: SnackbarType = SnackbarType.Info,
        vararg args: Any,
    ) {
        send(UiMessage(messageRes = messageRes, args = args.toList(), type = type))
    }
}

val LocalUiMessagesActive = compositionLocalOf { true }

@Composable
fun UiMessageEffect(
    messages: Flow<UiMessage>,
    snackbar: AppSnackbarState,
) {
    val resources = LocalResources.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val active = LocalUiMessagesActive.current
    val currentSnackbar = rememberUpdatedState(snackbar)
    LaunchedEffect(messages, lifecycle, active) {
        if (!active) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            messages.collect { message ->
                currentSnackbar.value.show(
                    message = message.resolve(resources),
                    type = message.type,
                )
            }
        }
    }
}

package com.bookverse.contacts.ui.screens.contacts

import android.content.res.Resources
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.filled.Whatsapp
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.HeartBroken
import androidx.compose.material3.SnackbarDuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookverse.contacts.data.model.Contact
import com.bookverse.contacts.data.model.RecentType
import com.bookverse.contacts.domain.contacts.FavoriteQuickAction
import com.bookverse.contacts.domain.contacts.FavoriteQuickActionPolicy
import com.bookverse.contacts.feature.contacts.R
import com.bookverse.contacts.ui.components.ActionFanContent
import com.bookverse.contacts.ui.components.ActionFanItem
import com.bookverse.contacts.ui.components.ActionFanState
import com.bookverse.contacts.ui.components.AppSnackbarState
import com.bookverse.contacts.ui.components.LocalMainContentBottomPadding
import com.bookverse.contacts.ui.components.OptionsDialog
import com.bookverse.contacts.ui.components.SnackbarType
import com.bookverse.contacts.ui.components.rememberActionFanState
import com.bookverse.contacts.ui.feedback.LocalUiMessagesActive
import com.bookverse.contacts.ui.screens.history.CallHistoryStore
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel
import com.bookverse.contacts.ui.viewmodel.ContactsViewModel
import com.bookverse.contacts.utils.ContactDisplay
import com.bookverse.contacts.utils.PhoneActionLauncher
import com.bookverse.contacts.core.ui.R as CoreUiR

private const val VIBRATION_OFF = "off"

private data class PendingPhoneChoice(
    val contact: Contact,
    val numbers: List<String>,
    val action: FavoriteQuickAction,
)

@Stable
internal class FavoriteQuickActions(
    val fan: ActionFanState,
    private val items: Map<FavoriteQuickAction, ActionFanItem>,
    private val onAction: (Contact, FavoriteQuickAction) -> Unit,
) {
    fun accessibilityActions(contact: Contact): List<CustomAccessibilityAction> =
        contact.quickActions().map { action ->
            CustomAccessibilityAction(items.getValue(action).label) {
                onAction(contact, action)
                true
            }
        }
}

@Composable
internal fun rememberFavoriteQuickActions(
    favorites: List<Contact>,
    gridState: LazyGridState,
    contactsViewModel: ContactsViewModel,
    history: CallHistoryStore,
    appSettingsViewModel: AppSettingsViewModel,
    phoneActions: PhoneActionLauncher,
    snackbar: AppSnackbarState,
): FavoriteQuickActions {
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptics = LocalHapticFeedback.current
    val vibrationPattern by appSettingsViewModel.vibrationPattern.collectAsStateWithLifecycle()
    var phoneChoice by remember { mutableStateOf<PendingPhoneChoice?>(null) }
    val items = favoriteQuickActionItems()

    fun runOnNumber(contact: Contact, number: String, action: FavoriteQuickAction) {
        when (action) {
            FavoriteQuickAction.CALL -> phoneActions.callPhoneNumber(context, number)
            FavoriteQuickAction.MESSAGE -> phoneActions.openSmsApp(context, number)
            FavoriteQuickAction.WHATSAPP -> {
                phoneActions.openWhatsApp(context, number)
                history.addOperation(
                    contact = contact,
                    type = RecentType.WHATSAPP_OPEN,
                    target = number,
                )
            }
            FavoriteQuickAction.REMOVE -> Unit
        }
    }

    fun removeFavorite(contact: Contact) {
        val previousOrder = appSettingsViewModel.favoritesCustomOrder.value
        contactsViewModel.setFavorite(contact.id, false, "") {
            snackbar.showFavoriteRemoved(resources, contact) {
                contactsViewModel.setFavorite(contact.id, true, "")
                appSettingsViewModel.updateFavoritesCustomOrder(
                    context,
                    FavoriteQuickActionPolicy.restoredOrder(
                        currentOrder = appSettingsViewModel.favoritesCustomOrder.value,
                        previousOrder = previousOrder,
                        restoredId = contact.id,
                    ),
                )
            }
        }
    }

    fun runAction(contact: Contact, action: FavoriteQuickAction) {
        val numbers = contact.dialableNumbers()
        when {
            action == FavoriteQuickAction.REMOVE -> removeFavorite(contact)
            numbers.size > 1 -> phoneChoice = PendingPhoneChoice(contact, numbers, action)
            else -> numbers.firstOrNull()?.let { runOnNumber(contact, it, action) }
        }
    }

    fun vibrate(type: HapticFeedbackType) {
        if (vibrationPattern != VIBRATION_OFF) haptics.performHapticFeedback(type)
    }

    val fan = rememberActionFanState(
        gridState = gridState,
        topInset = WindowInsets.statusBars.asPaddingValues().calculateTopPadding(),
        bottomInset = LocalMainContentBottomPadding.current,
        contentFor = { key ->
            favorites.firstOrNull { it.id == key }?.let { contact ->
                ActionFanContent(contact.name, contact.quickActions().map(items::getValue))
            }
        },
        onOpen = { vibrate(HapticFeedbackType.LongPress) },
        onHover = { vibrate(HapticFeedbackType.TextHandleMove) },
        onAction = { key, index ->
            favorites.firstOrNull { it.id == key }?.let { contact ->
                contact.quickActions().getOrNull(index)?.let { runAction(contact, it) }
            }
        },
    )
    val pageActive = LocalUiMessagesActive.current
    LaunchedEffect(pageActive) {
        if (!pageActive) fan.close()
    }

    phoneChoice?.let { choice ->
        OptionsDialog(
            title = stringResource(CoreUiR.string.select_phone_number),
            options = choice.numbers.mapIndexed { index, number -> "#${index + 1}: $number" },
            onOptionSelected = { index ->
                phoneChoice = null
                runOnNumber(choice.contact, choice.numbers[index], choice.action)
            },
            onDismiss = { phoneChoice = null },
        )
    }

    return FavoriteQuickActions(fan = fan, items = items, onAction = ::runAction)
}

@Composable
private fun favoriteQuickActionItems(): Map<FavoriteQuickAction, ActionFanItem> {
    val call = stringResource(CoreUiR.string.call)
    val message = stringResource(R.string.contact_action_message)
    val whatsApp = stringResource(CoreUiR.string.recent_type_whatsapp)
    val remove = stringResource(R.string.contact_action_remove_favorite)
    return remember(call, message, whatsApp, remove) {
        mapOf(
            FavoriteQuickAction.CALL to ActionFanItem(Icons.Outlined.Call, call),
            FavoriteQuickAction.MESSAGE to ActionFanItem(Icons.AutoMirrored.Outlined.Message, message),
            FavoriteQuickAction.WHATSAPP to ActionFanItem(Icons.Default.Whatsapp, whatsApp),
            FavoriteQuickAction.REMOVE to ActionFanItem(Icons.Outlined.HeartBroken, remove, destructive = true),
        )
    }
}

private fun AppSnackbarState.showFavoriteRemoved(resources: Resources, contact: Contact, onUndo: () -> Unit) {
    show(
        message = resources.getString(
            R.string.removed_from_favorites,
            ContactDisplay.getFirstName(contact.name),
        ),
        type = SnackbarType.Success,
        actionLabel = resources.getString(R.string.favorite_undo),
        withDismissAction = false,
        duration = SnackbarDuration.Long,
        onAction = onUndo,
    )
}

private fun Contact.dialableNumbers(): List<String> = phones.map { it.number }.filter { it.isNotBlank() }

private fun Contact.quickActions(): List<FavoriteQuickAction> =
    FavoriteQuickActionPolicy.actionsFor(dialableNumbers())

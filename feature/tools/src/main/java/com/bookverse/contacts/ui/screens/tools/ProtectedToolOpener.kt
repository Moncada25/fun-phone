package com.bookverse.contacts.ui.screens.tools

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookverse.contacts.data.model.ToolAction
import com.bookverse.contacts.ui.auth.PasswordAuthState
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel

@Composable
fun rememberProtectedToolOpener(
    appSettingsViewModel: AppSettingsViewModel,
    passwordAuthState: PasswordAuthState,
    onOpenTool: (ToolAction) -> Unit,
): (ToolAction) -> Unit {
    val passwordManagerEnabled by appSettingsViewModel.passwordManagerEnabled.collectAsStateWithLifecycle()
    val sensitiveSectionsLockEnabled by appSettingsViewModel.sensitiveSectionsLockEnabled.collectAsStateWithLifecycle()
    val authMethod by appSettingsViewModel.passwordAuthMethod.collectAsStateWithLifecycle()

    return { action ->
        when {
            action is ToolAction.NavigateToPasswords -> passwordAuthState.handleProtectedAction(
                passwordManagerEnabled = passwordManagerEnabled,
                authMethod = authMethod,
                onSuccess = { onOpenTool(action) },
            )

            action is ToolAction.NavigateToExpenseManager && sensitiveSectionsLockEnabled ->
                passwordAuthState.handleProtectedAction(
                    passwordManagerEnabled = true,
                    authMethod = authMethod,
                    onSuccess = { onOpenTool(action) },
                )

            else -> onOpenTool(action)
        }
    }
}

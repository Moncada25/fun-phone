package com.bookverse.contacts.ui.screens.settings

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bookverse.contacts.ui.viewmodel.AppSettingsViewModel

@Composable
fun OnboardingFlowScreen(
    onFinish: (limited: Boolean, reviewPhoneStatus: Boolean) -> Unit,
    settingsViewModel: AppSettingsViewModel,
) {
    val context = LocalContext.current
    val flowController = rememberOnboardingFlowController()
    val setup = rememberPhoneSetupActions()
    val toolsOrder by settingsViewModel.toolsOrder.collectAsStateWithLifecycle()
    val passwordManagerEnabled by settingsViewModel.passwordManagerEnabled.collectAsStateWithLifecycle()
    val step = flowController.uiState.currentStep

    BackHandler(enabled = step == OnboardingStep.PHONE_SETUP) {
        flowController.moveTo(OnboardingStep.WELCOME)
    }

    var contactsOnly by rememberSaveable { mutableStateOf(false) }
    val hasContacts = setup.controller.uiState.phoneStatus.hasContactsPermission
    fun finish() = onFinish(!readPhoneStatus(context).coreRequirementsGranted, false)
    LaunchedEffect(contactsOnly, hasContacts) {
        if (contactsOnly && hasContacts) finish()
    }

    OnboardingContent(
        step = step,
        setupState = setup.controller.uiState,
        onNext = { flowController.moveTo(OnboardingStep.PHONE_SETUP) },
        onBack = { flowController.moveTo(OnboardingStep.WELCOME) },
        onRequest = { requirement ->
            contactsOnly = false
            setup.request(requirement)
        },
        onUseContactsOnly = {
            contactsOnly = true
            setup.request(PhoneStatusRequirement.CONTACTS)
        },
        onFinish = ::finish,
        toolsOrder = toolsOrder,
        passwordManagerEnabled = passwordManagerEnabled,
        onPresetSelected = { preset ->
            settingsViewModel.setToolsOrder(context, toolsOrder.applyPreset(preset))
        },
        onToolHiddenChanged = { toolId, hidden ->
            settingsViewModel.setToolHidden(context, toolId, hidden)
        },
        onToolsMenuHiddenChanged = { hidden ->
            settingsViewModel.setToolsMenuHidden(context, hidden)
        },
    )
}

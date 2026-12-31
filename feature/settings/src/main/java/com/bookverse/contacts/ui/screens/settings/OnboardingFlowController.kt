package com.bookverse.contacts.ui.screens.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

enum class OnboardingStep { WELCOME, PHONE_SETUP }

@Immutable
data class OnboardingUiState(
    val currentStep: OnboardingStep = OnboardingStep.WELCOME,
    val purpose: OnboardingPurpose = OnboardingPurpose.PHONE,
)

@Stable
class OnboardingFlowController internal constructor(initialState: OnboardingUiState = OnboardingUiState()) {
    var uiState by mutableStateOf(initialState)
        private set

    fun moveTo(step: OnboardingStep) {
        uiState = uiState.copy(currentStep = step)
    }

    fun choose(purpose: OnboardingPurpose) {
        uiState = uiState.copy(purpose = purpose)
    }

    companion object {
        private const val SEPARATOR = ":"

        val StateSaver = Saver<OnboardingFlowController, String>(
            save = { "${it.uiState.currentStep.name}$SEPARATOR${it.uiState.purpose.name}" },
            restore = { saved ->
                val step = saved.substringBefore(SEPARATOR)
                val purpose = saved.substringAfter(SEPARATOR, missingDelimiterValue = "")
                OnboardingFlowController(
                    OnboardingUiState(
                        currentStep = OnboardingStep.entries.firstOrNull { it.name == step } ?: OnboardingStep.WELCOME,
                        purpose = OnboardingPurpose.entries.firstOrNull { it.name == purpose } ?: OnboardingPurpose.PHONE,
                    ),
                )
            },
        )
    }
}

@Composable
fun rememberOnboardingFlowController(): OnboardingFlowController =
    rememberSaveable(saver = OnboardingFlowController.StateSaver) { OnboardingFlowController() }

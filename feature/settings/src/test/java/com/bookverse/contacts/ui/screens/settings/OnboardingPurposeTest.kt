package com.bookverse.contacts.ui.screens.settings

import com.bookverse.contacts.data.model.ToolsOrderConfig
import com.bookverse.contacts.domain.navigation.StartupDestinationPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingPurposeTest {
    private fun opensOn(purpose: OnboardingPurpose): String = StartupDestinationPolicy.effectiveScreen(
        startupScreen = purpose.startupScreen,
        toolsOrder = ToolsOrderConfig.default().applyPreset(purpose.preset),
        passwordManagerEnabled = true,
    )

    @Test
    fun onlyToolsSkipsThePhoneSetup() {
        assertTrue(OnboardingPurpose.PHONE.needsPhoneSetup)
        assertTrue(OnboardingPurpose.EVERYTHING.needsPhoneSetup)
        assertFalse(OnboardingPurpose.TOOLS.needsPhoneSetup)
    }

    @Test
    fun everyPurposeOpensOnAScreenItsPresetShows() {
        assertEquals("contacts", opensOn(OnboardingPurpose.PHONE))
        assertEquals("extras", opensOn(OnboardingPurpose.TOOLS))
        assertEquals("contacts", opensOn(OnboardingPurpose.EVERYTHING))
    }

    @Test
    fun everyPurposeHasItsOwnLabel() {
        assertEquals(OnboardingPurpose.entries.size, OnboardingPurpose.entries.map(::purposeTitleRes).toSet().size)
    }
}

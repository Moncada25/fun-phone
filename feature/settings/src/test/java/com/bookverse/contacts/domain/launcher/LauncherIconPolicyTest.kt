package com.bookverse.contacts.domain.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LauncherIconPolicyTest {
    @Test
    fun exactlyOneIconIsEnabledByDefaultAndItIsClassic() {
        val defaults = LauncherIcon.entries.filter(LauncherIcon::enabledByDefault)
        assertEquals(listOf(LauncherIcon.CLASSIC), defaults)
        assertEquals(LauncherIcon.CLASSIC, LauncherIcon.DEFAULT)
    }

    @Test
    fun untouchedComponentsResolveToTheDefaultIcon() {
        assertEquals(LauncherIcon.CLASSIC, LauncherIconPolicy.resolveSelected(emptyMap()))
    }

    @Test
    fun enabledAlternativeIconWinsOverTheDefault() {
        val states = mapOf(
            LauncherIcon.CLASSIC to LauncherIconComponentState.DISABLED,
            LauncherIcon.BUBBLE to LauncherIconComponentState.ENABLED,
        )
        assertEquals(LauncherIcon.BUBBLE, LauncherIconPolicy.resolveSelected(states))
    }

    @Test
    fun interruptedSwitchStillReportsTheNewlyEnabledIcon() {
        val states = mapOf(LauncherIcon.KEYPAD to LauncherIconComponentState.ENABLED)
        assertEquals(LauncherIcon.KEYPAD, LauncherIconPolicy.resolveSelected(states))
    }

    @Test
    fun allComponentsDisabledFallsBackToTheDefaultIcon() {
        val states = LauncherIcon.entries.associateWith { LauncherIconComponentState.DISABLED }
        assertEquals(LauncherIcon.CLASSIC, LauncherIconPolicy.resolveSelected(states))
    }

    @Test
    fun changesEnableTheTargetBeforeDisablingTheRest() {
        LauncherIcon.entries.forEach { target ->
            val changes = LauncherIconPolicy.changesFor(target)
            assertEquals(target, changes.first().icon)
            assertEquals(LauncherIcon.entries.toSet(), changes.map(LauncherIconChange::icon).toSet())
            assertEquals(LauncherIcon.entries.size, changes.size)
        }
    }

    @Test
    fun applyingAnyIconLeavesExactlyThatIconEnabled() {
        LauncherIcon.entries.forEach { target ->
            val states = LauncherIconPolicy.changesFor(target).associate { it.icon to it.state }
            val enabled = LauncherIcon.entries.filter { icon ->
                LauncherIconPolicy.isEnabled(icon, states.getValue(icon))
            }
            assertEquals(listOf(target), enabled)
            assertEquals(target, LauncherIconPolicy.resolveSelected(states))
        }
    }

    @Test
    fun requestingADifferentIconLeavesItPending() {
        assertEquals(
            LauncherIcon.NIGHT,
            LauncherIconPolicy.pendingAfterRequest(LauncherIcon.NIGHT, applied = LauncherIcon.CLASSIC),
        )
    }

    @Test
    fun requestingTheAppliedIconClearsThePendingChange() {
        assertNull(LauncherIconPolicy.pendingAfterRequest(LauncherIcon.CLASSIC, applied = LauncherIcon.CLASSIC))
    }

    @Test
    fun pendingIconIsDisplayedBeforeItIsApplied() {
        assertEquals(LauncherIcon.SKETCH, LauncherIconPolicy.displayed(LauncherIcon.SKETCH, LauncherIcon.CLASSIC))
        assertEquals(LauncherIcon.CLASSIC, LauncherIconPolicy.displayed(null, LauncherIcon.CLASSIC))
    }

    @Test
    fun returningToClassicRestoresEveryManifestDefault() {
        val changes = LauncherIconPolicy.changesFor(LauncherIcon.CLASSIC)
        assertTrue(changes.all { it.state == LauncherIconComponentState.DEFAULT })
    }
}

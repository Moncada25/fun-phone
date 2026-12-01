package com.bookverse.contacts.domain.launcher

enum class LauncherIcon(
    val aliasClassName: String,
    val enabledByDefault: Boolean = false,
) {
    CLASSIC("com.bookverse.contacts.LauncherIconClassic", enabledByDefault = true),
    HANDSET("com.bookverse.contacts.LauncherIconHandset"),
    NIGHT("com.bookverse.contacts.LauncherIconNight"),
    BUBBLE("com.bookverse.contacts.LauncherIconBubble"),
    KEYPAD("com.bookverse.contacts.LauncherIconKeypad"),
    SKETCH("com.bookverse.contacts.LauncherIconSketch"),
    ROTARY("com.bookverse.contacts.LauncherIconRotary"),
    SUNSET("com.bookverse.contacts.LauncherIconSunset"),
    RIPPLE("com.bookverse.contacts.LauncherIconRipple"),
    DOTS("com.bookverse.contacts.LauncherIconDots"),
    NEON("com.bookverse.contacts.LauncherIconNeon"),
    AURORA("com.bookverse.contacts.LauncherIconAurora"),
    GOLD("com.bookverse.contacts.LauncherIconGold"),
    ;

    companion object {
        val DEFAULT: LauncherIcon = CLASSIC
    }
}

enum class LauncherIconComponentState {
    DEFAULT,
    ENABLED,
    DISABLED,
}

data class LauncherIconChange(
    val icon: LauncherIcon,
    val state: LauncherIconComponentState,
)

object LauncherIconPolicy {
    fun isEnabled(icon: LauncherIcon, state: LauncherIconComponentState): Boolean = when (state) {
        LauncherIconComponentState.ENABLED -> true
        LauncherIconComponentState.DISABLED -> false
        LauncherIconComponentState.DEFAULT -> icon.enabledByDefault
    }

    fun resolveSelected(states: Map<LauncherIcon, LauncherIconComponentState>): LauncherIcon {
        val enabled = LauncherIcon.entries.filter { icon ->
            isEnabled(icon, states[icon] ?: LauncherIconComponentState.DEFAULT)
        }
        return enabled.firstOrNull { !it.enabledByDefault }
            ?: enabled.firstOrNull()
            ?: LauncherIcon.DEFAULT
    }

    fun pendingAfterRequest(requested: LauncherIcon, applied: LauncherIcon): LauncherIcon? =
        requested.takeIf { it != applied }

    fun displayed(pending: LauncherIcon?, applied: LauncherIcon): LauncherIcon = pending ?: applied

    fun changesFor(target: LauncherIcon): List<LauncherIconChange> {
        val enableTarget = LauncherIconChange(
            icon = target,
            state = if (target.enabledByDefault) {
                LauncherIconComponentState.DEFAULT
            } else {
                LauncherIconComponentState.ENABLED
            },
        )
        val disableOthers = LauncherIcon.entries
            .filter { it != target }
            .map { icon ->
                LauncherIconChange(
                    icon = icon,
                    state = if (icon.enabledByDefault) {
                        LauncherIconComponentState.DISABLED
                    } else {
                        LauncherIconComponentState.DEFAULT
                    },
                )
            }
        return listOf(enableTarget) + disableOthers
    }
}

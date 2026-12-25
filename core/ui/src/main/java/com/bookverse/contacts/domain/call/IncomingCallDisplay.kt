package com.bookverse.contacts.domain.call

enum class IncomingCallDisplay {
    POP_UP,
    FULL_SCREEN,
    ;

    companion object {
        fun resolve(storedChoice: String?, immersive: Boolean, volumeKeys: Boolean): IncomingCallDisplay =
            entries.firstOrNull { it.name == storedChoice }
                ?: if (immersive || volumeKeys) FULL_SCREEN else POP_UP
    }
}

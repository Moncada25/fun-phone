package com.bookverse.contacts.domain.backup

enum class AutoBackupFolderChoice {
    TURN_ON,
    CHANGE_FOLDER,
    KEEP_CURRENT,
    STAY_OFF,
    ASK_PASSPHRASE,
}

class AutoBackupSetup {
    private var passphrase: CharArray? = null

    fun begin(chosen: CharArray) {
        cancel()
        passphrase = chosen
    }

    fun choiceFor(enabled: Boolean, folderUsable: Boolean): AutoBackupFolderChoice = when {
        enabled && folderUsable -> AutoBackupFolderChoice.CHANGE_FOLDER
        enabled -> AutoBackupFolderChoice.KEEP_CURRENT
        !folderUsable -> AutoBackupFolderChoice.STAY_OFF
        passphrase == null -> AutoBackupFolderChoice.ASK_PASSPHRASE
        else -> AutoBackupFolderChoice.TURN_ON
    }

    fun takePassphrase(): CharArray? = passphrase.also { passphrase = null }

    fun cancel() {
        passphrase?.fill('\u0000')
        passphrase = null
    }
}

package com.bookverse.contacts.domain.backup

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AutoBackupSetupTest {
    private val setup = AutoBackupSetup()

    @Test
    fun turnsOnOnlyWithAPassphraseAndAUsableFolder() {
        setup.begin("a passphrase".toCharArray())

        assertEquals(AutoBackupFolderChoice.STAY_OFF, setup.choiceFor(enabled = false, folderUsable = false))
        assertEquals(AutoBackupFolderChoice.TURN_ON, setup.choiceFor(enabled = false, folderUsable = true))
        assertArrayEquals("a passphrase".toCharArray(), setup.takePassphrase())
        assertNull(setup.takePassphrase())
    }

    @Test
    fun aFolderThatArrivesAfterTheProcessDiedAsksToStartAgain() {
        assertEquals(AutoBackupFolderChoice.ASK_PASSPHRASE, setup.choiceFor(enabled = false, folderUsable = true))
    }

    @Test
    fun aBadFolderDoesNotTurnOffABackupThatIsOn() {
        assertEquals(AutoBackupFolderChoice.KEEP_CURRENT, setup.choiceFor(enabled = true, folderUsable = false))
        assertEquals(AutoBackupFolderChoice.CHANGE_FOLDER, setup.choiceFor(enabled = true, folderUsable = true))
    }

    @Test
    fun cancellingOrStartingAgainWipesThePassphraseFromMemory() {
        val first = "first passphrase".toCharArray()
        val second = "second passphrase".toCharArray()

        setup.begin(first)
        setup.begin(second)
        assertTrue(first.all { it == '\u0000' })

        setup.cancel()
        assertTrue(second.all { it == '\u0000' })
        assertNull(setup.takePassphrase())
    }
}

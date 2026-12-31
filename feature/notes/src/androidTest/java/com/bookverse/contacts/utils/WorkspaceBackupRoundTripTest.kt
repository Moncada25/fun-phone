package com.bookverse.contacts.utils

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.bookverse.contacts.data.db.AppDatabase
import com.bookverse.contacts.data.notes.Note
import com.bookverse.contacts.data.notes.ReminderData
import com.bookverse.contacts.data.notes.ReminderRepeat
import com.bookverse.contacts.data.notes.ReminderType
import com.bookverse.contacts.data.notes.WorkspaceBlock
import com.bookverse.contacts.data.notes.WorkspaceBlockType
import com.bookverse.contacts.service.NotificationService
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.zip.ZipOutputStream

@RunWith(AndroidJUnit4::class)
class WorkspaceBackupRoundTripTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val audioBytes = ByteArray(2_048) { (it % 251).toByte() }
    private lateinit var source: AppDatabase
    private lateinit var target: AppDatabase
    private lateinit var audioName: String
    private lateinit var zipFile: File
    private val createdAudio = mutableListOf<String>()
    private val scheduledNoteIds = mutableListOf<Long>()

    @Before
    fun setUp() {
        source = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        target = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        zipFile = File(context.cacheDir, "workspace_round_trip.zip")
        audioName = WorkspaceAudioStore.newFileName()
        WorkspaceAudioStore.fileFor(context, audioName)!!.writeBytes(audioBytes)
        createdAudio += audioName
        runBlocking {
            source.noteDao().saveWorkspace(
                Note(title = "Trip", content = "Trip Passport", isWorkspace = true, isReminder = true, isPinned = true),
                listOf(
                    WorkspaceBlock(noteId = 0, position = 0, type = WorkspaceBlockType.TEXT, text = "<p>Trip</p>"),
                    WorkspaceBlock(
                        noteId = 0,
                        position = 1,
                        type = WorkspaceBlockType.TODO,
                        text = "Passport",
                        isChecked = true,
                    ),
                    WorkspaceBlock(
                        noteId = 0,
                        position = 2,
                        type = WorkspaceBlockType.AUDIO,
                        fileName = audioName,
                        durationMs = 1_500,
                    ),
                    WorkspaceBlock(noteId = 0, position = 3, type = WorkspaceBlockType.REMINDER),
                ),
                ReminderData(
                    noteId = 0,
                    date = System.currentTimeMillis() + 86_400_000L,
                    interval = 0,
                    message = "Check in",
                    type = ReminderType.SINGLE_EVENT,
                    advanceNotificationMinutes = 10,
                    repeatMode = ReminderRepeat.WEEKLY,
                ),
            )
        }
    }

    @After
    fun tearDown() {
        scheduledNoteIds.forEach { NotificationService.cancelNotification(context, it) }
        createdAudio.forEach { WorkspaceAudioStore.fileFor(context, it)?.delete() }
        zipFile.delete()
        source.close()
        target.close()
    }

    private fun export(includeMedia: Boolean) = runBlocking {
        ZipOutputStream(zipFile.outputStream()).use { zip ->
            NotesBackupUtils.writeBackupEntries(context, source.noteDao(), zip, "notes/", includeMedia)
        }
    }

    @Test
    fun fullBackup_restoresWorkspaceWithAudioAndReminderAsOneNote() {
        export(includeMedia = true)

        val summary = runBlocking {
            NotesBackupUtils.importFromZipFile(context, target.noteDao(), zipFile, "notes/", true)
        }

        val notes = target.noteDao().getAllNotesSync()
        assertEquals(1, summary.notes)
        assertEquals(1, notes.size)
        val note = notes.single()
        scheduledNoteIds += note.id
        assertTrue(note.isWorkspace)
        assertTrue(note.isReminder)
        assertTrue(note.isPinned)
        assertFalse(note.isChecklist)
        val blocks = runBlocking { target.noteDao().getWorkspaceBlocks(note.id) }
        assertEquals(
            listOf(
                WorkspaceBlockType.TEXT,
                WorkspaceBlockType.TODO,
                WorkspaceBlockType.AUDIO,
                WorkspaceBlockType.REMINDER,
            ),
            blocks.map { it.type },
        )
        assertEquals("<p>Trip</p>", blocks[0].text)
        assertTrue(blocks[1].isChecked)
        val restoredAudio = blocks[2]
        createdAudio += restoredAudio.fileName
        assertNotEquals(audioName, restoredAudio.fileName)
        assertEquals(1_500L, restoredAudio.durationMs)
        assertArrayEquals(audioBytes, WorkspaceAudioStore.fileFor(context, restoredAudio.fileName)!!.readBytes())
        val reminder = runBlocking { target.noteDao().getReminderDataForNote(note.id) }!!
        assertEquals("Check in", reminder.message)
        assertEquals(ReminderRepeat.WEEKLY, reminder.repeatMode)
        assertEquals(10, reminder.advanceNotificationMinutes)
    }

    @Test
    fun notesExport_restoresWorkspaceWithoutAudioOrReminder() {
        export(includeMedia = false)

        runBlocking { NotesBackupUtils.importFromZipFile(context, target.noteDao(), zipFile, "notes/") }

        val note = target.noteDao().getAllNotesSync().single()
        assertTrue(note.isWorkspace)
        assertFalse(note.isReminder)
        assertEquals(
            listOf(WorkspaceBlockType.TEXT, WorkspaceBlockType.TODO),
            runBlocking { target.noteDao().getWorkspaceBlocks(note.id) }.map { it.type },
        )
        assertNull(runBlocking { target.noteDao().getReminderDataForNote(note.id) })
    }

    @Test
    fun fullBackup_withoutNotesRestoresNothingAndDoesNotFail() {
        runBlocking {
            ZipOutputStream(zipFile.outputStream()).use { zip ->
                NotesBackupUtils.writeBackupEntries(context, target.noteDao(), zip, "notes/", true)
            }
        }

        val summary = runBlocking {
            NotesBackupUtils.importFromZipFile(context, target.noteDao(), zipFile, "notes/", true, allowEmpty = true)
        }

        assertEquals(0, summary.notes + summary.checklists)
        assertTrue(target.noteDao().getAllNotesSync().isEmpty())
    }
}

package com.bookverse.contacts.data.notes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspaceDocumentTest {
    private var nextKey = -100L
    private val newKey: () -> Long = { nextKey-- }

    private fun text(key: Long, html: String = "<p>t$key</p>") =
        WorkspaceBlockUi(key = key, type = WorkspaceBlockType.TEXT, text = html)

    private fun todo(key: Long, label: String = "todo", checked: Boolean = false) =
        WorkspaceBlockUi(key = key, type = WorkspaceBlockType.TODO, text = label, isChecked = checked)

    private fun image(key: Long, fileName: String = "img$key.jpg") =
        WorkspaceBlockUi(key = key, type = WorkspaceBlockType.IMAGE, fileName = fileName)

    private fun audio(key: Long) =
        WorkspaceBlockUi(key = key, type = WorkspaceBlockType.AUDIO, fileName = "a$key.m4a", durationMs = 2000)

    private fun reminder(key: Long) = WorkspaceBlockUi(key = key, type = WorkspaceBlockType.REMINDER)

    private fun List<WorkspaceBlockUi>.keys() = map { it.key }

    @Test
    fun insertAfter_focusedText_placesBlockBelowIt() {
        val result = listOf(text(1), image(2), text(3)).insertAfter(1, todo(9), newKey)
        assertEquals(listOf(1L, 9L, 2L, 3L), result.keys())
    }

    @Test
    fun insertAfter_noFocus_appendsBeforeTrailingBlankText() {
        val result = listOf(text(1), image(2), text(3, "")).insertAfter(null, todo(9), newKey)
        assertEquals(listOf(1L, 2L, 9L, 3L), result.keys())
    }

    @Test
    fun insertAfter_unknownFocus_appendsAndKeepsTrailingText() {
        val result = listOf(text(1)).insertAfter(77, image(9), newKey)
        assertEquals(listOf(1L, 9L), result.keys().take(2))
        assertEquals(WorkspaceBlockType.TEXT, result.last().type)
        assertEquals(3, result.size)
    }

    @Test
    fun insertAfter_secondReminder_isIgnored() {
        val blocks = listOf(text(1), reminder(2), text(3))
        assertEquals(blocks, blocks.insertAfter(1, reminder(9), newKey))
    }

    @Test
    fun removeBlock_betweenTexts_mergesThem() {
        val result = listOf(text(1, "<p>a</p>"), image(2), text(3, "<p>b</p>")).removeBlock(2, newKey)
        assertEquals(1, result.size)
        assertEquals(1L, result[0].key)
        assertEquals("<p>a</p><p>b</p>", result[0].text)
    }

    @Test
    fun removeBlock_lastBlock_leavesSingleEmptyText() {
        val result = listOf(image(2)).removeBlock(2, newKey)
        assertEquals(1, result.size)
        assertEquals(WorkspaceBlockType.TEXT, result[0].type)
        assertEquals("", result[0].text)
    }

    @Test
    fun removeBlock_unknownKey_returnsSameList() {
        val blocks = listOf(text(1))
        assertSame(blocks, blocks.removeBlock(42, newKey))
    }

    @Test
    fun normalized_alwaysEndsWithTextBlock() {
        val result = listOf(image(1)).normalized(newKey)
        assertEquals(2, result.size)
        assertEquals(WorkspaceBlockType.TEXT, result.last().type)
    }

    @Test
    fun normalized_emptyList_isSingleTextBlock() {
        val result = emptyList<WorkspaceBlockUi>().normalized(newKey)
        assertEquals(listOf(WorkspaceBlockType.TEXT), result.map { it.type })
    }

    @Test
    fun normalized_keepsOnlyFirstReminder() {
        val result = listOf(reminder(1), image(2), reminder(3), text(4)).normalized(newKey)
        assertEquals(listOf(1L, 2L, 4L), result.keys())
    }

    @Test
    fun normalized_mergesAdjacentTexts() {
        val result = listOf(text(1, "<p>a</p>"), text(2, "<p>b</p>"), text(3, "")).normalized(newKey)
        assertEquals(1, result.size)
        assertEquals("<p>a</p><p>b</p>", result[0].text)
    }

    @Test
    fun moveBlock_reordersAndMergesAdjacentTexts() {
        val result = listOf(text(1, "<p>a</p>"), image(2), text(3, "<p>b</p>"), audio(4), text(5, ""))
            .moveBlock(1, 3, newKey)
        assertEquals(listOf(1L, 4L, 2L, 5L), result.keys())
        assertEquals("<p>a</p><p>b</p>", result[0].text)
    }

    @Test
    fun moveBlock_outOfRangeIndex_returnsSameList() {
        val blocks = listOf(text(1), image(2), text(3))
        assertSame(blocks, blocks.moveBlock(1, 9, newKey))
        assertSame(blocks, blocks.moveBlock(-1, 0, newKey))
        assertSame(blocks, blocks.moveBlock(1, 1, newKey))
    }

    @Test
    fun hasReminder_detectsReminderBlock() {
        assertTrue(listOf(text(1), reminder(2)).hasReminder())
        assertFalse(listOf(text(1)).hasReminder())
    }

    @Test
    fun toEntities_dropsBlankTextAndRenumbersFromZero() {
        val result = listOf(text(1, "<p><br></p>"), image(2), text(3, "<p>x</p>"), text(4, " "))
            .toEntities(noteId = 7)
        assertEquals(listOf(WorkspaceBlockType.IMAGE, WorkspaceBlockType.TEXT), result.map { it.type })
        assertEquals(listOf(0, 1), result.map { it.position })
        assertTrue(result.all { it.noteId == 7L && it.id == 0L })
    }

    @Test
    fun toEntities_dropsBlankTodos() {
        val result = listOf(todo(1, "  "), todo(2, "milk", checked = true)).toEntities(noteId = 1)
        assertEquals(1, result.size)
        assertEquals("milk", result[0].text)
        assertTrue(result[0].isChecked)
    }

    @Test
    fun toUi_usesBlockIdAsKeyAndEndsWithText() {
        val result = listOf(
            WorkspaceBlock(id = 5, noteId = 1, position = 0, type = WorkspaceBlockType.IMAGE, fileName = "x.jpg"),
        ).toUi(newKey)
        assertEquals(5L, result[0].key)
        assertEquals("x.jpg", result[0].fileName)
        assertEquals(WorkspaceBlockType.TEXT, result.last().type)
    }

    @Test
    fun htmlToPlainText_decodesNamedPunctuationEntities() {
        assertEquals(
            "Nueva nota! ¿Qué, cómo? (ok) a&b <c>",
            htmlToPlainText("<p>Nueva nota&excl; &iquest;Qu&eacute;&comma; c&oacute;mo&quest; &lpar;ok&rpar; a&amp;b &lt;c&gt;</p>"),
        )
        assertEquals("&excl;", htmlToPlainText("<p>&amp;excl;</p>"))
    }

    @Test
    fun htmlToPlainText_stripsTagsAndDecodesEntities() {
        assertEquals("Hello & bye\nsecond", htmlToPlainText("<h1>Hello &amp; <b>bye</b></h1><p>second&nbsp;</p>"))
        assertEquals("", htmlToPlainText("<p><br></p>"))
    }

    @Test
    fun deriveWorkspaceTitle_truncatesTo30() {
        val blocks = listOf(text(1, "<p></p>"), todo(2, "a".repeat(40)))
        assertEquals("a".repeat(30), deriveWorkspaceTitle(blocks))
    }

    @Test
    fun deriveWorkspaceTitle_usesFirstLineOnly() {
        assertEquals("Title", deriveWorkspaceTitle(listOf(text(1, "<h1>Title</h1><p>body</p>"))))
    }

    @Test
    fun deriveWorkspaceTitle_allBlank_returnsEmpty() {
        assertEquals("", deriveWorkspaceTitle(listOf(text(1, ""), image(2))))
    }

    @Test
    fun deriveWorkspacePlainContent_joinsTextAndTodosInOrder() {
        val blocks = listOf(text(1, "<p>one</p>"), image(2), todo(3, "two"), text(4, ""))
        assertEquals("one\ntwo", deriveWorkspacePlainContent(blocks))
    }

    @Test
    fun hasContent_falseForBlankTextOnly() {
        assertFalse(listOf(text(1, "<p><br></p>"), todo(2, " ")).hasContent())
        assertTrue(listOf(text(1, ""), image(2)).hasContent())
    }

    @Test
    fun todoProgress_countsCheckedOverTotal() {
        val blocks = listOf(todo(1, checked = true), todo(2, checked = true), todo(3)).toEntities(1)
        assertEquals(2 to 3, todoProgress(blocks))
    }

    @Test
    fun todoProgress_noTodos_returnsNull() {
        assertNull(todoProgress(listOf(image(1)).toEntities(1)))
    }

    @Test
    fun restoreBlock_keepsEditsMadeAfterTheRemoval() {
        val afterRemoval = listOf(text(1, "<p>typed later</p>"), todo(4, "new"), text(5, ""))

        val result = afterRemoval.restoreBlock(image(2), index = 1, newKey = newKey)

        assertEquals(listOf(1L, 2L, 4L, 5L), result.keys())
        assertEquals("<p>typed later</p>", result.first().text)
    }

    @Test
    fun restoreBlock_indexBeyondEnd_appendsBeforeTrailingText() {
        val result = listOf(text(1)).restoreBlock(image(2), index = 9, newKey = newKey)

        assertEquals(listOf(1L, 2L), result.keys().take(2))
        assertEquals(WorkspaceBlockType.TEXT, result.last().type)
    }

    @Test
    fun restoreBlock_keyAlreadyPresent_isNoOp() {
        val blocks = listOf(text(1), image(2), text(3))

        assertEquals(blocks, blocks.restoreBlock(image(2), index = 0, newKey = newKey))
    }

    @Test
    fun restoreBlock_secondReminder_isNoOp() {
        val blocks = listOf(text(1), reminder(2), text(3))

        assertEquals(blocks, blocks.restoreBlock(reminder(7), index = 0, newKey = newKey))
    }
}

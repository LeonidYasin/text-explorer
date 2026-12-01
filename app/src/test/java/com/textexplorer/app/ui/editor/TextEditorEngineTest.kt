package com.textexplorer.app.ui.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TextEditorEngineTest {

    @Test
    fun `undo and redo manage snapshots and discard redo branch on new edit`() {
        val manager = UndoRedoManager(maxHistory = 20, mergeWindowMs = 0L)
        manager.reset("v1")
        assertFalse(manager.canUndo)
        assertFalse(manager.canRedo)

        manager.recordChange("v2", 2, 2, nowMs = 1000L, forceNewStep = true)
        manager.recordChange("v3", 2, 2, nowMs = 2000L, forceNewStep = true)
        assertTrue(manager.canUndo)

        val back1 = manager.undo()!!
        assertEquals("v2", back1.text)
        assertTrue(manager.canRedo)

        manager.recordChange("v2_alt", 6, 6, nowMs = 3000L, forceNewStep = true)
        assertFalse(manager.canRedo)
        assertNull(manager.redo())
    }

    @Test
    fun `find and replace helpers work with case sensitivity`() {
        val source = "Foo bar foo BAZ foo"
        val insensitive = TextEditorHelper.findMatches(source, "foo", matchCase = false)
        assertEquals(3, insensitive.size)

        val sensitive = TextEditorHelper.findMatches(source, "foo", matchCase = true)
        assertEquals(2, sensitive.size)

        val (singleReplaced, cursor) = TextEditorHelper.replaceRange(source, sensitive[0], "qux")
        assertEquals("Foo bar qux BAZ foo", singleReplaced)
        assertEquals(11, cursor)

        val (allReplaced, count) = TextEditorHelper.replaceAll(source, "foo", "x", matchCase = false)
        assertEquals(3, count)
        assertEquals("x bar x BAZ x", allReplaced)
    }

    @Test
    fun `computes cursor line column go-to-line and stats`() {
        val text = "first line\nsecond line\nthird"
        val pos = TextEditorHelper.computeCursorPosition(text, 14)
        assertEquals(CursorPosition(line = 2, column = 4), pos)

        assertEquals(0, TextEditorHelper.computeOffsetForLine(text, 1))
        assertEquals(11, TextEditorHelper.computeOffsetForLine(text, 2))
        assertEquals(23, TextEditorHelper.computeOffsetForLine(text, 3))

        val stats = TextEditorHelper.computeStats(text)
        assertEquals(3, stats.lineCount)
        assertEquals(5, stats.wordCount)
        assertEquals(text.length, stats.charCount)
    }
}

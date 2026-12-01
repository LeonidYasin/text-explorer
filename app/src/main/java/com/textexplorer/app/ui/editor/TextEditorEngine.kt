package com.textexplorer.app.ui.editor

data class EditorSnapshot(
    val text: String,
    val selectionStart: Int,
    val selectionEnd: Int,
    val timestampMs: Long
)

data class CursorPosition(
    val line: Int,
    val column: Int
)

data class TextStats(
    val lineCount: Int,
    val wordCount: Int,
    val charCount: Int
)

class UndoRedoManager(
    private val maxHistory: Int = 150,
    private val mergeWindowMs: Long = 700L
) {
    private val history = mutableListOf<EditorSnapshot>()
    private var currentIndex: Int = -1

    val canUndo: Boolean get() = currentIndex > 0
    val canRedo: Boolean get() = currentIndex in 0 until history.lastIndex

    fun reset(initialText: String) {
        history.clear()
        history.add(
            EditorSnapshot(
                text = initialText,
                selectionStart = 0,
                selectionEnd = 0,
                timestampMs = System.currentTimeMillis()
            )
        )
        currentIndex = 0
    }

    fun recordChange(
        newText: String,
        selectionStart: Int,
        selectionEnd: Int,
        nowMs: Long = System.currentTimeMillis(),
        forceNewStep: Boolean = false
    ) {
        if (currentIndex < 0) {
            reset(newText)
            return
        }
        val current = history[currentIndex]
        if (current.text == newText) return

        // Discard redo branch if editing after undo
        if (currentIndex < history.lastIndex) {
            history.subList(currentIndex + 1, history.size).clear()
        }

        val deltaLen = kotlin.math.abs(newText.length - current.text.length)
        val shouldMerge = !forceNewStep &&
            currentIndex > 0 &&
            deltaLen <= 2 &&
            (nowMs - current.timestampMs) <= mergeWindowMs &&
            !newText.endsWith("\n")

        val snapshot = EditorSnapshot(
            text = newText,
            selectionStart = selectionStart.coerceIn(0, newText.length),
            selectionEnd = selectionEnd.coerceIn(0, newText.length),
            timestampMs = nowMs
        )

        if (shouldMerge) {
            history[currentIndex] = snapshot
        } else {
            history.add(snapshot)
            if (history.size > maxHistory) {
                history.removeAt(0)
            }
            currentIndex = history.lastIndex
        }
    }

    fun undo(): EditorSnapshot? {
        if (!canUndo) return null
        currentIndex--
        return history[currentIndex]
    }

    fun redo(): EditorSnapshot? {
        if (!canRedo) return null
        currentIndex++
        return history[currentIndex]
    }
}

object TextEditorHelper {

    fun findMatches(text: String, query: String, matchCase: Boolean): List<IntRange> {
        if (query.isEmpty() || text.isEmpty()) return emptyList()
        val matches = mutableListOf<IntRange>()
        var startIndex = 0
        while (startIndex <= text.length - query.length) {
            val found = text.indexOf(query, startIndex = startIndex, ignoreCase = !matchCase)
            if (found < 0) break
            matches.add(found until (found + query.length))
            startIndex = found + maxOf(1, query.length)
        }
        return matches
    }

    fun replaceRange(text: String, range: IntRange, replacement: String): Pair<String, Int> {
        val safeStart = range.first.coerceIn(0, text.length)
        val safeEnd = (range.last + 1).coerceIn(safeStart, text.length)
        val updated = buildString(text.length - (safeEnd - safeStart) + replacement.length) {
            append(text, 0, safeStart)
            append(replacement)
            append(text, safeEnd, text.length)
        }
        return updated to (safeStart + replacement.length)
    }

    fun replaceAll(
        text: String,
        query: String,
        replacement: String,
        matchCase: Boolean
    ): Pair<String, Int> {
        val matches = findMatches(text, query, matchCase)
        if (matches.isEmpty()) return text to 0
        val sb = StringBuilder(text.length)
        var lastPos = 0
        for (range in matches) {
            sb.append(text, lastPos, range.first)
            sb.append(replacement)
            lastPos = range.last + 1
        }
        sb.append(text, lastPos, text.length)
        return sb.toString() to matches.size
    }

    fun computeCursorPosition(text: String, offset: Int): CursorPosition {
        val clamped = offset.coerceIn(0, text.length)
        var line = 1
        var lastNewline = -1
        for (i in 0 until clamped) {
            if (text[i] == '\n') {
                line++
                lastNewline = i
            }
        }
        val column = clamped - lastNewline
        return CursorPosition(line = line, column = column)
    }

    fun computeOffsetForLine(text: String, targetLine: Int): Int {
        if (targetLine <= 1 || text.isEmpty()) return 0
        var currentLine = 1
        for (i in text.indices) {
            if (text[i] == '\n') {
                currentLine++
                if (currentLine == targetLine) {
                    return (i + 1).coerceAtMost(text.length)
                }
            }
        }
        return text.length
    }

    fun computeStats(text: String): TextStats {
        if (text.isEmpty()) return TextStats(lineCount = 1, wordCount = 0, charCount = 0)
        var lines = 1
        var words = 0
        var inWord = false
        for (ch in text) {
            if (ch == '\n') lines++
            if (ch.isWhitespace()) {
                inWord = false
            } else if (!inWord) {
                inWord = true
                words++
            }
        }
        return TextStats(lineCount = lines, wordCount = words, charCount = text.length)
    }
}

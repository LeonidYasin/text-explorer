package com.textexplorer.app.data.prefs

import android.content.Context
import android.os.Environment
import com.textexplorer.app.data.model.BookmarkItem
import com.textexplorer.app.data.model.ExplorerViewMode
import com.textexplorer.app.data.model.RecentFileItem
import com.textexplorer.app.data.model.SortOption
import com.textexplorer.app.data.model.ThemeMode
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class AppPreferences(context: Context) {

    private val prefs = context.getSharedPreferences("text_explorer_prefs", Context.MODE_PRIVATE)

    var showHiddenFiles: Boolean
        get() = prefs.getBoolean(KEY_SHOW_HIDDEN, true)
        set(value) = prefs.edit().putBoolean(KEY_SHOW_HIDDEN, value).apply()

    var sortOption: SortOption
        get() {
            val raw = prefs.getString(KEY_SORT_OPTION, SortOption.NAME_ASC.name)
            return SortOption.entries.firstOrNull { it.name == raw } ?: SortOption.NAME_ASC
        }
        set(value) = prefs.edit().putString(KEY_SORT_OPTION, value.name).apply()

    var lastDirectory: String
        get() = prefs.getString(KEY_LAST_DIR, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LAST_DIR, value).apply()

    var editorFontSizeSp: Float
        get() = prefs.getFloat(KEY_EDITOR_FONT_SIZE, 14f).coerceIn(11f, 24f)
        set(value) = prefs.edit().putFloat(KEY_EDITOR_FONT_SIZE, value.coerceIn(11f, 24f)).apply()

    var editorMonospace: Boolean
        get() = prefs.getBoolean(KEY_EDITOR_MONOSPACE, true)
        set(value) = prefs.edit().putBoolean(KEY_EDITOR_MONOSPACE, value).apply()

    var editorWordWrap: Boolean
        get() = prefs.getBoolean(KEY_EDITOR_WORD_WRAP, true)
        set(value) = prefs.edit().putBoolean(KEY_EDITOR_WORD_WRAP, value).apply()

    var editorLineNumbers: Boolean
        get() = prefs.getBoolean(KEY_EDITOR_LINE_NUMBERS, true)
        set(value) = prefs.edit().putBoolean(KEY_EDITOR_LINE_NUMBERS, value).apply()

    var editorShowSymbolBar: Boolean
        get() = prefs.getBoolean(KEY_EDITOR_SYMBOL_BAR, true)
        set(value) = prefs.edit().putBoolean(KEY_EDITOR_SYMBOL_BAR, value).apply()

    /** 0f = follow system fontScale; otherwise explicit fontScale in 0.75f..1.35f */
    var uiFontScale: Float
        get() {
            val v = prefs.getFloat(KEY_UI_FONT_SCALE, 0f)
            return if (v <= 0f) 0f else v.coerceIn(0.75f, 1.35f)
        }
        set(value) {
            val saved = if (value <= 0f) 0f else value.coerceIn(0.75f, 1.35f)
            prefs.edit().putFloat(KEY_UI_FONT_SCALE, saved).apply()
        }

    var themeMode: ThemeMode
        get() {
            val raw = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
            return ThemeMode.entries.firstOrNull { it.name == raw } ?: ThemeMode.SYSTEM
        }
        set(value) = prefs.edit().putString(KEY_THEME_MODE, value.name).apply()

    var explorerViewMode: ExplorerViewMode
        get() {
            val raw = prefs.getString(KEY_VIEW_MODE, ExplorerViewMode.LIST.name)
            return ExplorerViewMode.entries.firstOrNull { it.name == raw } ?: ExplorerViewMode.LIST
        }
        set(value) = prefs.edit().putString(KEY_VIEW_MODE, value.name).apply()

    fun getBookmarks(): List<BookmarkItem> {
        val raw = prefs.getString(KEY_BOOKMARKS, null)
        if (raw.isNullOrBlank()) {
            return defaultBookmarks().also { saveBookmarks(it) }
        }
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val name = obj.optString("name")
                    val path = obj.optString("path")
                    if (name.isNotBlank() && path.isNotBlank()) {
                        val isDir = if (obj.has("isDirectory")) {
                            obj.optBoolean("isDirectory", true)
                        } else {
                            File(path).let { !it.exists() || it.isDirectory }
                        }
                        add(BookmarkItem(name = name, path = path, isDirectory = isDir))
                    }
                }
            }
        }.getOrElse { defaultBookmarks() }
    }

    fun saveBookmarks(items: List<BookmarkItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("name", item.name)
                    put("path", item.path)
                    put("isDirectory", item.isDirectory)
                }
            )
        }
        prefs.edit().putString(KEY_BOOKMARKS, arr.toString()).apply()
    }

    fun getRecentFiles(): List<RecentFileItem> {
        val raw = prefs.getString(KEY_RECENT_FILES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val name = obj.optString("name")
                    val path = obj.optString("path")
                    val opened = obj.optLong("lastOpenedMs", 0L)
                    if (name.isNotBlank() && path.isNotBlank()) {
                        add(RecentFileItem(name = name, path = path, lastOpenedMs = opened))
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    fun recordRecentFile(name: String, path: String) {
        val updated = buildList {
            add(RecentFileItem(name = name, path = path, lastOpenedMs = System.currentTimeMillis()))
            addAll(getRecentFiles().filterNot { it.path == path })
        }.take(MAX_RECENT_FILES)

        val arr = JSONArray()
        updated.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("name", item.name)
                    put("path", item.path)
                    put("lastOpenedMs", item.lastOpenedMs)
                }
            )
        }
        prefs.edit().putString(KEY_RECENT_FILES, arr.toString()).apply()
    }

    fun clearRecentFiles() {
        prefs.edit().remove(KEY_RECENT_FILES).apply()
    }

    private fun defaultBookmarks(): List<BookmarkItem> {
        val root = Environment.getExternalStorageDirectory()
        val candidates = listOf(
            BookmarkItem("Внутренняя память", root.absolutePath),
            BookmarkItem("Documents", File(root, "Documents").absolutePath),
            BookmarkItem("Download", File(root, "Download").absolutePath),
            BookmarkItem("AntigravityWorkspace", File(root, "AntigravityWorkspace").absolutePath)
        )
        return candidates.filterIndexed { index, item ->
            index == 0 || File(item.path).exists()
        }
    }

    companion object {
        private const val KEY_SHOW_HIDDEN = "show_hidden_files"
        private const val KEY_SORT_OPTION = "sort_option"
        private const val KEY_LAST_DIR = "last_directory"
        private const val KEY_EDITOR_FONT_SIZE = "editor_font_size"
        private const val KEY_EDITOR_MONOSPACE = "editor_monospace"
        private const val KEY_EDITOR_WORD_WRAP = "editor_word_wrap"
        private const val KEY_EDITOR_LINE_NUMBERS = "editor_line_numbers"
        private const val KEY_EDITOR_SYMBOL_BAR = "editor_symbol_bar"
        private const val KEY_UI_FONT_SCALE = "ui_font_scale"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_VIEW_MODE = "explorer_view_mode"
        private const val KEY_BOOKMARKS = "bookmarks_json"
        private const val KEY_RECENT_FILES = "recent_files_json"
        private const val MAX_RECENT_FILES = 15
    }
}

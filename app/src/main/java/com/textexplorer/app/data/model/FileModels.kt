package com.textexplorer.app.data.model

enum class SortOption(val label: String) {
    NAME_ASC("Имя (А–Я)"),
    NAME_DESC("Имя (Я–А)"),
    MODIFIED_DESC("Сначала новые"),
    MODIFIED_ASC("Сначала старые"),
    SIZE_DESC("Размер (убыв.)"),
    SIZE_ASC("Размер (возр.)"),
    TYPE_ASC("Тип файла")
}

enum class FileFilter(val label: String) {
    ALL("Все"),
    FILES("Только файлы"),
    DIRECTORIES("Папки"),
    TEXT_FILES("Текстовые"),
    HIDDEN_ONLY("Скрытые")
}

enum class ClipboardOperation {
    COPY,
    MOVE
}

enum class ConflictResolution {
    REPLACE,
    SKIP,
    KEEP_BOTH
}

data class TrashItem(
    val id: String,
    val name: String,
    val originalPath: String,
    val trashPath: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val deletedAtMs: Long
)

data class FileEntry(
    val path: String,
    val name: String,
    val isDirectory: Boolean,
    val isHidden: Boolean,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val canRead: Boolean,
    val canWrite: Boolean,
    val extension: String,
    val isLikelyText: Boolean,
    val isApk: Boolean = false,
    val isScript: Boolean = false,
    val isArchive: Boolean = false,
    val isImage: Boolean = false,
    val isVideo: Boolean = false,
    val itemCount: Int? = null
)

enum class ExplorerViewMode(val label: String) {
    LIST("Список"),
    GRID("Сетка")
}

data class FolderStats(
    val totalSizeBytes: Long,
    val fileCount: Int,
    val folderCount: Int
)

data class StorageVolumeInfo(
    val id: String,
    val title: String,
    val path: String,
    val subtitle: String,
    val totalBytes: Long,
    val freeBytes: Long,
    val usedBytes: Long,
    val isPrimary: Boolean,
    val isRemovable: Boolean
)

data class FileClipboard(
    val sourcePaths: List<String>,
    val operation: ClipboardOperation
)

data class BookmarkItem(
    val name: String,
    val path: String,
    val isDirectory: Boolean = true
)

data class RecentFileItem(
    val name: String,
    val path: String,
    val lastOpenedMs: Long
)

enum class ThemeMode(val label: String) {
    SYSTEM("Системная"),
    LIGHT("Светлая"),
    DARK("Тёмная")
}

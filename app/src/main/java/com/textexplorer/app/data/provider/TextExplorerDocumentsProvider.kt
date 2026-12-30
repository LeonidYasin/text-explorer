package com.textexplorer.app.data.provider

import android.content.res.AssetFileDescriptor
import android.database.Cursor
import android.database.MatrixCursor
import android.graphics.Point
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract.Document
import android.provider.DocumentsContract.Root
import android.provider.DocumentsProvider
import android.webkit.MimeTypeMap
import com.textexplorer.app.R
import com.textexplorer.app.data.files.FileRepository
import com.textexplorer.app.data.files.FileTypeDetector
import com.textexplorer.app.data.files.StorageHelper
import com.textexplorer.app.data.files.ThumbnailCache
import com.textexplorer.app.data.prefs.AppPreferences
import java.io.File
import java.io.FileNotFoundException

/**
 * Exposes TextExplorer storage volumes and user bookmarks via Android's Storage Access Framework
 * (DocumentsProvider) so any app using the system file picker can browse/select files (including .dotfiles).
 */
class TextExplorerDocumentsProvider : DocumentsProvider() {

    override fun onCreate(): Boolean = true

    override fun queryRoots(projection: Array<out String>?): Cursor {
        val ctx = context ?: return MatrixCursor(projection ?: DEFAULT_ROOT_PROJECTION)
        val result = MatrixCursor(projection ?: DEFAULT_ROOT_PROJECTION)
        val volumes = StorageHelper.getStorageVolumes(ctx)
        val showBookmarks = true

        for (vol in volumes) {
            if (vol.id == "fs_root") continue
            val rootDir = File(vol.path)
            if (!rootDir.exists() || !rootDir.canRead()) continue

            val title = if (vol.isPrimary) "TextExplorer • Память" else "TextExplorer • ${vol.title}"
            result.newRow().apply {
                add(Root.COLUMN_ROOT_ID, "root:${vol.path}")
                add(Root.COLUMN_DOCUMENT_ID, rootDir.absolutePath)
                add(Root.COLUMN_TITLE, title)
                add(Root.COLUMN_SUMMARY, vol.subtitle)
                add(
                    Root.COLUMN_FLAGS,
                    Root.FLAG_LOCAL_ONLY or
                        Root.FLAG_SUPPORTS_CREATE or
                        Root.FLAG_SUPPORTS_SEARCH or
                        Root.FLAG_SUPPORTS_IS_CHILD
                )
                add(Root.COLUMN_ICON, R.mipmap.ic_launcher)
                if (vol.freeBytes > 0L) {
                    add(Root.COLUMN_AVAILABLE_BYTES, vol.freeBytes)
                }
                add(Root.COLUMN_MIME_TYPES, "*/*")
            }
        }

        if (showBookmarks) {
            result.newRow().apply {
                add(Root.COLUMN_ROOT_ID, ROOT_BOOKMARKS_ID)
                add(Root.COLUMN_DOCUMENT_ID, DOC_BOOKMARKS_ROOT)
                add(Root.COLUMN_TITLE, "TextExplorer • Закладки")
                add(Root.COLUMN_SUMMARY, "Быстрый доступ к закладкам")
                add(
                    Root.COLUMN_FLAGS,
                    Root.FLAG_LOCAL_ONLY or
                        Root.FLAG_SUPPORTS_SEARCH or
                        Root.FLAG_SUPPORTS_IS_CHILD
                )
                add(Root.COLUMN_ICON, R.mipmap.ic_launcher)
                add(Root.COLUMN_MIME_TYPES, "*/*")
            }
        }

        return result
    }

    override fun queryDocument(documentId: String, projection: Array<out String>?): Cursor {
        val result = MatrixCursor(projection ?: DEFAULT_DOCUMENT_PROJECTION)
        if (documentId == DOC_BOOKMARKS_ROOT) {
            result.newRow().apply {
                add(Document.COLUMN_DOCUMENT_ID, DOC_BOOKMARKS_ROOT)
                add(Document.COLUMN_DISPLAY_NAME, "Закладки")
                add(Document.COLUMN_MIME_TYPE, Document.MIME_TYPE_DIR)
                add(Document.COLUMN_FLAGS, 0)
                add(Document.COLUMN_LAST_MODIFIED, System.currentTimeMillis())
                add(Document.COLUMN_SIZE, 0L)
            }
            return result
        }

        val file = resolveFile(documentId)
        includeFile(result, file)
        return result
    }

    override fun queryChildDocuments(
        parentDocumentId: String,
        projection: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        val ctx = context
        val showHidden = ctx?.let { AppPreferences(it).showHiddenFiles } ?: true
        val result = MatrixCursor(projection ?: DEFAULT_DOCUMENT_PROJECTION)

        if (parentDocumentId == DOC_BOOKMARKS_ROOT) {
            val bookmarks = ctx?.let { AppPreferences(it).getBookmarks() }.orEmpty()
            for (bm in bookmarks) {
                val target = File(bm.path)
                if (target.exists() && target.canRead()) {
                    includeFile(result, target, displayNameOverride = bm.name)
                }
            }
            return result
        }

        val dir = resolveFile(parentDocumentId)
        val children = dir.listFiles().orEmpty()
            .filter { showHidden || (!it.name.startsWith(".") && !it.isHidden) }
            .sortedWith(compareByDescending<File> { it.isDirectory }.thenBy(String.CASE_INSENSITIVE_ORDER) { it.name })

        for (child in children) {
            includeFile(result, child)
        }
        return result
    }

    override fun querySearchDocuments(
        rootId: String,
        query: String,
        projection: Array<out String>?
    ): Cursor {
        val ctx = context
        val showHidden = ctx?.let { AppPreferences(it).showHiddenFiles } ?: true
        val result = MatrixCursor(projection ?: DEFAULT_DOCUMENT_PROJECTION)
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return result

        val queue = ArrayDeque<File>()
        if (rootId == ROOT_BOOKMARKS_ID) {
            val bookmarks = ctx?.let { AppPreferences(it).getBookmarks() }.orEmpty()
            bookmarks.map { File(it.path) }.forEach { file ->
                if (file.exists() && file.canRead()) {
                    if (file.name.contains(trimmed, ignoreCase = true)) {
                        includeFile(result, file)
                    }
                    if (file.isDirectory) queue.add(file)
                }
            }
        } else if (rootId.startsWith("root:")) {
            val rootDir = File(rootId.removePrefix("root:"))
            if (rootDir.exists() && rootDir.isDirectory && rootDir.canRead()) {
                queue.add(rootDir)
            }
        }

        var count = 0
        while (queue.isNotEmpty() && count < 120) {
            val current = queue.removeFirst()
            val children = current.listFiles() ?: continue
            for (child in children) {
                val hidden = child.name.startsWith(".") || runCatching { child.isHidden }.getOrDefault(false)
                if (!showHidden && hidden) continue
                if (child.name.contains(trimmed, ignoreCase = true)) {
                    includeFile(result, child)
                    count++
                    if (count >= 120) break
                }
                if (child.isDirectory && child.canRead()) {
                    queue.add(child)
                }
            }
        }
        return result
    }

    override fun isChildDocument(parentDocumentId: String, documentId: String): Boolean {
        if (parentDocumentId == documentId) return true
        if (parentDocumentId == DOC_BOOKMARKS_ROOT) {
            val ctx = context ?: return false
            val docCanon = runCatching { File(documentId).canonicalPath }.getOrDefault(documentId)
            return AppPreferences(ctx).getBookmarks().any { bm ->
                val bmCanon = runCatching { File(bm.path).canonicalPath }.getOrDefault(bm.path)
                docCanon == bmCanon || docCanon.startsWith("$bmCanon${File.separator}")
            }
        }
        val parentCanon = runCatching { File(parentDocumentId).canonicalPath }.getOrNull() ?: return false
        val childCanon = runCatching { File(documentId).canonicalPath }.getOrNull() ?: return false
        return childCanon == parentCanon || childCanon.startsWith("$parentCanon${File.separator}")
    }

    override fun createDocument(parentDocumentId: String, mimeType: String, displayName: String): String {
        val parent = resolveFile(parentDocumentId)
        if (!parent.isDirectory) {
            throw FileNotFoundException("Not a directory: $parentDocumentId")
        }
        val cleanName = displayName.trim().ifEmpty { "untitled" }
        var target = File(parent, cleanName)
        if (target.exists()) {
            val dot = cleanName.lastIndexOf('.')
            val base = if (dot > 0) cleanName.substring(0, dot) else cleanName
            val ext = if (dot > 0) cleanName.substring(dot) else ""
            var i = 1
            while (target.exists()) {
                target = File(parent, "$base ($i)$ext")
                i++
            }
        }
        val created = if (mimeType == Document.MIME_TYPE_DIR) {
            target.mkdir()
        } else {
            target.createNewFile()
        }
        if (!created) {
            throw FileNotFoundException("Failed to create ${target.absolutePath}")
        }
        return target.absolutePath
    }

    override fun renameDocument(documentId: String, displayName: String): String {
        val file = resolveFile(documentId)
        val renamed = FileRepository.renameEntry(file, displayName).getOrElse {
            throw FileNotFoundException(it.message ?: "Rename failed")
        }
        return renamed.absolutePath
    }

    override fun deleteDocument(documentId: String) {
        val file = resolveFile(documentId)
        val deleted = if (file.isDirectory) file.deleteRecursively() else file.delete()
        if (!deleted) {
            throw FileNotFoundException("Failed to delete $documentId")
        }
    }

    override fun openDocument(
        documentId: String,
        mode: String,
        signal: CancellationSignal?
    ): ParcelFileDescriptor {
        val file = resolveFile(documentId)
        val accessMode = ParcelFileDescriptor.parseMode(mode)
        return ParcelFileDescriptor.open(file, accessMode)
    }

    override fun openDocumentThumbnail(
        documentId: String,
        sizeHint: Point?,
        signal: CancellationSignal?
    ): AssetFileDescriptor {
        val ctx = context ?: throw FileNotFoundException("No context")
        val file = resolveFile(documentId)
        val maxSide = listOfNotNull(sizeHint?.x, sizeHint?.y).maxOrNull()?.coerceIn(96, 512) ?: 256
        val thumbFile = ThumbnailCache.writeThumbnailJpeg(ctx, file, maxSide)
            ?: throw FileNotFoundException("No thumbnail available")
        val pfd = ParcelFileDescriptor.open(thumbFile, ParcelFileDescriptor.MODE_READ_ONLY)
        return AssetFileDescriptor(pfd, 0L, AssetFileDescriptor.UNKNOWN_LENGTH)
    }

    private fun resolveFile(documentId: String): File {
        val file = File(documentId)
        if (!file.exists()) {
            throw FileNotFoundException("File not found: $documentId")
        }
        return file
    }

    private fun includeFile(
        result: MatrixCursor,
        file: File,
        displayNameOverride: String? = null
    ) {
        val isDir = file.isDirectory
        val mimeType = if (isDir) {
            Document.MIME_TYPE_DIR
        } else {
            val ext = FileTypeDetector.extractExtension(file.name)
            MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
                ?: StorageHelper.resolveMimeType(file).let { if (it == "*/*") "application/octet-stream" else it }
        }

        var flags = 0
        if (isDir) {
            if (file.canWrite()) {
                flags = flags or Document.FLAG_DIR_SUPPORTS_CREATE or
                    Document.FLAG_SUPPORTS_DELETE or
                    Document.FLAG_SUPPORTS_RENAME
            }
        } else {
            if (file.canWrite()) {
                flags = flags or Document.FLAG_SUPPORTS_WRITE or
                    Document.FLAG_SUPPORTS_DELETE or
                    Document.FLAG_SUPPORTS_RENAME
            }
            if (FileTypeDetector.isImageFile(file.name) ||
                FileTypeDetector.isVideoFile(file.name) ||
                FileTypeDetector.isApkFile(file.name)
            ) {
                flags = flags or Document.FLAG_SUPPORTS_THUMBNAIL
            }
        }

        result.newRow().apply {
            add(Document.COLUMN_DOCUMENT_ID, file.absolutePath)
            add(Document.COLUMN_DISPLAY_NAME, displayNameOverride ?: file.name.ifEmpty { file.absolutePath })
            add(Document.COLUMN_SIZE, if (isDir) 0L else file.length())
            add(Document.COLUMN_MIME_TYPE, mimeType)
            add(Document.COLUMN_LAST_MODIFIED, file.lastModified())
            add(Document.COLUMN_FLAGS, flags)
        }
    }

    companion object {
        private const val ROOT_BOOKMARKS_ID = "bookmarks"
        private const val DOC_BOOKMARKS_ROOT = "__BOOKMARKS_ROOT__"

        private val DEFAULT_ROOT_PROJECTION = arrayOf(
            Root.COLUMN_ROOT_ID,
            Root.COLUMN_MIME_TYPES,
            Root.COLUMN_FLAGS,
            Root.COLUMN_ICON,
            Root.COLUMN_TITLE,
            Root.COLUMN_SUMMARY,
            Root.COLUMN_DOCUMENT_ID,
            Root.COLUMN_AVAILABLE_BYTES
        )

        private val DEFAULT_DOCUMENT_PROJECTION = arrayOf(
            Document.COLUMN_DOCUMENT_ID,
            Document.COLUMN_MIME_TYPE,
            Document.COLUMN_DISPLAY_NAME,
            Document.COLUMN_LAST_MODIFIED,
            Document.COLUMN_FLAGS,
            Document.COLUMN_SIZE
        )
    }
}

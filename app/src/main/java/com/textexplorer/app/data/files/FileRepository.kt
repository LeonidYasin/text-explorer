package com.textexplorer.app.data.files

import com.textexplorer.app.data.archive.ArchiveManager
import com.textexplorer.app.data.model.ClipboardOperation
import com.textexplorer.app.data.model.ConflictResolution
import com.textexplorer.app.data.model.FileEntry
import com.textexplorer.app.data.model.FileFilter
import com.textexplorer.app.data.model.FolderStats
import com.textexplorer.app.data.model.SortOption
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.Files

data class LoadedTextFile(
    val path: String,
    val name: String,
    val text: String,
    val encoding: TextEncoding,
    val lineEnding: LineEnding,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
    val canWrite: Boolean,
    val isHidden: Boolean
)

object FileRepository {

    const val MAX_RECOMMENDED_TEXT_BYTES: Long = 2L * 1024L * 1024L

    fun toFileEntry(file: File): FileEntry {
        val isDir = file.isDirectory
        val name = file.name.ifEmpty { file.absolutePath }
        val isHidden = name.startsWith(".") || runCatching { file.isHidden }.getOrDefault(false)
        val ext = if (isDir) "" else FileTypeDetector.extractExtension(name)
        val childCount = if (isDir && file.canRead()) {
            runCatching { file.list()?.size }.getOrNull()
        } else {
            null
        }
        val isLikelyText = !isDir && FileTypeDetector.isLikelyTextFile(file)
        val isApk = !isDir && FileTypeDetector.isApkFile(name)
        val isScript = !isDir && (FileTypeDetector.isScriptName(name) || (isLikelyText && FileTypeDetector.hasShebang(file)))
        val isArchive = !isDir && ArchiveManager.isArchiveName(name)
        val isImage = !isDir && FileTypeDetector.isImageFile(name)
        val isVideo = !isDir && FileTypeDetector.isVideoFile(name)
        return FileEntry(
            path = file.absolutePath,
            name = name,
            isDirectory = isDir,
            isHidden = isHidden,
            sizeBytes = if (isDir) 0L else file.length(),
            lastModifiedMs = file.lastModified(),
            canRead = file.canRead(),
            canWrite = file.canWrite(),
            extension = ext,
            isLikelyText = isLikelyText,
            isApk = isApk,
            isScript = isScript,
            isArchive = isArchive,
            isImage = isImage,
            isVideo = isVideo,
            itemCount = childCount
        )
    }

    fun listDirectory(
        directory: File,
        showHidden: Boolean,
        sortOption: SortOption,
        filter: FileFilter,
        query: String,
        folderSizes: Map<String, Long> = emptyMap()
    ): Result<List<FileEntry>> = runCatching {
        if (!directory.exists()) {
            throw IOException("Папка не найдена: ${directory.absolutePath}")
        }
        if (!directory.isDirectory) {
            throw IOException("Путь не является папкой: ${directory.absolutePath}")
        }
        if (!directory.canRead()) {
            throw IOException("Нет прав на чтение папки: ${directory.absolutePath}")
        }

        val rawFiles = directory.listFiles()
            ?: throw IOException("Не удалось прочитать содержимое: ${directory.absolutePath}")

        val trimmedQuery = query.trim()
        rawFiles.asSequence()
            .map { toFileEntry(it) }
            .filter { entry ->
                (showHidden || !entry.isHidden) && matchesFilter(entry, filter)
            }
            .filter { entry ->
                trimmedQuery.isEmpty() || entry.name.contains(trimmedQuery, ignoreCase = true)
            }
            .sortedWith(entryComparator(sortOption, folderSizes))
            .toList()
    }

    fun searchRecursive(
        rootDirectory: File,
        query: String,
        showHidden: Boolean,
        sortOption: SortOption = SortOption.NAME_ASC,
        filter: FileFilter = FileFilter.ALL,
        folderSizes: Map<String, Long> = emptyMap(),
        maxResults: Int = 300
    ): Result<List<FileEntry>> = runCatching {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@runCatching emptyList()
        if (!rootDirectory.exists() || !rootDirectory.isDirectory) {
            throw IOException("Папка для поиска недоступна")
        }

        val results = mutableListOf<FileEntry>()
        val queue = ArrayDeque<File>()
        queue.add(rootDirectory)

        while (queue.isNotEmpty() && results.size < maxResults) {
            val current = queue.removeFirst()
            val children = current.listFiles() ?: continue
            for (child in children) {
                val entry = toFileEntry(child)
                if (!showHidden && entry.isHidden) continue
                if (matchesFilter(entry, filter) && entry.name.contains(trimmed, ignoreCase = true)) {
                    results.add(entry)
                    if (results.size >= maxResults) break
                }
                if (child.isDirectory && child.canRead()) {
                    queue.add(child)
                }
            }
        }
        results.sortedWith(entryComparator(sortOption, folderSizes))
    }

    private fun matchesFilter(entry: FileEntry, filter: FileFilter): Boolean = when (filter) {
        FileFilter.ALL -> true
        FileFilter.FILES -> !entry.isDirectory
        FileFilter.DIRECTORIES -> entry.isDirectory
        FileFilter.TEXT_FILES -> !entry.isDirectory && entry.isLikelyText
        FileFilter.HIDDEN_ONLY -> entry.isHidden
    }

    fun validateEntryName(name: String): String? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return "Имя не может быть пустым"
        if (trimmed == "." || trimmed == "..") return "Недопустимое имя файла"
        if (trimmed.contains('/') || trimmed.contains('\\') || trimmed.contains('\u0000')) {
            return "Имя не должно содержать / или \\"
        }
        return null
    }

    fun createFile(
        parentDirectory: File,
        fileName: String,
        initialContent: String = ""
    ): Result<File> = runCatching {
        val validationError = validateEntryName(fileName)
        if (validationError != null) throw IllegalArgumentException(validationError)
        val trimmed = fileName.trim()
        val target = File(parentDirectory, trimmed)
        if (target.exists()) {
            throw IOException("Файл или папка «$trimmed» уже существует")
        }
        if (!target.createNewFile()) {
            throw IOException("Не удалось создать файл «$trimmed»")
        }
        if (initialContent.isNotEmpty()) {
            target.writeText(initialContent, Charsets.UTF_8)
        }
        target
    }

    fun createDirectory(parentDirectory: File, folderName: String): Result<File> = runCatching {
        val validationError = validateEntryName(folderName)
        if (validationError != null) throw IllegalArgumentException(validationError)
        val trimmed = folderName.trim()
        val target = File(parentDirectory, trimmed)
        if (target.exists()) {
            throw IOException("Папка или файл «$trimmed» уже существует")
        }
        if (!target.mkdir()) {
            throw IOException("Не удалось создать папку «$trimmed»")
        }
        target
    }

    fun renameEntry(source: File, newName: String): Result<File> = runCatching {
        val validationError = validateEntryName(newName)
        if (validationError != null) throw IllegalArgumentException(validationError)
        val trimmed = newName.trim()
        val parent = source.parentFile ?: throw IOException("Нет родительской папки")
        val target = File(parent, trimmed)
        if (target.absolutePath == source.absolutePath) return@runCatching source
        if (target.exists()) {
            throw IOException("Элемент с именем «$trimmed» уже существует")
        }
        if (!source.renameTo(target)) {
            throw IOException("Не удалось переименовать «${source.name}»")
        }
        target
    }

    fun deleteEntries(files: List<File>): Result<Int> = runCatching {
        var deletedCount = 0
        for (file in files) {
            if (!file.exists()) continue
            val ok = if (file.isDirectory) file.deleteRecursively() else file.delete()
            if (!ok) {
                throw IOException("Не удалось удалить «${file.name}»")
            }
            deletedCount++
        }
        deletedCount
    }

    fun duplicateFile(source: File): Result<File> = runCatching {
        if (!source.exists()) throw IOException("Файл не найден")
        val parent = source.parentFile ?: throw IOException("Нет родительской папки")
        val target = generateUniqueTarget(parent, source.name)
        if (source.isDirectory) {
            copyDirectoryRecursively(source, target)
        } else {
            copySingleFile(source, target)
        }
        target
    }

    enum class CopyMoveOutcome {
        COPIED,
        MOVED,
        SKIPPED
    }

    fun copyOrMove(
        sources: List<File>,
        destinationDir: File,
        operation: ClipboardOperation,
        conflictResolution: ConflictResolution = ConflictResolution.KEEP_BOTH
    ): Result<Int> = runCatching {
        if (!destinationDir.exists() || !destinationDir.isDirectory) {
            throw IOException("Целевая папка не найдена")
        }
        if (!destinationDir.canWrite()) {
            throw IOException("Нет прав на запись в целевую папку")
        }

        var processed = 0
        for (source in sources) {
            val outcome = copyOrMoveSingle(
                source = source,
                destinationDir = destinationDir,
                operation = operation,
                conflictResolution = conflictResolution
            ).getOrThrow()
            if (outcome != CopyMoveOutcome.SKIPPED) {
                processed++
            }
        }
        if (processed == 0 && operation == ClipboardOperation.MOVE && sources.isNotEmpty() && conflictResolution != ConflictResolution.SKIP) {
            throw IOException("Объекты уже находятся в этой папке — выберите другую")
        }
        processed
    }

    fun copyOrMoveSingle(
        source: File,
        destinationDir: File,
        operation: ClipboardOperation,
        conflictResolution: ConflictResolution = ConflictResolution.KEEP_BOTH
    ): Result<CopyMoveOutcome> = runCatching {
        if (!destinationDir.exists() || !destinationDir.isDirectory) {
            throw IOException("Целевая папка не найдена")
        }
        if (!destinationDir.canWrite()) {
            throw IOException("Нет прав на запись в целевую папку")
        }
        if (!source.exists()) {
            throw IOException("Источник не найден: ${source.name}")
        }

        val destCanonical = destinationDir.canonicalPath
        val srcCanonical = source.canonicalPath
        if (source.isDirectory &&
            (destCanonical == srcCanonical || destCanonical.startsWith("$srcCanonical${File.separator}"))
        ) {
            throw IOException("Нельзя ${if (operation == ClipboardOperation.COPY) "копировать" else "переместить"} папку «${source.name}» внутрь самой себя")
        }

        val rawTarget = File(destinationDir, source.name)
        val sameLocation = source.parentFile?.canonicalPath == destCanonical
        if (operation == ClipboardOperation.MOVE && sameLocation) {
            return@runCatching CopyMoveOutcome.SKIPPED
        }

        val target = if (rawTarget.exists()) {
            when (conflictResolution) {
                ConflictResolution.SKIP -> return@runCatching CopyMoveOutcome.SKIPPED
                ConflictResolution.KEEP_BOTH -> generateUniqueTarget(destinationDir, source.name)
                ConflictResolution.REPLACE -> rawTarget
            }
        } else {
            rawTarget
        }

        val replaceExisting = target.exists() && conflictResolution == ConflictResolution.REPLACE
        when (operation) {
            ClipboardOperation.COPY -> {
                copyFileOrDirectory(source, target, overwriteExisting = replaceExisting)
                CopyMoveOutcome.COPIED
            }
            ClipboardOperation.MOVE -> {
                if (replaceExisting) {
                    if (source.isDirectory && target.isDirectory) {
                        copyDirectoryRecursively(source, target, overwriteExisting = true)
                        if (!source.deleteRecursively()) {
                            throw IOException("Скопировано, но не удалось удалить исходную папку «${source.name}»")
                        }
                    } else {
                        val cleared = if (target.isDirectory) target.deleteRecursively() else target.delete()
                        if (!cleared) {
                            throw IOException("Не удалось заменить «${target.name}»")
                        }
                        if (!source.renameTo(target)) {
                            copyFileOrDirectory(source, target, overwriteExisting = true)
                            val deleted = if (source.isDirectory) source.deleteRecursively() else source.delete()
                            if (!deleted) {
                                throw IOException("Скопировано, но не удалось удалить «${source.name}»")
                            }
                        }
                    }
                } else if (!source.renameTo(target)) {
                    copyFileOrDirectory(source, target, overwriteExisting = false)
                    val deleted = if (source.isDirectory) source.deleteRecursively() else source.delete()
                    if (!deleted) {
                        throw IOException("Скопировано, но не удалось удалить «${source.name}»")
                    }
                }
                CopyMoveOutcome.MOVED
            }
        }
    }

    fun readTextFile(
        file: File,
        forcedEncoding: TextEncoding? = null
    ): Result<LoadedTextFile> = runCatching {
        if (!file.exists() || !file.isFile) {
            throw IOException("Файл не найден: ${file.absolutePath}")
        }
        if (!file.canRead()) {
            throw IOException("Нет прав на чтение файла: ${file.name}")
        }
        val bytes = file.readBytes()
        val decoded = FileTypeDetector.decodeBytes(bytes, forcedEncoding)
        LoadedTextFile(
            path = file.absolutePath,
            name = file.name,
            text = decoded.text,
            encoding = decoded.encoding,
            lineEnding = decoded.lineEnding,
            sizeBytes = file.length(),
            lastModifiedMs = file.lastModified(),
            canWrite = file.canWrite(),
            isHidden = file.name.startsWith(".") || runCatching { file.isHidden }.getOrDefault(false)
        )
    }

    fun writeTextFile(
        file: File,
        content: String,
        encoding: TextEncoding,
        lineEnding: LineEnding
    ): Result<Unit> = runCatching {
        val parent = file.parentFile
        if (parent != null && !parent.exists()) {
            parent.mkdirs()
        }
        val bytes = FileTypeDetector.encodeText(content, encoding, lineEnding)
        FileOutputStream(file, false).use { out ->
            out.write(bytes)
            out.flush()
            runCatching { out.fd.sync() }
        }
    }

    fun generateUniqueTarget(parent: File, originalName: String): File {
        val isDotOnly = originalName.startsWith(".") && originalName.indexOf('.', 1) == -1
        val dotIndex = if (isDotOnly) -1 else originalName.lastIndexOf('.')
        val base = if (dotIndex > 0) originalName.substring(0, dotIndex) else originalName
        val ext = if (dotIndex > 0) originalName.substring(dotIndex) else ""

        var index = 1
        while (true) {
            val suffix = if (index == 1) " (копия)" else " (копия $index)"
            val candidate = File(parent, "$base$suffix$ext")
            if (!candidate.exists()) return candidate
            index++
        }
    }

    internal fun copyFileOrDirectory(
        source: File,
        target: File,
        overwriteExisting: Boolean = false
    ) {
        if (source.isDirectory) {
            if (overwriteExisting && target.exists() && target.isFile && !target.delete()) {
                throw IOException("Не удалось заменить файл «${target.name}»")
            }
            copyDirectoryRecursively(source, target, overwriteExisting)
        } else {
            if (overwriteExisting && target.exists() && target.isDirectory && !target.deleteRecursively()) {
                throw IOException("Не удалось заменить папку «${target.name}»")
            }
            copySingleFile(source, target)
        }
    }

    private fun copySingleFile(source: File, target: File) {
        FileInputStream(source).use { input ->
            FileOutputStream(target, false).use { output ->
                input.copyTo(output)
                output.flush()
            }
        }
        runCatching { target.setLastModified(source.lastModified()) }
    }

    private fun copyDirectoryRecursively(
        sourceDir: File,
        targetDir: File,
        overwriteExisting: Boolean = false
    ) {
        if (!targetDir.exists() && !targetDir.mkdirs()) {
            throw IOException("Не удалось создать папку ${targetDir.name}")
        }
        val children = sourceDir.listFiles() ?: return
        for (child in children) {
            val childTarget = File(targetDir, child.name)
            if (child.isDirectory) {
                copyDirectoryRecursively(child, childTarget, overwriteExisting)
            } else {
                if (overwriteExisting && childTarget.exists() && childTarget.isDirectory) {
                    childTarget.deleteRecursively()
                }
                copySingleFile(child, childTarget)
            }
        }
    }

    fun sortEntries(
        entries: List<FileEntry>,
        sortOption: SortOption,
        folderSizes: Map<String, Long> = emptyMap()
    ): List<FileEntry> = entries.sortedWith(entryComparator(sortOption, folderSizes))

    private fun entryComparator(
        sortOption: SortOption,
        folderSizes: Map<String, Long> = emptyMap()
    ): Comparator<FileEntry> {
        val dirFirst = compareByDescending<FileEntry> { it.isDirectory }
        val nameAsc = Comparator<FileEntry> { a, b -> compareNamesNaturally(a.name, b.name) }
        val secondary: Comparator<FileEntry> = when (sortOption) {
            SortOption.NAME_ASC -> nameAsc
            SortOption.NAME_DESC -> nameAsc.reversed()
            SortOption.MODIFIED_DESC -> compareByDescending<FileEntry> { it.lastModifiedMs }.then(nameAsc)
            SortOption.MODIFIED_ASC -> compareBy<FileEntry> { it.lastModifiedMs }.then(nameAsc)
            SortOption.SIZE_DESC -> compareByDescending<FileEntry> {
                if (it.isDirectory) (folderSizes[it.path] ?: -1L) else it.sizeBytes
            }.then(nameAsc)
            SortOption.SIZE_ASC -> compareBy<FileEntry> {
                if (it.isDirectory) (folderSizes[it.path] ?: Long.MAX_VALUE) else it.sizeBytes
            }.then(nameAsc)
            SortOption.TYPE_ASC -> compareBy<FileEntry, String>(String.CASE_INSENSITIVE_ORDER) { it.extension }
                .then(nameAsc)
        }
        return dirFirst.then(secondary)
    }

    /** Natural case-insensitive file name comparator so "file2" precedes "file10". */
    internal fun compareNamesNaturally(a: String, b: String): Int {
        var i = 0
        var j = 0
        val lenA = a.length
        val lenB = b.length
        while (i < lenA && j < lenB) {
            val ca = a[i]
            val cb = b[j]
            if (ca in '0'..'9' && cb in '0'..'9') {
                var startA = i
                var startB = j
                while (i < lenA && a[i] in '0'..'9') i++
                while (j < lenB && b[j] in '0'..'9') j++
                val rawLenA = i - startA
                val rawLenB = j - startB
                while (startA < i && a[startA] == '0') startA++
                while (startB < j && b[startB] == '0') startB++
                val sigLenA = i - startA
                val sigLenB = j - startB
                if (sigLenA != sigLenB) return sigLenA - sigLenB
                for (k in 0 until sigLenA) {
                    val d = a[startA + k] - b[startB + k]
                    if (d != 0) return d
                }
                if (rawLenA != rawLenB) return rawLenA - rawLenB
            } else {
                val la = ca.uppercaseChar().lowercaseChar()
                val lb = cb.uppercaseChar().lowercaseChar()
                if (la != lb) return la.compareTo(lb)
                i++
                j++
            }
        }
        return (lenA - i) - (lenB - j)
    }

    fun computeFolderStats(directory: File): Result<FolderStats> = runCatching {
        if (!directory.exists() || !directory.isDirectory) {
            throw IOException("Папка не найдена: ${directory.absolutePath}")
        }
        var totalSize = 0L
        var fileCount = 0
        var folderCount = 0

        val queue = ArrayDeque<File>()
        queue.add(directory)

        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            val children = current.listFiles() ?: continue
            for (child in children) {
                val isSymlink = runCatching { Files.isSymbolicLink(child.toPath()) }.getOrDefault(false)
                if (isSymlink) continue
                if (child.isDirectory) {
                    folderCount++
                    if (child.canRead()) queue.add(child)
                } else {
                    fileCount++
                    totalSize += child.length()
                }
            }
        }
        FolderStats(
            totalSizeBytes = totalSize,
            fileCount = fileCount,
            folderCount = folderCount
        )
    }
}

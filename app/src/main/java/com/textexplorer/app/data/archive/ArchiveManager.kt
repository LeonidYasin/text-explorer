package com.textexplorer.app.data.archive

import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.zip.GZIPInputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
import java.util.zip.ZipOutputStream

enum class ArchiveFormat(val label: String) {
    ZIP("ZIP"),
    TAR("TAR"),
    TAR_GZ("TAR.GZ"),
    GZ("GZIP")
}

data class ArchiveEntry(
    val path: String,
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val compressedSizeBytes: Long,
    val lastModifiedMs: Long
)

data class ArchiveFolderItem(
    val path: String,
    val name: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val compressedSizeBytes: Long,
    val lastModifiedMs: Long,
    val itemCount: Int
)

data class ExtractResult(
    val filesExtracted: Int,
    val dirsCreated: Int,
    val destinationPath: String
)

object ArchiveManager {

    private val zipExtensions = setOf(
        "zip", "jar", "apk", "aab", "aar", "epub", "cbz", "docx", "xlsx", "pptx", "odt"
    )

    fun detectFormat(fileName: String): ArchiveFormat? {
        val lower = fileName.lowercase()
        return when {
            lower.endsWith(".tar.gz") || lower.endsWith(".tgz") -> ArchiveFormat.TAR_GZ
            lower.endsWith(".tar") -> ArchiveFormat.TAR
            lower.endsWith(".gz") -> ArchiveFormat.GZ
            else -> {
                val dot = lower.lastIndexOf('.')
                val ext = if (dot > 0 && dot < lower.length - 1) lower.substring(dot + 1) else ""
                if (ext in zipExtensions) ArchiveFormat.ZIP else null
            }
        }
    }

    fun isArchiveName(fileName: String): Boolean = detectFormat(fileName) != null

    fun stripArchiveExtension(fileName: String): String {
        val lower = fileName.lowercase()
        val stripped = when {
            lower.endsWith(".tar.gz") -> fileName.dropLast(7)
            lower.endsWith(".tgz") -> fileName.dropLast(4)
            lower.endsWith(".tar") -> fileName.dropLast(4)
            lower.endsWith(".gz") -> fileName.dropLast(3)
            else -> {
                val dot = fileName.lastIndexOf('.')
                if (dot > 0) fileName.substring(0, dot) else fileName
            }
        }
        return stripped.ifBlank { "${fileName}_extracted" }
    }

    fun normalizeArchivePath(rawPath: String): String {
        val unified = rawPath.replace('\\', '/')
        val segments = unified.split('/')
            .filter { it.isNotEmpty() && it != "." }
        if (segments.any { it == ".." }) {
            throw SecurityException("Небезопасный путь в архиве: $rawPath")
        }
        return segments.joinToString("/")
    }

    fun listEntries(archiveFile: File): Result<List<ArchiveEntry>> = runCatching {
        if (!archiveFile.exists() || !archiveFile.isFile) {
            throw IOException("Архив не найден: ${archiveFile.name}")
        }
        val format = detectFormat(archiveFile.name)
            ?: throw IOException("Неподдерживаемый формат архива: ${archiveFile.name}")

        when (format) {
            ArchiveFormat.ZIP -> listZipEntries(archiveFile)
            ArchiveFormat.TAR -> FileInputStream(archiveFile).use { listTarEntries(BufferedInputStream(it)) }
            ArchiveFormat.TAR_GZ -> FileInputStream(archiveFile).use { fis ->
                GZIPInputStream(BufferedInputStream(fis)).use { listTarEntries(BufferedInputStream(it)) }
            }
            ArchiveFormat.GZ -> {
                val innerName = stripArchiveExtension(archiveFile.name)
                listOf(
                    ArchiveEntry(
                        path = innerName,
                        name = innerName,
                        isDirectory = false,
                        sizeBytes = -1L,
                        compressedSizeBytes = archiveFile.length(),
                        lastModifiedMs = archiveFile.lastModified()
                    )
                )
            }
        }
    }

    fun listFolder(
        allEntries: List<ArchiveEntry>,
        currentFolder: String,
        query: String = ""
    ): List<ArchiveFolderItem> {
        val cleanFolder = if (currentFolder.isBlank()) "" else normalizeArchivePath(currentFolder)
        val prefix = if (cleanFolder.isEmpty()) "" else "$cleanFolder/"
        val trimmedQuery = query.trim()

        if (trimmedQuery.isNotEmpty()) {
            return allEntries
                .filter { entry ->
                    (prefix.isEmpty() || entry.path.startsWith(prefix)) &&
                        entry.name.contains(trimmedQuery, ignoreCase = true)
                }
                .map { entry ->
                    ArchiveFolderItem(
                        path = entry.path,
                        name = entry.path.removePrefix(prefix),
                        isDirectory = entry.isDirectory,
                        sizeBytes = entry.sizeBytes.coerceAtLeast(0L),
                        compressedSizeBytes = entry.compressedSizeBytes,
                        lastModifiedMs = entry.lastModifiedMs,
                        itemCount = 0
                    )
                }
                .sortedWith(folderItemComparator)
        }

        val dirs = linkedMapOf<String, MutableList<ArchiveEntry>>()
        val directFiles = mutableListOf<ArchiveFolderItem>()

        for (entry in allEntries) {
            if (entry.path.isEmpty()) continue
            if (prefix.isNotEmpty() && !entry.path.startsWith(prefix)) continue

            val rel = entry.path.removePrefix(prefix)
            if (rel.isEmpty()) continue

            val slashIdx = rel.indexOf('/')
            if (slashIdx >= 0) {
                val childDirName = rel.substring(0, slashIdx)
                val childDirPath = if (prefix.isEmpty()) childDirName else "$prefix$childDirName"
                dirs.getOrPut(childDirPath) { mutableListOf() }.add(entry)
            } else if (entry.isDirectory) {
                dirs.getOrPut(entry.path) { mutableListOf() }
            } else {
                directFiles.add(
                    ArchiveFolderItem(
                        path = entry.path,
                        name = rel,
                        isDirectory = false,
                        sizeBytes = entry.sizeBytes.coerceAtLeast(0L),
                        compressedSizeBytes = entry.compressedSizeBytes,
                        lastModifiedMs = entry.lastModifiedMs,
                        itemCount = 0
                    )
                )
            }
        }

        val dirItems = dirs.map { (dirPath, descendants) ->
            val dirName = dirPath.substringAfterLast('/')
            val fileDescendants = descendants.filter { !it.isDirectory }
            val totalSize = fileDescendants.sumOf { it.sizeBytes.coerceAtLeast(0L) }
            val totalCompressed = fileDescendants
                .map { it.compressedSizeBytes }
                .filter { it >= 0L }
                .sum()
                .let { if (fileDescendants.any { d -> d.compressedSizeBytes >= 0L }) it else -1L }
            val latestMod = descendants.maxOfOrNull { it.lastModifiedMs } ?: 0L
            ArchiveFolderItem(
                path = dirPath,
                name = dirName,
                isDirectory = true,
                sizeBytes = totalSize,
                compressedSizeBytes = totalCompressed,
                lastModifiedMs = latestMod,
                itemCount = fileDescendants.size
            )
        }

        return (dirItems + directFiles).sortedWith(folderItemComparator)
    }

    fun readEntryBytes(
        archiveFile: File,
        entryPath: String,
        maxBytes: Int = 512 * 1024
    ): Result<ByteArray> = runCatching {
        val targetNorm = normalizeArchivePath(entryPath)
        val format = detectFormat(archiveFile.name)
            ?: throw IOException("Неподдерживаемый формат архива")

        when (format) {
            ArchiveFormat.ZIP -> {
                ZipFile(archiveFile).use { zip ->
                    val entry = findZipEntry(zip, targetNorm)
                        ?: throw IOException("Файл не найден в архиве: $targetNorm")
                    if (entry.isDirectory) throw IOException("Выбрана папка, а не файл")
                    zip.getInputStream(entry).use { input ->
                        readUpTo(input, maxBytes)
                    }
                }
            }
            ArchiveFormat.TAR -> FileInputStream(archiveFile).use { fis ->
                readTarEntryBytes(BufferedInputStream(fis), targetNorm, maxBytes)
            }
            ArchiveFormat.TAR_GZ -> FileInputStream(archiveFile).use { fis ->
                GZIPInputStream(BufferedInputStream(fis)).use { gzis ->
                    readTarEntryBytes(BufferedInputStream(gzis), targetNorm, maxBytes)
                }
            }
            ArchiveFormat.GZ -> {
                FileInputStream(archiveFile).use { fis ->
                    GZIPInputStream(BufferedInputStream(fis)).use { gzis ->
                        readUpTo(gzis, maxBytes)
                    }
                }
            }
        }
    }

    fun extractAll(
        archiveFile: File,
        destinationDir: File,
        onProgress: ((Int, String) -> Unit)? = null
    ): Result<ExtractResult> = extractInternal(
        archiveFile = archiveFile,
        selectedPaths = null,
        destinationDir = destinationDir,
        stripPrefix = "",
        onProgress = onProgress
    )

    fun extractSelected(
        archiveFile: File,
        selectedPaths: Set<String>,
        destinationDir: File,
        stripPrefix: String = "",
        onProgress: ((Int, String) -> Unit)? = null
    ): Result<ExtractResult> {
        if (selectedPaths.isEmpty()) {
            return Result.failure(IllegalArgumentException("Не выбраны файлы или папки для распаковки"))
        }
        val normalizedSet = selectedPaths.map { normalizeArchivePath(it) }.toSet()
        val normalizedStrip = if (stripPrefix.isBlank()) "" else normalizeArchivePath(stripPrefix)
        return extractInternal(
            archiveFile = archiveFile,
            selectedPaths = normalizedSet,
            destinationDir = destinationDir,
            stripPrefix = normalizedStrip,
            onProgress = onProgress
        )
    }

    fun createZipArchive(sources: List<File>, outputZipFile: File): Result<Int> = runCatching {
        if (sources.isEmpty()) throw IllegalArgumentException("Нет выбранных файлов для архивации")
        val parent = outputZipFile.parentFile
        if (parent != null && !parent.exists()) parent.mkdirs()

        var fileCount = 0
        ZipOutputStream(FileOutputStream(outputZipFile).buffered()).use { zos ->
            for (source in sources) {
                if (!source.exists()) continue
                fileCount += addFileToZip(zos, source, source.name)
            }
        }
        fileCount
    }

    private fun addFileToZip(zos: ZipOutputStream, file: File, entryPath: String): Int {
        if (file.isDirectory) {
            val dirEntryName = if (entryPath.endsWith("/")) entryPath else "$entryPath/"
            val entry = ZipEntry(dirEntryName).apply { time = file.lastModified() }
            zos.putNextEntry(entry)
            zos.closeEntry()
            var count = 0
            val children = file.listFiles() ?: emptyArray()
            for (child in children) {
                count += addFileToZip(zos, child, "$entryPath/${child.name}")
            }
            return count
        } else {
            val entry = ZipEntry(entryPath).apply {
                time = file.lastModified()
                size = file.length()
            }
            zos.putNextEntry(entry)
            FileInputStream(file).use { input ->
                input.copyTo(zos)
            }
            zos.closeEntry()
            return 1
        }
    }

    private fun extractInternal(
        archiveFile: File,
        selectedPaths: Set<String>?,
        destinationDir: File,
        stripPrefix: String,
        onProgress: ((Int, String) -> Unit)?
    ): Result<ExtractResult> = runCatching {
        if (!archiveFile.exists() || !archiveFile.isFile) {
            throw IOException("Архив не найден: ${archiveFile.name}")
        }
        if (!destinationDir.exists() && !destinationDir.mkdirs()) {
            throw IOException("Не удалось создать папку: ${destinationDir.absolutePath}")
        }
        val destCanonical = destinationDir.canonicalFile
        val format = detectFormat(archiveFile.name)
            ?: throw IOException("Неподдерживаемый формат архива")

        var filesExtracted = 0
        var dirsCreated = 0

        fun matchesSelection(normPath: String): Boolean {
            if (selectedPaths == null) return true
            return selectedPaths.any { sel ->
                normPath == sel || normPath.startsWith("$sel/")
            }
        }

        fun relativeOutPath(normPath: String): String {
            if (stripPrefix.isEmpty()) return normPath
            val prefixSlash = "$stripPrefix/"
            return if (normPath.startsWith(prefixSlash)) {
                normPath.removePrefix(prefixSlash)
            } else {
                normPath
            }
        }

        when (format) {
            ArchiveFormat.ZIP -> {
                ZipFile(archiveFile).use { zip ->
                    val entries = zip.entries()
                    while (entries.hasMoreElements()) {
                        val entry = entries.nextElement()
                        val normPath = normalizeArchivePath(entry.name)
                        if (normPath.isEmpty() || !matchesSelection(normPath)) continue

                        val relOut = relativeOutPath(normPath)
                        if (relOut.isEmpty()) continue
                        val target = safeResolve(destCanonical, relOut)

                        if (entry.isDirectory) {
                            if (target.mkdirs()) dirsCreated++
                        } else {
                            target.parentFile?.let { p -> if (!p.exists() && p.mkdirs()) dirsCreated++ }
                            zip.getInputStream(entry).use { input ->
                                FileOutputStream(target).use { output ->
                                    input.copyTo(output)
                                }
                            }
                            if (entry.time > 0) runCatching { target.setLastModified(entry.time) }
                            filesExtracted++
                            onProgress?.invoke(filesExtracted, relOut)
                        }
                    }
                }
            }
            ArchiveFormat.TAR -> {
                FileInputStream(archiveFile).use { fis ->
                    val res = extractTarStream(
                        BufferedInputStream(fis),
                        destCanonical,
                        selectedPaths,
                        stripPrefix,
                        onProgress
                    )
                    filesExtracted = res.first
                    dirsCreated = res.second
                }
            }
            ArchiveFormat.TAR_GZ -> {
                FileInputStream(archiveFile).use { fis ->
                    GZIPInputStream(BufferedInputStream(fis)).use { gzis ->
                        val res = extractTarStream(
                            BufferedInputStream(gzis),
                            destCanonical,
                            selectedPaths,
                            stripPrefix,
                            onProgress
                        )
                        filesExtracted = res.first
                        dirsCreated = res.second
                    }
                }
            }
            ArchiveFormat.GZ -> {
                val innerName = stripArchiveExtension(archiveFile.name)
                if (matchesSelection(innerName)) {
                    val target = safeResolve(destCanonical, innerName)
                    target.parentFile?.let { p -> if (!p.exists() && p.mkdirs()) dirsCreated++ }
                    FileInputStream(archiveFile).use { fis ->
                        GZIPInputStream(BufferedInputStream(fis)).use { gzis ->
                            FileOutputStream(target).use { output ->
                                gzis.copyTo(output)
                            }
                        }
                    }
                    filesExtracted = 1
                    onProgress?.invoke(1, innerName)
                }
            }
        }

        ExtractResult(
            filesExtracted = filesExtracted,
            dirsCreated = dirsCreated,
            destinationPath = destCanonical.absolutePath
        )
    }

    private fun listZipEntries(archiveFile: File): List<ArchiveEntry> {
        return ZipFile(archiveFile).use { zip ->
            val result = mutableListOf<ArchiveEntry>()
            val entries = zip.entries()
            while (entries.hasMoreElements()) {
                val entry = entries.nextElement()
                val normPath = runCatching { normalizeArchivePath(entry.name) }.getOrNull() ?: continue
                if (normPath.isEmpty()) continue
                result.add(
                    ArchiveEntry(
                        path = normPath,
                        name = normPath.substringAfterLast('/'),
                        isDirectory = entry.isDirectory,
                        sizeBytes = entry.size,
                        compressedSizeBytes = entry.compressedSize,
                        lastModifiedMs = entry.time
                    )
                )
            }
            result
        }
    }

    private fun findZipEntry(zip: ZipFile, targetNorm: String): ZipEntry? {
        zip.getEntry(targetNorm)?.let { return it }
        val entries = zip.entries()
        while (entries.hasMoreElements()) {
            val e = entries.nextElement()
            val norm = runCatching { normalizeArchivePath(e.name) }.getOrNull()
            if (norm == targetNorm) return e
        }
        return null
    }

    private fun listTarEntries(input: InputStream): List<ArchiveEntry> {
        val result = mutableListOf<ArchiveEntry>()
        iterateTarStream(input) { header, _ ->
            if (!header.isLink && header.path.isNotEmpty()) {
                result.add(
                    ArchiveEntry(
                        path = header.path,
                        name = header.path.substringAfterLast('/'),
                        isDirectory = header.isDirectory,
                        sizeBytes = header.size,
                        compressedSizeBytes = -1L,
                        lastModifiedMs = header.mtimeMs
                    )
                )
            }
            true
        }
        return result
    }

    private fun readTarEntryBytes(
        input: InputStream,
        targetNorm: String,
        maxBytes: Int
    ): ByteArray {
        var foundBytes: ByteArray? = null
        iterateTarStream(input) { header, payloadStream ->
            if (!header.isLink && header.path == targetNorm) {
                if (header.isDirectory) throw IOException("Выбрана папка, а не файл")
                foundBytes = readUpTo(payloadStream, maxBytes)
                false
            } else {
                true
            }
        }
        return foundBytes ?: throw IOException("Файл не найден в архиве: $targetNorm")
    }

    private fun extractTarStream(
        input: InputStream,
        destCanonical: File,
        selectedPaths: Set<String>?,
        stripPrefix: String,
        onProgress: ((Int, String) -> Unit)?
    ): Pair<Int, Int> {
        var filesExtracted = 0
        var dirsCreated = 0
        val prefixSlash = if (stripPrefix.isEmpty()) "" else "$stripPrefix/"

        iterateTarStream(input) { header, payloadStream ->
            if (header.isLink || header.path.isEmpty()) return@iterateTarStream true
            val matches = selectedPaths == null || selectedPaths.any { sel ->
                header.path == sel || header.path.startsWith("$sel/")
            }
            if (!matches) return@iterateTarStream true

            val relOut = if (prefixSlash.isNotEmpty() && header.path.startsWith(prefixSlash)) {
                header.path.removePrefix(prefixSlash)
            } else {
                header.path
            }
            if (relOut.isEmpty()) return@iterateTarStream true

            val target = safeResolve(destCanonical, relOut)
            if (header.isDirectory) {
                if (target.mkdirs()) dirsCreated++
            } else {
                target.parentFile?.let { p -> if (!p.exists() && p.mkdirs()) dirsCreated++ }
                FileOutputStream(target).use { out ->
                    copyExact(payloadStream, out, header.size)
                }
                if (header.mtimeMs > 0) runCatching { target.setLastModified(header.mtimeMs) }
                filesExtracted++
                onProgress?.invoke(filesExtracted, relOut)
            }
            true
        }

        return filesExtracted to dirsCreated
    }

    private data class TarParsedHeader(
        val path: String,
        val size: Long,
        val mtimeMs: Long,
        val isDirectory: Boolean,
        val isLink: Boolean
    )

    private fun iterateTarStream(
        input: InputStream,
        onEntry: (TarParsedHeader, InputStream) -> Boolean
    ) {
        val headerBuf = ByteArray(512)
        var pendingLongName: String? = null
        var pendingPaxPath: String? = null

        while (true) {
            val read = readFully(input, headerBuf)
            if (read < 512 || isZeroBlock(headerBuf)) break

            val typeFlag = headerBuf[156].toInt().toChar()
            val size = parseTarNumber(headerBuf, 124, 12)
            val mtimeSec = parseTarNumber(headerBuf, 136, 12)

            if (typeFlag == 'L') {
                val nameBytes = readExactBytes(input, size)
                skipPadding(input, size)
                pendingLongName = String(nameBytes, StandardCharsets.UTF_8).trimEnd('\u0000', '\n')
                continue
            }

            if (typeFlag == 'x' || typeFlag == 'g') {
                val paxBytes = readExactBytes(input, size)
                skipPadding(input, size)
                if (typeFlag == 'x') {
                    parsePaxPath(paxBytes)?.let { pendingPaxPath = it }
                }
                continue
            }

            val rawName = pendingPaxPath ?: pendingLongName ?: parseTarName(headerBuf)
            pendingLongName = null
            pendingPaxPath = null

            val normPath = runCatching { normalizeArchivePath(rawName) }.getOrNull() ?: ""
            val isDir = typeFlag == '5' || rawName.endsWith("/")
            val isLink = typeFlag == '1' || typeFlag == '2'

            val limitedStream = BoundedInputStream(input, size)
            val shouldContinue = onEntry(
                TarParsedHeader(
                    path = normPath,
                    size = size,
                    mtimeMs = mtimeSec * 1000L,
                    isDirectory = isDir,
                    isLink = isLink
                ),
                limitedStream
            )
            if (!shouldContinue) break

            val remaining = limitedStream.remaining
            if (remaining > 0) skipFully(input, remaining)
            skipPadding(input, size)
        }
    }

    private fun parseTarName(header: ByteArray): String {
        val namePart = extractCString(header, 0, 100)
        val prefixPart = extractCString(header, 345, 155)
        return if (prefixPart.isNotEmpty()) "$prefixPart/$namePart" else namePart
    }

    private fun extractCString(buf: ByteArray, offset: Int, length: Int): String {
        var end = offset
        val limit = (offset + length).coerceAtMost(buf.size)
        while (end < limit && buf[end] != 0.toByte()) end++
        return String(buf, offset, end - offset, StandardCharsets.UTF_8)
    }

    private fun parseTarNumber(buf: ByteArray, offset: Int, length: Int): Long {
        if ((buf[offset].toInt() and 0x80) != 0) {
            var value = 0L
            for (i in 1 until length) {
                value = (value shl 8) or (buf[offset + i].toLong() and 0xFFL)
            }
            return value
        }
        val raw = extractCString(buf, offset, length).trim()
        if (raw.isEmpty()) return 0L
        return raw.toLongOrNull(8) ?: 0L
    }

    private fun parsePaxPath(paxBytes: ByteArray): String? {
        val text = String(paxBytes, StandardCharsets.UTF_8)
        for (line in text.lineSequence()) {
            val spaceIdx = line.indexOf(' ')
            if (spaceIdx <= 0) continue
            val rest = line.substring(spaceIdx + 1)
            if (rest.startsWith("path=")) {
                return rest.removePrefix("path=")
            }
        }
        return null
    }

    private fun isZeroBlock(buf: ByteArray): Boolean = buf.all { it == 0.toByte() }

    private fun readFully(input: InputStream, buf: ByteArray): Int {
        var total = 0
        while (total < buf.size) {
            val n = input.read(buf, total, buf.size - total)
            if (n <= 0) break
            total += n
        }
        return total
    }

    private fun readExactBytes(input: InputStream, size: Long): ByteArray {
        val safeLen = size.coerceIn(0L, 1024L * 1024L).toInt()
        val buf = ByteArray(safeLen)
        readFully(input, buf)
        if (size > safeLen) skipFully(input, size - safeLen)
        return buf
    }

    private fun skipPadding(input: InputStream, size: Long) {
        val rem = (512L - (size % 512L)) % 512L
        if (rem > 0) skipFully(input, rem)
    }

    private fun skipFully(input: InputStream, bytesToSkip: Long) {
        var remaining = bytesToSkip
        val scratch = ByteArray(4096)
        while (remaining > 0) {
            val toRead = minOf(remaining, scratch.size.toLong()).toInt()
            val n = input.read(scratch, 0, toRead)
            if (n <= 0) break
            remaining -= n
        }
    }

    private fun copyExact(input: InputStream, output: FileOutputStream, size: Long) {
        var remaining = size
        val buf = ByteArray(8192)
        while (remaining > 0) {
            val toRead = minOf(remaining, buf.size.toLong()).toInt()
            val n = input.read(buf, 0, toRead)
            if (n <= 0) break
            output.write(buf, 0, n)
            remaining -= n
        }
    }

    private fun readUpTo(input: InputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (total < maxBytes) {
            val toRead = minOf(buf.size, maxBytes - total)
            val n = input.read(buf, 0, toRead)
            if (n <= 0) break
            out.write(buf, 0, n)
            total += n
        }
        return out.toByteArray()
    }

    private fun safeResolve(destCanonical: File, relativePath: String): File {
        val candidate = File(destCanonical, relativePath).canonicalFile
        val rootPrefix = destCanonical.path.trimEnd(File.separatorChar) + File.separator
        if (candidate.path != destCanonical.path && !candidate.path.startsWith(rootPrefix)) {
            throw SecurityException("Путь выходит за пределы папки назначения: $relativePath")
        }
        return candidate
    }

    private class BoundedInputStream(
        private val delegate: InputStream,
        length: Long
    ) : InputStream() {
        var remaining: Long = length
            private set

        override fun read(): Int {
            if (remaining <= 0) return -1
            val b = delegate.read()
            if (b >= 0) remaining--
            return b
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (remaining <= 0) return -1
            val toRead = minOf(len.toLong(), remaining).toInt()
            val n = delegate.read(b, off, toRead)
            if (n > 0) remaining -= n
            return n
        }
    }

    private val folderItemComparator = compareByDescending<ArchiveFolderItem> { it.isDirectory }
        .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
}

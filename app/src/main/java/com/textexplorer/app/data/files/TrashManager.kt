package com.textexplorer.app.data.files

import android.content.Context
import com.textexplorer.app.data.model.TrashItem
import java.io.File
import java.io.IOException
import java.util.Base64
import java.util.UUID

/**
 * Manages a reversible recycle bin (.TextExplorerTrash) with JSON metadata for original paths.
 */
class TrashManager(
    private val trashRootDir: File,
    private val indexFile: File
) {

    @Synchronized
    fun listItems(): List<TrashItem> {
        val loaded = readIndex()
        val existing = loaded.filter { File(it.trashPath).exists() }
        if (existing.size != loaded.size) {
            writeIndex(existing)
        }
        return existing.sortedByDescending { it.deletedAtMs }
    }

    @Synchronized
    fun totalSizeBytes(): Long = listItems().sumOf { it.sizeBytes.coerceAtLeast(0L) }

    fun isInsideTrash(path: String): Boolean {
        val trashCanon = runCatching { trashRootDir.canonicalPath }.getOrDefault(trashRootDir.absolutePath)
        val candidateCanon = runCatching { File(path).canonicalPath }.getOrDefault(path)
        return candidateCanon == trashCanon || candidateCanon.startsWith("$trashCanon${File.separator}")
    }

    @Synchronized
    fun moveToTrash(files: List<File>): Result<Int> = runCatching {
        ensureTrashDirs()
        val current = listItems().toMutableList()
        var movedCount = 0
        val itemsRoot = File(trashRootDir, "items")

        for (source in files) {
            if (!source.exists()) continue
            if (isInsideTrash(source.absolutePath)) {
                throw IOException("Объект «${source.name}» уже находится в корзине")
            }

            val id = "${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
            val wrapperDir = File(itemsRoot, id)
            if (!wrapperDir.exists() && !wrapperDir.mkdirs()) {
                throw IOException("Не удалось подготовить папку корзины для «${source.name}»")
            }
            val dest = File(wrapperDir, source.name)
            val byteSize = if (source.isDirectory) {
                FileRepository.computeFolderStats(source).getOrNull()?.totalSizeBytes ?: 0L
            } else {
                source.length()
            }

            if (!source.renameTo(dest)) {
                FileRepository.copyFileOrDirectory(source, dest, overwriteExisting = true)
                val deletedOrig = if (source.isDirectory) source.deleteRecursively() else source.delete()
                if (!deletedOrig) {
                    throw IOException("Скопировано в корзину, но не удалось удалить оригинал «${source.name}»")
                }
            }

            current.add(
                TrashItem(
                    id = id,
                    name = source.name.ifEmpty { dest.name },
                    originalPath = source.absolutePath,
                    trashPath = dest.absolutePath,
                    isDirectory = dest.isDirectory,
                    sizeBytes = byteSize,
                    deletedAtMs = System.currentTimeMillis()
                )
            )
            movedCount++
        }

        writeIndex(current)
        movedCount
    }

    @Synchronized
    fun restoreItems(itemIds: Collection<String>): Result<Int> = runCatching {
        if (itemIds.isEmpty()) return@runCatching 0
        val idSet = itemIds.toSet()
        val current = listItems().toMutableList()
        val toRestore = current.filter { it.id in idSet }
        if (toRestore.isEmpty()) return@runCatching 0

        var restoredCount = 0
        for (item in toRestore) {
            val trashedFile = File(item.trashPath)
            if (!trashedFile.exists()) {
                current.removeAll { it.id == item.id }
                continue
            }

            val origFile = File(item.originalPath)
            val parentDir = origFile.parentFile ?: File(trashRootDir.parent ?: "/")
            if (!parentDir.exists() && !parentDir.mkdirs()) {
                throw IOException("Не удалось создать папку восстановления: ${parentDir.absolutePath}")
            }

            val finalTarget = if (origFile.exists()) {
                FileRepository.generateUniqueTarget(parentDir, item.name)
            } else {
                origFile
            }

            if (!trashedFile.renameTo(finalTarget)) {
                FileRepository.copyFileOrDirectory(trashedFile, finalTarget, overwriteExisting = true)
                val deleted = if (trashedFile.isDirectory) trashedFile.deleteRecursively() else trashedFile.delete()
                if (!deleted) {
                    throw IOException("Восстановлено, но не удалось очистить корзину для «${item.name}»")
                }
            }

            trashedFile.parentFile?.let { wrapper ->
                if (wrapper.parentFile?.absolutePath == File(trashRootDir, "items").absolutePath) {
                    wrapper.deleteRecursively()
                }
            }
            current.removeAll { it.id == item.id }
            restoredCount++
        }

        writeIndex(current)
        restoredCount
    }

    @Synchronized
    fun deletePermanently(itemIds: Collection<String>): Result<Int> = runCatching {
        if (itemIds.isEmpty()) return@runCatching 0
        val idSet = itemIds.toSet()
        val current = listItems().toMutableList()
        val targets = current.filter { it.id in idSet }
        var removedCount = 0
        val itemsRootPath = File(trashRootDir, "items").absolutePath

        for (item in targets) {
            val file = File(item.trashPath)
            if (file.exists()) {
                val ok = if (file.isDirectory) file.deleteRecursively() else file.delete()
                if (!ok) throw IOException("Не удалось удалить «${item.name}» из корзины")
            }
            file.parentFile?.let { wrapper ->
                if (wrapper.parentFile?.absolutePath == itemsRootPath) {
                    wrapper.deleteRecursively()
                }
            }
            current.removeAll { it.id == item.id }
            removedCount++
        }

        writeIndex(current)
        removedCount
    }

    @Synchronized
    fun emptyTrash(): Result<Int> = runCatching {
        val current = listItems()
        val count = current.size
        val itemsRoot = File(trashRootDir, "items")
        if (itemsRoot.exists() && !itemsRoot.deleteRecursively()) {
            throw IOException("Не удалось полностью очистить папку корзины")
        }
        itemsRoot.mkdirs()
        writeIndex(emptyList())
        count
    }

    private fun ensureTrashDirs() {
        if (!trashRootDir.exists() && !trashRootDir.mkdirs()) {
            throw IOException("Не удалось создать корзину")
        }
        val itemsRoot = File(trashRootDir, "items")
        if (!itemsRoot.exists() && !itemsRoot.mkdirs()) {
            throw IOException("Не удалось создать каталог корзины")
        }
        val nomedia = File(trashRootDir, ".nomedia")
        if (!nomedia.exists()) {
            runCatching { nomedia.createNewFile() }
        }
    }

    private fun readIndex(): List<TrashItem> {
        if (!indexFile.exists()) return emptyList()
        return runCatching {
            val decoder = Base64.getDecoder()
            indexFile.readLines(Charsets.UTF_8)
                .filter { it.isNotBlank() }
                .mapNotNull { line ->
                    val parts = line.split('\t')
                    if (parts.size < 7) return@mapNotNull null
                    val id = String(decoder.decode(parts[0]), Charsets.UTF_8)
                    val name = String(decoder.decode(parts[1]), Charsets.UTF_8)
                    val originalPath = String(decoder.decode(parts[2]), Charsets.UTF_8)
                    val trashPath = String(decoder.decode(parts[3]), Charsets.UTF_8)
                    val isDir = parts[4] == "1"
                    val sizeBytes = parts[5].toLongOrNull() ?: 0L
                    val deletedAtMs = parts[6].toLongOrNull() ?: 0L
                    if (id.isNotBlank() && trashPath.isNotBlank()) {
                        TrashItem(
                            id = id,
                            name = name.ifBlank { File(trashPath).name },
                            originalPath = originalPath,
                            trashPath = trashPath,
                            isDirectory = isDir,
                            sizeBytes = sizeBytes,
                            deletedAtMs = deletedAtMs
                        )
                    } else {
                        null
                    }
                }
        }.getOrDefault(emptyList())
    }

    private fun writeIndex(items: List<TrashItem>) {
        indexFile.parentFile?.mkdirs()
        val encoder = Base64.getEncoder()
        fun enc(s: String): String = encoder.encodeToString(s.toByteArray(Charsets.UTF_8))
        val content = items.joinToString("\n") { item ->
            listOf(
                enc(item.id),
                enc(item.name),
                enc(item.originalPath),
                enc(item.trashPath),
                if (item.isDirectory) "1" else "0",
                item.sizeBytes.toString(),
                item.deletedAtMs.toString()
            ).joinToString("\t")
        }
        indexFile.writeText(content, Charsets.UTF_8)
    }

    companion object {
        fun create(context: Context): TrashManager {
            val primary = StorageHelper.getPrimaryRoot()
            val primaryCandidate = File(primary, ".TextExplorerTrash")
            val trashRoot = if (primary.exists() && primary.canWrite()) {
                primaryCandidate
            } else {
                File(context.filesDir, ".TextExplorerTrash")
            }
            val indexFile = File(context.filesDir, "trash_index.tsv")
            return TrashManager(trashRootDir = trashRoot, indexFile = indexFile)
        }
    }
}

package com.textexplorer.app.data.files

import com.textexplorer.app.data.model.ClipboardOperation
import com.textexplorer.app.data.model.ConflictResolution
import com.textexplorer.app.data.model.FileFilter
import com.textexplorer.app.data.model.SortOption
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FileRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `lists hidden files when enabled and hides when disabled`() {
        val root = tempFolder.root
        File(root, "readme.txt").writeText("hello")
        File(root, ".env").writeText("KEY=VAL")
        File(root, ".hidden_dir").mkdir()

        val withHidden = FileRepository.listDirectory(
            directory = root,
            showHidden = true,
            sortOption = SortOption.NAME_ASC,
            filter = FileFilter.ALL,
            query = ""
        ).getOrThrow()

        assertEquals(3, withHidden.size)
        assertTrue(withHidden.any { it.name == ".env" && it.isHidden })
        assertTrue(withHidden.any { it.name == ".hidden_dir" && it.isDirectory && it.isHidden })

        val withoutHidden = FileRepository.listDirectory(
            directory = root,
            showHidden = false,
            sortOption = SortOption.NAME_ASC,
            filter = FileFilter.ALL,
            query = ""
        ).getOrThrow()

        assertEquals(1, withoutHidden.size)
        assertEquals("readme.txt", withoutHidden[0].name)

        val hiddenOnly = FileRepository.listDirectory(
            directory = root,
            showHidden = true,
            sortOption = SortOption.NAME_ASC,
            filter = FileFilter.HIDDEN_ONLY,
            query = ""
        ).getOrThrow()

        assertEquals(2, hiddenOnly.size)
    }

    @Test
    fun `creates renames duplicates and deletes hidden files`() {
        val root = tempFolder.root
        val created = FileRepository.createFile(root, ".gitignore", "*.log\n").getOrThrow()
        assertTrue(created.exists())
        assertEquals(".gitignore", created.name)

        val copy = FileRepository.duplicateFile(created).getOrThrow()
        assertEquals(".gitignore (копия)", copy.name)
        assertEquals("*.log\n", copy.readText())

        val renamed = FileRepository.renameEntry(copy, ".env.local").getOrThrow()
        assertEquals(".env.local", renamed.name)
        assertFalse(copy.exists())

        val deletedCount = FileRepository.deleteEntries(listOf(created, renamed)).getOrThrow()
        assertEquals(2, deletedCount)
        assertFalse(created.exists())
        assertFalse(renamed.exists())
    }

    @Test
    fun `copies and moves folders while preventing self-nesting`() {
        val root = tempFolder.root
        val srcDir = FileRepository.createDirectory(root, ".config").getOrThrow()
        FileRepository.createFile(srcDir, "app.conf", "theme=dark").getOrThrow()
        val destDir = FileRepository.createDirectory(root, "backup").getOrThrow()

        val copied = FileRepository.copyOrMove(
            sources = listOf(srcDir),
            destinationDir = destDir,
            operation = ClipboardOperation.COPY
        ).getOrThrow()
        assertEquals(1, copied)
        assertTrue(File(destDir, ".config/app.conf").exists())
        assertTrue(srcDir.exists())

        val nestedFail = FileRepository.copyOrMove(
            sources = listOf(srcDir),
            destinationDir = srcDir,
            operation = ClipboardOperation.MOVE
        )
        assertTrue(nestedFail.isFailure)
    }

    @Test
    fun `recursive search finds files in hidden subfolders`() {
        val root = tempFolder.root
        val hiddenSub = File(root, ".secret/nested").apply { mkdirs() }
        File(hiddenSub, ".token").writeText("abc")

        val found = FileRepository.searchRecursive(
            rootDirectory = root,
            query = "token",
            showHidden = true
        ).getOrThrow()

        assertEquals(1, found.size)
        assertEquals(".token", found[0].name)

        val notFound = FileRepository.searchRecursive(
            rootDirectory = root,
            query = "token",
            showHidden = false
        ).getOrThrow()

        assertTrue(notFound.isEmpty())
    }

    @Test
    fun `reads and writes text file preserving encoding and line endings`() {
        val file = File(tempFolder.root, ".env")
        FileRepository.writeTextFile(
            file = file,
            content = "HOST=localhost\nPORT=8080",
            encoding = TextEncoding.UTF_8,
            lineEnding = LineEnding.CRLF
        ).getOrThrow()

        val loaded = FileRepository.readTextFile(file).getOrThrow()
        assertEquals(TextEncoding.UTF_8, loaded.encoding)
        assertEquals(LineEnding.CRLF, loaded.lineEnding)
        assertEquals("HOST=localhost\nPORT=8080", loaded.text)
    }

    @Test
    fun `computes recursive folder stats including hidden files`() {
        val root = tempFolder.newFolder("stats_root")
        val sub = File(root, ".hidden_sub").apply { mkdir() }
        File(root, "a.txt").writeBytes(ByteArray(100))
        File(sub, ".env").writeBytes(ByteArray(250))

        val stats = FileRepository.computeFolderStats(root).getOrThrow()
        assertEquals(350L, stats.totalSizeBytes)
        assertEquals(2, stats.fileCount)
        assertEquals(1, stats.folderCount)
    }

    @Test
    fun `sorts folders by computed content size`() {
        val root = tempFolder.newFolder("sort_root")
        val smallDir = File(root, "small_dir").apply { mkdir() }
        val bigDir = File(root, "big_dir").apply { mkdir() }
        val emptyDir = File(root, "empty_dir").apply { mkdir() }

        File(smallDir, "s.bin").writeBytes(ByteArray(100))
        File(bigDir, "b.bin").writeBytes(ByteArray(5000))

        val folderSizes = mapOf(
            smallDir.absolutePath to FileRepository.computeFolderStats(smallDir).getOrThrow().totalSizeBytes,
            bigDir.absolutePath to FileRepository.computeFolderStats(bigDir).getOrThrow().totalSizeBytes,
            emptyDir.absolutePath to FileRepository.computeFolderStats(emptyDir).getOrThrow().totalSizeBytes
        )

        val desc = FileRepository.listDirectory(
            directory = root,
            showHidden = true,
            sortOption = SortOption.SIZE_DESC,
            filter = FileFilter.ALL,
            query = "",
            folderSizes = folderSizes
        ).getOrThrow()
        assertEquals(listOf("big_dir", "small_dir", "empty_dir"), desc.map { it.name })

        val asc = FileRepository.sortEntries(desc, SortOption.SIZE_ASC, folderSizes)
        assertEquals(listOf("empty_dir", "small_dir", "big_dir"), asc.map { it.name })
    }

    @Test
    fun `filters files only without folders and sorts naturally`() {
        val root = tempFolder.newFolder("files_only_root")
        File(root, "subdir").mkdir()
        File(root, ".hidden_dir").mkdir()
        File(root, "file10.txt").writeText("10")
        File(root, "file2.txt").writeText("2")
        File(root, ".env").writeText("A=1")
        File(root, "photo.bin").writeBytes(ByteArray(12))

        val filesOnly = FileRepository.listDirectory(
            directory = root,
            showHidden = true,
            sortOption = SortOption.NAME_ASC,
            filter = FileFilter.FILES,
            query = ""
        ).getOrThrow()

        assertTrue(filesOnly.none { it.isDirectory })
        assertEquals(listOf(".env", "file2.txt", "file10.txt", "photo.bin"), filesOnly.map { it.name })

        val filesOnlyNoHidden = FileRepository.listDirectory(
            directory = root,
            showHidden = false,
            sortOption = SortOption.NAME_DESC,
            filter = FileFilter.FILES,
            query = ""
        ).getOrThrow()

        assertEquals(listOf("photo.bin", "file10.txt", "file2.txt"), filesOnlyNoHidden.map { it.name })
    }

    @Test
    fun `recursive search respects filter and sort option and prevents same folder move`() {
        val root = tempFolder.newFolder("search_sort_root")
        val sub = File(root, "log_dir").apply { mkdir() }
        val smallFile = File(root, "app_log_small.txt").apply { writeBytes(ByteArray(10)) }
        val bigFile = File(sub, "app_log_big.bin").apply { writeBytes(ByteArray(200)) }

        val filesSortedBySizeDesc = FileRepository.searchRecursive(
            rootDirectory = root,
            query = "log",
            showHidden = true,
            sortOption = SortOption.SIZE_DESC,
            filter = FileFilter.FILES
        ).getOrThrow()

        assertEquals(listOf("app_log_big.bin", "app_log_small.txt"), filesSortedBySizeDesc.map { it.name })

        val sameDirMove = FileRepository.copyOrMove(
            sources = listOf(smallFile),
            destinationDir = root,
            operation = ClipboardOperation.MOVE
        )
        assertTrue(sameDirMove.isFailure)
        assertTrue(smallFile.exists())
        assertTrue(bigFile.exists())
    }

    @Test
    fun `handles copy and move conflicts with replace skip and keep both`() {
        val root = tempFolder.newFolder("conflicts_root")
        val srcDir = File(root, "src").apply { mkdir() }
        val dstDir = File(root, "dst").apply { mkdir() }

        val srcReplace = File(srcDir, "a.txt").apply { writeText("new_a") }
        val dstA = File(dstDir, "a.txt").apply { writeText("old_a") }

        val srcSkip = File(srcDir, "b.txt").apply { writeText("new_b") }
        val dstB = File(dstDir, "b.txt").apply { writeText("old_b") }

        val srcRename = File(srcDir, "c.txt").apply { writeText("new_c") }
        val dstC = File(dstDir, "c.txt").apply { writeText("old_c") }

        val replaceOut = FileRepository.copyOrMoveSingle(
            source = srcReplace,
            destinationDir = dstDir,
            operation = ClipboardOperation.COPY,
            conflictResolution = ConflictResolution.REPLACE
        ).getOrThrow()
        assertEquals(FileRepository.CopyMoveOutcome.COPIED, replaceOut)
        assertEquals("new_a", dstA.readText())

        val skipOut = FileRepository.copyOrMoveSingle(
            source = srcSkip,
            destinationDir = dstDir,
            operation = ClipboardOperation.MOVE,
            conflictResolution = ConflictResolution.SKIP
        ).getOrThrow()
        assertEquals(FileRepository.CopyMoveOutcome.SKIPPED, skipOut)
        assertEquals("old_b", dstB.readText())
        assertTrue(srcSkip.exists())

        val renameOut = FileRepository.copyOrMoveSingle(
            source = srcRename,
            destinationDir = dstDir,
            operation = ClipboardOperation.MOVE,
            conflictResolution = ConflictResolution.KEEP_BOTH
        ).getOrThrow()
        assertEquals(FileRepository.CopyMoveOutcome.MOVED, renameOut)
        assertEquals("old_c", dstC.readText())
        assertFalse(srcRename.exists())
        val copyTarget = File(dstDir, "c (копия).txt")
        assertTrue(copyTarget.exists())
        assertEquals("new_c", copyTarget.readText())
    }
}

package com.textexplorer.app.data.files

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class TrashManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `moves files and folders to trash creates nomedia and restores safely`() {
        val workspace = tempFolder.newFolder("workspace")
        val trashRoot = File(tempFolder.root, ".TextExplorerTrash")
        val indexFile = File(tempFolder.root, "trash_index.json")
        val manager = TrashManager(trashRoot, indexFile)

        val secretFile = File(workspace, ".env").apply { writeText("SECRET=123") }
        val folder = File(workspace, "notes_dir").apply { mkdir() }
        File(folder, "todo.md").writeText("- item")

        val trashed = manager.moveToTrash(listOf(secretFile, folder)).getOrThrow()
        assertEquals(2, trashed)
        assertFalse(secretFile.exists())
        assertFalse(folder.exists())
        assertTrue(File(trashRoot, ".nomedia").exists())

        val listed = manager.listItems()
        assertEquals(2, listed.size)
        assertEquals(10L + 6L, manager.totalSizeBytes())

        // Simulate collision at original path before restoring .env
        File(workspace, ".env").writeText("NEW=456")
        val envItem = listed.first { it.name == ".env" }
        val dirItem = listed.first { it.name == "notes_dir" }

        val restoredCount = manager.restoreItems(listOf(envItem.id, dirItem.id)).getOrThrow()
        assertEquals(2, restoredCount)
        assertTrue(File(workspace, ".env").exists())
        assertEquals("NEW=456", File(workspace, ".env").readText())
        val uniqueRestored = File(workspace, ".env (копия)")
        assertTrue(uniqueRestored.exists())
        assertEquals("SECRET=123", uniqueRestored.readText())
        assertTrue(File(workspace, "notes_dir/todo.md").exists())
        assertTrue(manager.listItems().isEmpty())
    }

    @Test
    fun `deletes items permanently and empties trash`() {
        val workspace = tempFolder.newFolder("workspace2")
        val trashRoot = File(tempFolder.root, ".TextExplorerTrash2")
        val indexFile = File(tempFolder.root, "trash_index2.json")
        val manager = TrashManager(trashRoot, indexFile)

        val f1 = File(workspace, "a.txt").apply { writeText("aaa") }
        val f2 = File(workspace, "b.txt").apply { writeText("bbb") }
        val f3 = File(workspace, "c.txt").apply { writeText("ccc") }

        manager.moveToTrash(listOf(f1, f2, f3)).getOrThrow()
        val items = manager.listItems()
        assertEquals(3, items.size)

        val permDeleted = manager.deletePermanently(listOf(items.first().id)).getOrThrow()
        assertEquals(1, permDeleted)
        assertEquals(2, manager.listItems().size)

        val emptied = manager.emptyTrash().getOrThrow()
        assertEquals(2, emptied)
        assertTrue(manager.listItems().isEmpty())
        assertEquals(0L, manager.totalSizeBytes())
    }
}

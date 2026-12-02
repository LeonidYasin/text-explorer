package com.textexplorer.app.data.archive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.GZIPOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ArchiveManagerTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `detects supported archive formats and strips extensions`() {
        assertEquals(ArchiveFormat.ZIP, ArchiveManager.detectFormat("test.zip"))
        assertEquals(ArchiveFormat.ZIP, ArchiveManager.detectFormat("app.APK"))
        assertEquals(ArchiveFormat.TAR, ArchiveManager.detectFormat("src.tar"))
        assertEquals(ArchiveFormat.TAR_GZ, ArchiveManager.detectFormat("backup.tar.gz"))
        assertEquals(ArchiveFormat.TAR_GZ, ArchiveManager.detectFormat("backup.tgz"))
        assertEquals(ArchiveFormat.GZ, ArchiveManager.detectFormat("notes.txt.gz"))

        assertEquals("backup", ArchiveManager.stripArchiveExtension("backup.tar.gz"))
        assertEquals("notes.txt", ArchiveManager.stripArchiveExtension("notes.txt.gz"))
        assertEquals("app", ArchiveManager.stripArchiveExtension("app.zip"))
    }

    @Test
    fun `creates lists previews and selectively extracts zip including hidden files`() {
        val srcRoot = tempFolder.newFolder("src")
        val subDir = File(srcRoot, "docs").apply { mkdir() }
        File(subDir, "guide.md").writeText("# Guide\nHello")
        File(subDir, ".env").writeText("SECRET=123")
        File(srcRoot, "root.txt").writeText("root content")

        val zipFile = File(tempFolder.root, "bundle.zip")
        val packed = ArchiveManager.createZipArchive(listOf(subDir, File(srcRoot, "root.txt")), zipFile).getOrThrow()
        assertEquals(3, packed)

        val entries = ArchiveManager.listEntries(zipFile).getOrThrow()
        val rootItems = ArchiveManager.listFolder(entries, "")
        assertEquals(2, rootItems.size)
        assertTrue(rootItems[0].isDirectory)
        assertEquals("docs", rootItems[0].name)
        assertEquals(2, rootItems[0].itemCount)

        val preview = ArchiveManager.readEntryBytes(zipFile, "docs/.env").getOrThrow()
        assertEquals("SECRET=123", String(preview, StandardCharsets.UTF_8))

        // Selective extraction of only docs/.env relative to "docs"
        val partialOut = tempFolder.newFolder("partial")
        val partialRes = ArchiveManager.extractSelected(
            archiveFile = zipFile,
            selectedPaths = setOf("docs/.env"),
            destinationDir = partialOut,
            stripPrefix = "docs"
        ).getOrThrow()
        assertEquals(1, partialRes.filesExtracted)
        assertTrue(File(partialOut, ".env").exists())
        assertFalse(File(partialOut, "root.txt").exists())

        // Full extraction
        val fullOut = tempFolder.newFolder("full")
        val fullRes = ArchiveManager.extractAll(zipFile, fullOut).getOrThrow()
        assertEquals(3, fullRes.filesExtracted)
        assertTrue(File(fullOut, "docs/guide.md").exists())
        assertTrue(File(fullOut, "docs/.env").exists())
        assertTrue(File(fullOut, "root.txt").exists())
    }

    @Test
    fun `rejects zip slip path traversal`() {
        val evilZip = File(tempFolder.root, "evil.zip")
        ZipOutputStream(FileOutputStream(evilZip)).use { zos ->
            zos.putNextEntry(ZipEntry("../../outside.txt"))
            zos.write("bad".toByteArray())
            zos.closeEntry()
        }
        val outDir = tempFolder.newFolder("safe_out")
        val res = ArchiveManager.extractAll(evilZip, outDir)
        assertTrue(res.isFailure)
        assertFalse(File(tempFolder.root, "outside.txt").exists())
    }

    @Test
    fun `reads and extracts tar gz and gz archives`() {
        // Build minimal POSIX ustar tar.gz in memory
        val tarBytes = buildMinimalTar(
            listOf(
                "pkg/.config" to "a=1\n".toByteArray(StandardCharsets.UTF_8),
                "pkg/readme.txt" to "hello tar".toByteArray(StandardCharsets.UTF_8)
            )
        )
        val tgzFile = File(tempFolder.root, "sample.tar.gz")
        GZIPOutputStream(FileOutputStream(tgzFile)).use { it.write(tarBytes) }

        val entries = ArchiveManager.listEntries(tgzFile).getOrThrow()
        assertEquals(2, entries.size)
        val preview = ArchiveManager.readEntryBytes(tgzFile, "pkg/.config").getOrThrow()
        assertEquals("a=1\n", String(preview, StandardCharsets.UTF_8))

        val outDir = tempFolder.newFolder("tar_out")
        val res = ArchiveManager.extractSelected(
            archiveFile = tgzFile,
            selectedPaths = setOf("pkg"),
            destinationDir = outDir
        ).getOrThrow()
        assertEquals(2, res.filesExtracted)
        assertEquals("hello tar", File(outDir, "pkg/readme.txt").readText())

        // Single .gz file
        val gzFile = File(tempFolder.root, "single.txt.gz")
        GZIPOutputStream(FileOutputStream(gzFile)).use {
            it.write("gzip body".toByteArray(StandardCharsets.UTF_8))
        }
        val gzOut = tempFolder.newFolder("gz_out")
        val gzRes = ArchiveManager.extractAll(gzFile, gzOut).getOrThrow()
        assertEquals(1, gzRes.filesExtracted)
        assertEquals("gzip body", File(gzOut, "single.txt").readText())
    }

    private fun buildMinimalTar(files: List<Pair<String, ByteArray>>): ByteArray {
        val out = ByteArrayOutputStream()
        for ((name, content) in files) {
            val header = ByteArray(512)
            val nameBytes = name.toByteArray(StandardCharsets.UTF_8)
            System.arraycopy(nameBytes, 0, header, 0, nameBytes.size)
            writeOctal(header, 100, 8, 0b110_100_100L) // 0644
            writeOctal(header, 108, 8, 0L)
            writeOctal(header, 116, 8, 0L)
            writeOctal(header, 124, 12, content.size.toLong())
            writeOctal(header, 136, 12, 1700000000L)
            for (i in 148 until 156) header[i] = ' '.code.toByte()
            header[156] = '0'.code.toByte()
            System.arraycopy("ustar".toByteArray(), 0, header, 257, 5)
            header[263] = '0'.code.toByte()
            header[264] = '0'.code.toByte()

            val checksum = header.sumOf { it.toInt() and 0xFF }
            writeOctal(header, 148, 7, checksum.toLong())
            header[155] = 0

            out.write(header)
            out.write(content)
            val rem = (512 - (content.size % 512)) % 512
            if (rem > 0) out.write(ByteArray(rem))
        }
        out.write(ByteArray(1024)) // EOF two zero blocks
        return out.toByteArray()
    }

    private fun writeOctal(buf: ByteArray, offset: Int, length: Int, value: Long) {
        val oct = java.lang.Long.toOctalString(value).padStart(length - 1, '0')
        val bytes = oct.toByteArray(StandardCharsets.US_ASCII)
        System.arraycopy(bytes, 0, buf, offset, bytes.size.coerceAtMost(length - 1))
        buf[offset + length - 1] = 0
    }
}

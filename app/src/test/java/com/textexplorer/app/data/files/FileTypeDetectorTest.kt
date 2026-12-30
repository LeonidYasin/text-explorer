package com.textexplorer.app.data.files

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

class FileTypeDetectorTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `detects dotfiles and known text names`() {
        assertTrue(FileTypeDetector.isKnownTextName(".env"))
        assertTrue(FileTypeDetector.isKnownTextName(".env.local"))
        assertTrue(FileTypeDetector.isKnownTextName(".gitignore"))
        assertTrue(FileTypeDetector.isKnownTextName(".nomedia"))
        assertTrue(FileTypeDetector.isKnownTextName(".my_hidden_config"))
        assertTrue(FileTypeDetector.isKnownTextName("Makefile"))
        assertTrue(FileTypeDetector.isKnownTextName("notes.md"))

        assertFalse(FileTypeDetector.isKnownTextName("image.png"))
        assertTrue(FileTypeDetector.isKnownBinaryName("app.apk"))
    }

    @Test
    fun `detects binary bytes with null byte`() {
        val textBytes = "Hello\nПривет\t123".toByteArray(StandardCharsets.UTF_8)
        assertTrue(FileTypeDetector.isLikelyTextBytes(textBytes))

        val binaryBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x00, 0x01, 0x02)
        assertFalse(FileTypeDetector.isLikelyTextBytes(binaryBytes))
    }

    @Test
    fun `decodes and encodes UTF-8 BOM and CRLF`() {
        val original = "line1\r\nline2\r\n"
        val bomBytes = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) +
            original.toByteArray(StandardCharsets.UTF_8)

        val decoded = FileTypeDetector.decodeBytes(bomBytes)
        assertEquals(TextEncoding.UTF_8_BOM, decoded.encoding)
        assertEquals(LineEnding.CRLF, decoded.lineEnding)
        assertEquals("line1\nline2\n", decoded.text)

        val reencoded = FileTypeDetector.encodeText(decoded.text, decoded.encoding, decoded.lineEnding)
        assertArrayEquals(bomBytes, reencoded)
    }

    @Test
    fun `falls back to windows-1251 for non-utf8 cyrillic bytes`() {
        val cp1251 = Charset.forName("windows-1251")
        val raw = "Привет мир\nСтрока 2".toByteArray(cp1251)

        val decoded = FileTypeDetector.decodeBytes(raw)
        assertEquals(TextEncoding.WINDOWS_1251, decoded.encoding)
        assertEquals("Привет мир\nСтрока 2", decoded.text)
    }

    @Test
    fun `detects apk and runnable scripts including shebang`() {
        assertTrue(FileTypeDetector.isApkFile("release.APK"))
        assertFalse(FileTypeDetector.isApkFile("notes.txt"))

        assertTrue(FileTypeDetector.isScriptName("deploy.sh"))
        assertTrue(FileTypeDetector.isScriptName("tool.py"))
        assertFalse(FileTypeDetector.isScriptName("readme.md"))

        val shebangFile = File(tempFolder.root, ".hidden_runner").apply {
            writeText("#!/system/bin/sh\necho hi\n")
        }
        val plainText = File(tempFolder.root, "plain").apply {
            writeText("just text\n")
        }
        assertTrue(FileTypeDetector.isRunnableScript(shebangFile))
        assertFalse(FileTypeDetector.isRunnableScript(plainText))
    }

    @Test
    fun `detects raster image and video extensions`() {
        assertTrue(FileTypeDetector.isImageFile("photo.JPG"))
        assertTrue(FileTypeDetector.isImageFile("screen.png"))
        assertTrue(FileTypeDetector.isImageFile("pic.webp"))
        assertFalse(FileTypeDetector.isImageFile("doc.txt"))

        assertTrue(FileTypeDetector.isVideoFile("clip.mp4"))
        assertTrue(FileTypeDetector.isVideoFile("movie.MKV"))
        assertFalse(FileTypeDetector.isVideoFile("photo.jpg"))
    }
}

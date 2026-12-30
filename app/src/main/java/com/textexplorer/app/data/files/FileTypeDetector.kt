package com.textexplorer.app.data.files

import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.nio.charset.CodingErrorAction
import java.nio.charset.StandardCharsets

enum class TextEncoding(
    val label: String,
    val charset: Charset,
    val withBom: Boolean = false
) {
    UTF_8("UTF-8", StandardCharsets.UTF_8, false),
    UTF_8_BOM("UTF-8 BOM", StandardCharsets.UTF_8, true),
    WINDOWS_1251("Windows-1251", Charset.forName("windows-1251"), false),
    ISO_8859_1("ISO-8859-1", StandardCharsets.ISO_8859_1, false),
    UTF_16_LE("UTF-16 LE", StandardCharsets.UTF_16LE, true),
    UTF_16_BE("UTF-16 BE", StandardCharsets.UTF_16BE, true)
}

enum class LineEnding(val label: String, val sequence: String) {
    LF("LF (\\n)", "\n"),
    CRLF("CRLF (\\r\\n)", "\r\n")
}

data class DecodedText(
    val text: String,
    val encoding: TextEncoding,
    val lineEnding: LineEnding
)

object FileTypeDetector {

    private val knownTextExtensions = setOf(
        "txt", "md", "markdown", "rst", "adoc", "org",
        "json", "jsonc", "json5", "jsonl", "ndjson",
        "xml", "xsd", "xsl", "svg", "plist",
        "yaml", "yml", "toml", "ini", "conf", "cfg", "properties", "env",
        "html", "htm", "xhtml", "css", "scss", "sass", "less",
        "js", "mjs", "cjs", "jsx", "ts", "mts", "cts", "tsx",
        "kt", "kts", "java", "scala", "groovy", "gradle",
        "py", "pyi", "pyw", "rb", "php", "pl", "pm", "lua",
        "c", "h", "cpp", "hpp", "cc", "hh", "cxx", "hxx", "cs",
        "go", "rs", "swift", "dart", "zig", "nim", "r",
        "sh", "bash", "zsh", "fish", "ksh", "bat", "cmd", "ps1",
        "sql", "sqlite", "ddl", "dml",
        "csv", "tsv", "log", "out", "err", "diff", "patch",
        "tex", "bib", "srt", "vtt", "sub", "ass", "ics", "vcf",
        "pro", "proguard", "rc", "mk", "cmake", "nix", "tf", "hcl",
        "gitignore", "gitattributes", "gitmodules", "dockerignore",
        "editorconfig", "nomedia", "htaccess", "npmrc", "yarnrc"
    )

    private val knownTextExactNames = setOf(
        "makefile", "gnumakefile", "dockerfile", "containerfile",
        "rakefile", "gemfile", "podfile", "fastfile", "procfile",
        "license", "licence", "copying", "readme", "changelog",
        "authors", "contributors", "notice", "todo", "hosts",
        "gradlew", "cmakelists.txt",
        ".bashrc", ".bash_profile", ".bash_logout", ".bash_aliases",
        ".zshrc", ".zprofile", ".zshenv", ".profile", ".mkshrc",
        ".gitignore", ".gitattributes", ".gitmodules", ".gitconfig",
        ".editorconfig", ".env", ".env.local", ".env.development",
        ".env.production", ".env.test", ".env.example",
        ".npmrc", ".nvmrc", ".node-version", ".python-version",
        ".prettierrc", ".eslintrc", ".pylintrc", ".flake8",
        ".htaccess", ".htpasswd", ".nomedia", ".hidden",
        ".vimrc", ".tmux.conf", ".inputrc", ".curlrc", ".wgetrc"
    )

    private val knownBinaryExtensions = setOf(
        "png", "jpg", "jpeg", "gif", "webp", "bmp", "ico", "heic", "heif", "raw", "dng",
        "mp3", "wav", "ogg", "flac", "aac", "m4a", "opus", "wma",
        "mp4", "mkv", "avi", "mov", "webm", "flv", "3gp",
        "zip", "rar", "7z", "tar", "gz", "bz2", "xz", "zst", "lz4",
        "apk", "aab", "apks", "xapk", "dex", "odex", "vdex", "art",
        "so", "o", "a", "dll", "exe", "bin", "elf", "dylib",
        "class", "jar", "war", "ear",
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "odt",
        "ttf", "otf", "woff", "woff2",
        "db", "sqlite3", "realm", "img", "iso"
    )

    fun extractExtension(fileName: String): String {
        val lastDot = fileName.lastIndexOf('.')
        if (lastDot <= 0 || lastDot == fileName.length - 1) {
            return ""
        }
        return fileName.substring(lastDot + 1).lowercase()
    }

    fun isKnownTextName(fileName: String): Boolean {
        val lower = fileName.lowercase()
        if (lower in knownTextExactNames) return true
        if (lower.startsWith(".env.")) return true
        val ext = extractExtension(fileName)
        if (ext.isNotEmpty() && ext in knownTextExtensions) return true
        // Common dotfiles like .myconfig without second dot: treat as potential text unless known binary
        if (lower.startsWith(".") && ext.isEmpty() && lower.length > 1) return true
        return false
    }

    private val scriptExtensions = setOf(
        "sh", "bash", "mksh", "zsh", "fish", "ksh", "py", "js", "mjs", "rb", "pl", "lua"
    )

    private val imageExtensions = setOf(
        "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif"
    )

    private val videoExtensions = setOf(
        "mp4", "mkv", "avi", "mov", "webm", "flv", "3gp", "m4v"
    )

    fun isApkFile(fileName: String): Boolean = extractExtension(fileName) == "apk"

    fun isImageFile(fileName: String): Boolean {
        val ext = extractExtension(fileName)
        return ext.isNotEmpty() && ext in imageExtensions
    }

    fun isVideoFile(fileName: String): Boolean {
        val ext = extractExtension(fileName)
        return ext.isNotEmpty() && ext in videoExtensions
    }

    fun isScriptName(fileName: String): Boolean {
        val ext = extractExtension(fileName)
        return ext.isNotEmpty() && ext in scriptExtensions
    }

    fun hasShebang(file: File): Boolean {
        if (file.isDirectory || !file.canRead() || file.length() < 2L) return false
        return try {
            file.inputStream().use { input ->
                val b0 = input.read()
                val b1 = input.read()
                b0 == '#'.code && b1 == '!'.code
            }
        } catch (_: Exception) {
            false
        }
    }

    fun isRunnableScript(file: File): Boolean {
        if (file.isDirectory) return false
        if (isScriptName(file.name)) return true
        return isLikelyTextFile(file) && hasShebang(file)
    }

    fun isKnownBinaryName(fileName: String): Boolean {
        val ext = extractExtension(fileName)
        return ext.isNotEmpty() && ext in knownBinaryExtensions
    }

    fun isLikelyTextBytes(bytes: ByteArray): Boolean {
        if (bytes.isEmpty()) return true

        // Check UTF-16 BOM
        if (bytes.size >= 2) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            if ((b0 == 0xFF && b1 == 0xFE) || (b0 == 0xFE && b1 == 0xFF)) {
                return true
            }
        }

        var controlCount = 0
        for (byte in bytes) {
            val v = byte.toInt() and 0xFF
            if (v == 0) return false
            if (v < 0x20 && v != 0x09 && v != 0x0A && v != 0x0D && v != 0x0C && v != 0x08) {
                controlCount++
            }
        }
        return controlCount * 20 <= bytes.size
    }

    fun isLikelyTextFile(file: File, sampleSize: Int = 4096): Boolean {
        if (file.isDirectory) return false
        if (isKnownBinaryName(file.name)) return false
        if (isKnownTextName(file.name)) return true
        if (!file.canRead()) return false
        if (file.length() == 0L) return true

        return try {
            file.inputStream().use { input ->
                val buffer = ByteArray(sampleSize)
                val read = input.read(buffer)
                if (read <= 0) true else isLikelyTextBytes(buffer.copyOf(read))
            }
        } catch (_: Exception) {
            false
        }
    }

    fun decodeBytes(bytes: ByteArray, forcedEncoding: TextEncoding? = null): DecodedText {
        val encoding = forcedEncoding ?: detectEncoding(bytes)
        val raw = when (encoding) {
            TextEncoding.UTF_8_BOM -> {
                val offset = if (hasUtf8Bom(bytes)) 3 else 0
                String(bytes, offset, bytes.size - offset, StandardCharsets.UTF_8)
            }
            TextEncoding.UTF_16_LE -> {
                val offset = if (hasUtf16LeBom(bytes)) 2 else 0
                String(bytes, offset, bytes.size - offset, StandardCharsets.UTF_16LE)
            }
            TextEncoding.UTF_16_BE -> {
                val offset = if (hasUtf16BeBom(bytes)) 2 else 0
                String(bytes, offset, bytes.size - offset, StandardCharsets.UTF_16BE)
            }
            else -> {
                val offset = if (encoding == TextEncoding.UTF_8 && hasUtf8Bom(bytes)) 3 else 0
                String(bytes, offset, bytes.size - offset, encoding.charset)
            }
        }

        val lineEnding = detectLineEnding(raw)
        val normalized = raw.replace("\r\n", "\n").replace("\r", "\n")
        return DecodedText(text = normalized, encoding = encoding, lineEnding = lineEnding)
    }

    fun encodeText(text: String, encoding: TextEncoding, lineEnding: LineEnding): ByteArray {
        val normalized = text.replace("\r\n", "\n").replace("\r", "\n")
        val withEnding = if (lineEnding == LineEnding.CRLF) {
            normalized.replace("\n", "\r\n")
        } else {
            normalized
        }
        val payload = withEnding.toByteArray(encoding.charset)
        return when (encoding) {
            TextEncoding.UTF_8_BOM -> byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()) + payload
            TextEncoding.UTF_16_LE -> byteArrayOf(0xFF.toByte(), 0xFE.toByte()) + payload
            TextEncoding.UTF_16_BE -> byteArrayOf(0xFE.toByte(), 0xFF.toByte()) + payload
            else -> payload
        }
    }

    fun detectEncoding(bytes: ByteArray): TextEncoding {
        if (hasUtf8Bom(bytes)) return TextEncoding.UTF_8_BOM
        if (hasUtf16LeBom(bytes)) return TextEncoding.UTF_16_LE
        if (hasUtf16BeBom(bytes)) return TextEncoding.UTF_16_BE

        return if (isValidUtf8(bytes)) {
            TextEncoding.UTF_8
        } else {
            TextEncoding.WINDOWS_1251
        }
    }

    fun detectLineEnding(rawText: String): LineEnding {
        val crlfCount = rawText.windowed(2, 1, false).count { it == "\r\n" }
        val totalLf = rawText.count { it == '\n' }
        return if (crlfCount > 0 && crlfCount * 2 >= totalLf) {
            LineEnding.CRLF
        } else {
            LineEnding.LF
        }
    }

    private fun hasUtf8Bom(bytes: ByteArray): Boolean {
        return bytes.size >= 3 &&
            (bytes[0].toInt() and 0xFF) == 0xEF &&
            (bytes[1].toInt() and 0xFF) == 0xBB &&
            (bytes[2].toInt() and 0xFF) == 0xBF
    }

    private fun hasUtf16LeBom(bytes: ByteArray): Boolean {
        return bytes.size >= 2 &&
            (bytes[0].toInt() and 0xFF) == 0xFF &&
            (bytes[1].toInt() and 0xFF) == 0xFE
    }

    private fun hasUtf16BeBom(bytes: ByteArray): Boolean {
        return bytes.size >= 2 &&
            (bytes[0].toInt() and 0xFF) == 0xFE &&
            (bytes[1].toInt() and 0xFF) == 0xFF
    }

    private fun isValidUtf8(bytes: ByteArray): Boolean {
        val decoder = StandardCharsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
        return try {
            decoder.decode(ByteBuffer.wrap(bytes))
            true
        } catch (_: CharacterCodingException) {
            false
        }
    }
}

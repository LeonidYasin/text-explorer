package com.textexplorer.app.data.files

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.OpenableColumns
import android.provider.Settings
import android.webkit.MimeTypeMap
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object StorageHelper {

    fun hasAllFilesAccess(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            val read = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            val write = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
            read && write
        }
    }

    fun createAllFilesAccessIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Intent(
                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                Uri.parse("package:${context.packageName}")
            ).let { intent ->
                if (intent.resolveActivity(context.packageManager) != null) {
                    intent
                } else {
                    Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
                }
            }
        } else {
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}")
            )
        }
    }

    fun getPrimaryRoot(): File {
        val ext = Environment.getExternalStorageDirectory()
        return if (ext.exists() && ext.isDirectory) ext else File("/storage/emulated/0")
    }

    fun resolveInitialDirectory(context: Context, savedPath: String): File {
        if (savedPath.isNotBlank()) {
            val saved = File(savedPath)
            if (saved.exists() && saved.isDirectory && saved.canRead()) {
                return saved
            }
        }
        val primary = getPrimaryRoot()
        if (primary.exists() && primary.isDirectory && primary.canRead()) {
            return primary
        }
        return context.filesDir
    }

    fun buildBreadcrumbs(currentDir: File, rootDir: File): List<Pair<String, File>> {
        val rootPath = rootDir.absolutePath.trimEnd('/')
        val currentPath = currentDir.absolutePath.trimEnd('/')

        if (currentPath == rootPath || currentPath.isEmpty()) {
            return listOf("Память" to rootDir)
        }

        if (currentPath.startsWith("$rootPath/")) {
            val relative = currentPath.removePrefix("$rootPath/").split('/').filter { it.isNotEmpty() }
            val result = mutableListOf("Память" to rootDir)
            var acc = rootDir
            for (segment in relative) {
                acc = File(acc, segment)
                result.add(segment to acc)
            }
            return result
        }

        // Generic fallback for paths outside primary root (e.g. /data/user/0/... or SD card)
        val parts = currentPath.split('/').filter { it.isNotEmpty() }
        if (parts.isEmpty()) return listOf("/" to File("/"))
        val result = mutableListOf("/" to File("/"))
        var acc = File("/")
        for (segment in parts) {
            acc = File(acc, segment)
            result.add(segment to acc)
        }
        return result
    }

    enum class InstallApkResult {
        LAUNCHED_INSTALLER,
        NEEDS_PERMISSION
    }

    fun resolveMimeType(file: File): String {
        val ext = FileTypeDetector.extractExtension(file.name)
        if (ext == "apk") return "application/vnd.android.package-archive"
        if (ext.isNotEmpty()) {
            val fromMap = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            if (!fromMap.isNullOrBlank()) return fromMap
        }
        return if (FileTypeDetector.isLikelyTextFile(file)) "text/plain" else "*/*"
    }

    fun openWithSystemApp(
        context: Context,
        file: File,
        forceChooser: Boolean = false
    ): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val mime = resolveMimeType(file)
        val baseIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mime)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (forceChooser) {
            val chooser = Intent.createChooser(baseIntent, "Открыть с помощью").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } else {
            try {
                context.startActivity(baseIntent)
            } catch (_: ActivityNotFoundException) {
                val fallback = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "*/*")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val chooser = Intent.createChooser(fallback, "Открыть с помощью").apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(chooser)
            }
        }
    }

    fun canInstallPackages(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun createUnknownAppSourcesIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(
                Settings.ACTION_SECURITY_SETTINGS
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    fun installApk(context: Context, apkFile: File): Result<InstallApkResult> = runCatching {
        if (!canInstallPackages(context)) {
            return@runCatching InstallApkResult.NEEDS_PERMISSION
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            apkFile
        )
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        InstallApkResult.LAUNCHED_INSTALLER
    }

    fun shareFile(context: Context, file: File): Result<Unit> = runCatching {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val mime = if (FileTypeDetector.isLikelyTextFile(file)) "text/plain" else "*/*"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Поделиться файлом")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    fun readUriAsText(
        context: Context,
        uri: Uri,
        forcedEncoding: TextEncoding? = null
    ): Result<Pair<String, DecodedText>> = runCatching {
        val displayName = queryUriDisplayName(context, uri) ?: "Внешний файл.txt"
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw IllegalStateException("Не удалось открыть URI")
        val decoded = FileTypeDetector.decodeBytes(bytes, forcedEncoding)
        displayName to decoded
    }

    fun writeTextToUri(
        context: Context,
        uri: Uri,
        content: String,
        encoding: TextEncoding,
        lineEnding: LineEnding
    ): Result<Unit> = runCatching {
        val bytes = FileTypeDetector.encodeText(content, encoding, lineEnding)
        context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
            out.write(bytes)
            out.flush()
        } ?: throw IllegalStateException("Файл открыт только для чтения")
    }

    fun queryUriDisplayName(context: Context, uri: Uri): String? {
        if (uri.scheme == "file") {
            return uri.path?.let { File(it).name }
        }
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) cursor.getString(idx) else null
                    } else {
                        null
                    }
                }
        }.getOrNull()
    }

    fun formatSize(bytes: Long): String {
        if (bytes < 1024L) return "$bytes Б"
        val kb = bytes / 1024.0
        if (kb < 1024.0) return String.format(Locale.US, "%.1f КБ", kb)
        val mb = kb / 1024.0
        if (mb < 1024.0) return String.format(Locale.US, "%.1f МБ", mb)
        val gb = mb / 1024.0
        return String.format(Locale.US, "%.2f ГБ", gb)
    }

    fun formatDateTime(timestampMs: Long): String {
        if (timestampMs <= 0L) return "—"
        val fmt = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
        return fmt.format(Date(timestampMs))
    }
}

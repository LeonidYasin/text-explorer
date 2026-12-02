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
import android.os.StatFs
import android.os.storage.StorageManager
import android.provider.OpenableColumns
import android.provider.Settings
import android.webkit.MimeTypeMap
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.textexplorer.app.data.model.StorageVolumeInfo
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object StorageHelper {

    const val STORAGE_ROOTS_VIRTUAL_PATH = "__STORAGE_ROOTS__"

    fun getStorageVolumes(context: Context): List<StorageVolumeInfo> {
        val result = mutableListOf<StorageVolumeInfo>()
        val seenPaths = mutableSetOf<String>()

        fun addVolume(
            id: String,
            title: String,
            dir: File,
            subtitle: String,
            isPrimary: Boolean,
            isRemovable: Boolean
        ) {
            if (!dir.exists() || !dir.isDirectory) return
            val path = dir.absolutePath
            if (!seenPaths.add(path)) return
            val (total, free) = readStatFs(path) ?: (0L to 0L)
            val used = (total - free).coerceAtLeast(0L)
            result.add(
                StorageVolumeInfo(
                    id = id,
                    title = title,
                    path = path,
                    subtitle = subtitle,
                    totalBytes = total,
                    freeBytes = free,
                    usedBytes = used,
                    isPrimary = isPrimary,
                    isRemovable = isRemovable
                )
            )
        }

        val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as? StorageManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && storageManager != null) {
            for (vol in storageManager.storageVolumes) {
                if (vol.state != Environment.MEDIA_MOUNTED && vol.state != Environment.MEDIA_MOUNTED_READ_ONLY) {
                    continue
                }
                val dir = vol.directory ?: continue
                val title = if (vol.isPrimary) {
                    "Внутренняя память"
                } else {
                    vol.getDescription(context).ifBlank { dir.name }
                }
                addVolume(
                    id = "vol_${dir.absolutePath}",
                    title = title,
                    dir = dir,
                    subtitle = dir.absolutePath,
                    isPrimary = vol.isPrimary,
                    isRemovable = vol.isRemovable
                )
            }
        }

        val primary = getPrimaryRoot()
        addVolume(
            id = "primary_root",
            title = "Внутренняя память",
            dir = primary,
            subtitle = primary.absolutePath,
            isPrimary = true,
            isRemovable = false
        )

        context.getExternalFilesDirs(null).filterNotNull().forEachIndexed { idx, appDir ->
            val root = appDir.parentFile?.parentFile?.parentFile?.parentFile
            if (root != null && root.exists() && root.canRead()) {
                addVolume(
                    id = "ext_$idx",
                    title = if (idx == 0) "Внешняя память" else "Накопитель (${root.name})",
                    dir = root,
                    subtitle = root.absolutePath,
                    isPrimary = idx == 0,
                    isRemovable = idx > 0
                )
            }
        }

        addVolume(
            id = "app_files",
            title = "Данные приложения",
            dir = context.filesDir,
            subtitle = context.filesDir.absolutePath,
            isPrimary = false,
            isRemovable = false
        )

        val fsRoot = File("/")
        if (fsRoot.canRead() && (fsRoot.listFiles()?.isNotEmpty() == true)) {
            addVolume(
                id = "fs_root",
                title = "Корень системы (/)",
                dir = fsRoot,
                subtitle = "/",
                isPrimary = false,
                isRemovable = false
            )
        }

        return result
    }

    fun readStatFs(path: String): Pair<Long, Long>? {
        return runCatching {
            val stat = StatFs(path)
            stat.totalBytes to stat.availableBytes
        }.getOrNull()
    }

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

    fun buildBreadcrumbs(currentPathRaw: String, rootDir: File): List<Pair<String, String>> {
        if (currentPathRaw == STORAGE_ROOTS_VIRTUAL_PATH) {
            return listOf("Диски" to STORAGE_ROOTS_VIRTUAL_PATH)
        }

        val rootPath = rootDir.absolutePath.trimEnd('/')
        val currentPath = currentPathRaw.trimEnd('/')

        if (currentPath == rootPath || currentPath.isEmpty()) {
            return listOf(
                "Диски" to STORAGE_ROOTS_VIRTUAL_PATH,
                "Память" to rootDir.absolutePath
            )
        }

        if (currentPath.startsWith("$rootPath/")) {
            val relative = currentPath.removePrefix("$rootPath/").split('/').filter { it.isNotEmpty() }
            val result = mutableListOf(
                "Диски" to STORAGE_ROOTS_VIRTUAL_PATH,
                "Память" to rootDir.absolutePath
            )
            var acc = rootDir
            for (segment in relative) {
                acc = File(acc, segment)
                result.add(segment to acc.absolutePath)
            }
            return result
        }

        val parts = currentPath.split('/').filter { it.isNotEmpty() }
        if (parts.isEmpty()) {
            return listOf(
                "Диски" to STORAGE_ROOTS_VIRTUAL_PATH,
                "/" to "/"
            )
        }
        val result = mutableListOf(
            "Диски" to STORAGE_ROOTS_VIRTUAL_PATH,
            "/" to "/"
        )
        var acc = File("/")
        for (segment in parts) {
            acc = File(acc, segment)
            result.add(segment to acc.absolutePath)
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
        val mime = resolveMimeType(file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, file.name)
            clipData = ClipData.newRawUri(file.name, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Поделиться / Отправить")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(chooser)
    }

    fun shareFiles(context: Context, files: List<File>): Result<Unit> = runCatching {
        val regularFiles = files.filter { it.exists() && it.isFile }
        if (regularFiles.isEmpty()) {
            throw IllegalArgumentException("Выберите хотя бы один файл для отправки")
        }
        if (regularFiles.size == 1) {
            return shareFile(context, regularFiles.first())
        }

        val authority = "${context.packageName}.fileprovider"
        val uris = ArrayList<Uri>(regularFiles.size)
        val mimes = mutableSetOf<String>()
        var clip: ClipData? = null

        for (file in regularFiles) {
            val uri = FileProvider.getUriForFile(context, authority, file)
            uris.add(uri)
            mimes.add(resolveMimeType(file))
            if (clip == null) {
                clip = ClipData.newRawUri(file.name, uri)
            } else {
                clip.addItem(ClipData.Item(uri))
            }
        }

        val commonMime = when {
            mimes.size == 1 -> mimes.first()
            mimes.all { it.startsWith("image/") } -> "image/*"
            mimes.all { it.startsWith("video/") } -> "video/*"
            mimes.all { it.startsWith("audio/") } -> "audio/*"
            mimes.all { it.startsWith("text/") } -> "text/plain"
            else -> "*/*"
        }

        val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = commonMime
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
            putExtra(Intent.EXTRA_SUBJECT, "${regularFiles.size} файлов")
            clipData = clip
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, "Отправить файлы (${regularFiles.size})")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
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

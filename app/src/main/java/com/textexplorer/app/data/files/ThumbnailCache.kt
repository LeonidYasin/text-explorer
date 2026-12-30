package com.textexplorer.app.data.files

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.os.Build
import android.util.LruCache
import android.util.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.textexplorer.app.data.model.FileEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ThumbnailCache {

    private const val MAX_CACHE_ENTRIES = 180

    private val cache = object : LruCache<String, ImageBitmap>(MAX_CACHE_ENTRIES) {}

    suspend fun loadEntryThumbnail(
        context: Context,
        entry: FileEntry,
        targetPx: Int = 192
    ): ImageBitmap? {
        if (entry.isDirectory) return null
        if (!entry.isImage && !entry.isVideo && !entry.isApk) return null

        val key = "${entry.path}@${entry.lastModifiedMs}@$targetPx"
        cache.get(key)?.let { return it }

        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                when {
                    entry.isImage -> decodeSampledImageBitmap(entry.path, targetPx)?.asImageBitmap()
                    entry.isVideo -> decodeVideoThumbnail(context, entry.path, targetPx)?.asImageBitmap()
                    entry.isApk -> decodeApkIcon(context, entry.path, targetPx)?.asImageBitmap()
                    else -> null
                }
            }.getOrNull()
        }

        if (loaded != null) {
            cache.put(key, loaded)
        }
        return loaded
    }

    fun writeThumbnailJpeg(
        context: Context,
        file: File,
        targetPx: Int = 256
    ): File? {
        if (!file.exists() || !file.isFile) return null
        val bitmap = when {
            FileTypeDetector.isImageFile(file.name) -> decodeSampledImageBitmap(file.absolutePath, targetPx)
            FileTypeDetector.isVideoFile(file.name) -> decodeVideoThumbnail(context, file.absolutePath, targetPx)
            FileTypeDetector.isApkFile(file.name) -> decodeApkIcon(context, file.absolutePath, targetPx)
            else -> null
        } ?: return null

        return runCatching {
            val thumbDir = File(context.cacheDir, "saf_thumbs").apply { mkdirs() }
            // Keep cache bounded
            thumbDir.listFiles()?.let { existing ->
                if (existing.size > 40) {
                    existing.sortedBy { it.lastModified() }
                        .take(existing.size - 25)
                        .forEach { it.delete() }
                }
            }
            val outFile = File(thumbDir, "thumb_${file.absolutePath.hashCode()}_${file.lastModified()}.jpg")
            if (!outFile.exists()) {
                FileOutputStream(outFile).use { fos ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 85, fos)
                }
            }
            outFile
        }.getOrNull()
    }

    fun decodeFullImageForViewer(path: String, maxDimensionPx: Int = 2400): Bitmap? {
        return runCatching {
            decodeSampledImageBitmap(path, maxDimensionPx)
        }.getOrNull()
    }

    fun readImageDimensions(path: String): Pair<Int, Int>? {
        return runCatching {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, opts)
            if (opts.outWidth > 0 && opts.outHeight > 0) opts.outWidth to opts.outHeight else null
        }.getOrNull()
    }

    private fun decodeSampledImageBitmap(path: String, reqSize: Int): Bitmap? {
        val boundsOpts = BitmapFactory.Options().apply {
            inJustDecodeBounds = true
        }
        BitmapFactory.decodeFile(path, boundsOpts)
        if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) return null

        var inSampleSize = 1
        var halfW = boundsOpts.outWidth / 2
        var halfH = boundsOpts.outHeight / 2
        while (halfW / inSampleSize >= reqSize && halfH / inSampleSize >= reqSize) {
            inSampleSize *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply {
            this.inSampleSize = inSampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val raw = BitmapFactory.decodeFile(path, decodeOpts) ?: return null
        return applyExifOrientation(path, raw)
    }

    private fun applyExifOrientation(path: String, bitmap: Bitmap): Bitmap {
        val orientation = runCatching {
            ExifInterface(path).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.preScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.preScale(-1f, 1f)
            }
            else -> return bitmap
        }

        return runCatching {
            val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
            if (rotated != bitmap) bitmap.recycle()
            rotated
        }.getOrDefault(bitmap)
    }

    private fun decodeVideoThumbnail(context: Context, path: String, targetPx: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                return android.media.ThumbnailUtils.createVideoThumbnail(
                    File(path),
                    Size(targetPx, targetPx),
                    null
                )
            }
        }
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(path)
            retriever.getFrameAtTime(1_000_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
        } catch (_: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun decodeApkIcon(context: Context, path: String, targetPx: Int): Bitmap? {
        return runCatching {
            val pm = context.packageManager
            val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getPackageArchiveInfo(path, PackageManager.PackageInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getPackageArchiveInfo(path, 0)
            } ?: return null
            val appInfo = pkgInfo.applicationInfo ?: return null
            appInfo.sourceDir = path
            appInfo.publicSourceDir = path
            val drawable = appInfo.loadIcon(pm)
            val width = targetPx.coerceIn(64, 192)
            val bmp = Bitmap.createBitmap(width, width, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            drawable.setBounds(0, 0, width, width)
            drawable.draw(canvas)
            bmp
        }.getOrNull()
    }
}

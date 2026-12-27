package com.voidwalls.app.engine

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.voidwalls.app.data.model.Wallpaper
import com.voidwalls.app.data.prefs.VoidPreferences
import com.voidwalls.app.service.VoidLiveWallpaperService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.roundToInt

enum class OutputFormat(val label: String, val ext: String, val mime: String) {
    ORIGINAL("ORIGINAL", "", ""),
    JPEG("JPEG", "jpg", "image/jpeg"),
    WEBP("WEBP", "webp", "image/webp"),
    PNG("PNG", "png", "image/png"),
}

enum class SizePreset(val id: String, val label: String, val longEdge: Int?) {
    ORIGINAL("original", "Original", null),
    UHD_4K("4k", "4K", 3840),
    QHD_1440("1440p", "1440p", 2560),
    FHD_1080("1080p", "1080p", 1920),
    HD_720("720p", "720p", 1280),
}

enum class WallpaperTarget(val label: String) {
    HOME("HOME SCREEN"),
    LOCK("LOCK SCREEN"),
    BOTH("HOME + LOCK"),
}

data class TransferProgressState(
    val stage: String,
    val receivedBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val percent: Float? = null,
)

class WallpaperApplier(
    private val context: Context,
    private val prefs: VoidPreferences,
    private val client: OkHttpClient = OkHttpClient(),
) {
    suspend fun fetchOriginalBytes(
        wallpaper: Wallpaper,
        stage: String = "DOWNLOADING",
        onProgress: ((TransferProgressState) -> Unit)? = null,
    ): ByteArray = withContext(Dispatchers.IO) {
        val candidates = listOfNotNull(
            wallpaper.cdnUrl?.takeIf { it.isNotBlank() },
            wallpaper.rawUrl?.takeIf { it.isNotBlank() },
            wallpaper.fullUrl,
        ).distinct()

        var lastError: Throwable? = null
        for (url in candidates) {
            runCatching {
                val req = Request.Builder().url(url).build()
                client.newCall(req).execute().use { res ->
                    check(res.isSuccessful) { "HTTP ${res.code}" }
                    val body = res.body ?: error("Empty response")
                    val total = body.contentLength().coerceAtLeast(0L)
                    onProgress?.invoke(TransferProgressState(stage, 0L, total, if (total > 0L) 0f else null))

                    val stream = body.byteStream()
                    val out = ByteArrayOutputStream(if (total > 0L) total.toInt() else 65_536)
                    val buffer = ByteArray(16_384)
                    var received = 0L
                    var lastReport = 0L
                    while (true) {
                        val read = stream.read(buffer)
                        if (read == -1) break
                        out.write(buffer, 0, read)
                        received += read
                        if (received - lastReport >= 65_536L || (total > 0L && received >= total)) {
                            val pct = if (total > 0L) (received.toFloat() / total).coerceIn(0f, 1f) else null
                            onProgress?.invoke(TransferProgressState(stage, received, total, pct))
                            lastReport = received
                        }
                    }
                    onProgress?.invoke(TransferProgressState(stage, received, max(total, received), 1f))
                    return@withContext out.toByteArray()
                }
            }.onFailure { lastError = it }
        }
        throw lastError ?: IllegalStateException("No downloadable URL")
    }

    suspend fun fetchBitmap(
        wallpaper: Wallpaper,
        onProgress: ((TransferProgressState) -> Unit)? = null,
    ): Bitmap = withContext(Dispatchers.IO) {
        val bytes = fetchOriginalBytes(wallpaper, stage = "FETCHING IMAGE", onProgress = onProgress)
        onProgress?.invoke(TransferProgressState("DECODING BITMAP", bytes.size.toLong(), bytes.size.toLong(), 1f))
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            ?: error("Unable to decode image bitmap")
    }

    suspend fun applyStaticWallpaper(
        bitmap: Bitmap,
        target: WallpaperTarget,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val wm = WallpaperManager.getInstance(context)
            when (target) {
                WallpaperTarget.HOME -> wm.setBitmap(bitmap, null, true, WallpaperManager.FLAG_SYSTEM)
                WallpaperTarget.LOCK -> wm.setBitmap(bitmap, null, true, WallpaperManager.FLAG_LOCK)
                WallpaperTarget.BOTH -> {
                    wm.setBitmap(bitmap, null, true, WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)
                }
            }
            Unit
        }
    }

    suspend fun saveBitmapToGallery(
        bitmap: Bitmap,
        baseName: String,
        format: OutputFormat,
        preset: SizePreset,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val resized = resizeIfNeeded(bitmap, preset.longEdge)
            val actualFormat = if (format == OutputFormat.ORIGINAL) OutputFormat.PNG else format
            val encoded = encodeBitmap(resized, actualFormat)
            if (resized !== bitmap) resized.recycle()
            val suffix = if (preset == SizePreset.ORIGINAL) "" else "_${preset.id}"
            val fileName = "${baseName.replace(Regex("[^a-zA-Z0-9_-]"), "_")}$suffix.${actualFormat.ext}"
            writeMediaStoreImage(encoded, fileName, actualFormat.mime)
            fileName
        }
    }

    suspend fun saveWallpaperToGallery(
        wallpaper: Wallpaper,
        format: OutputFormat = OutputFormat.ORIGINAL,
        preset: SizePreset = SizePreset.ORIGINAL,
        onProgress: ((TransferProgressState) -> Unit)? = null,
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val rawBytes = fetchOriginalBytes(wallpaper, stage = "DOWNLOADING", onProgress = onProgress)
            val baseName = wallpaper.filename.substringBeforeLast('.')

            if (wallpaper.isVideo) {
                onProgress?.invoke(TransferProgressState("SAVING VIDEO", rawBytes.size.toLong(), rawBytes.size.toLong(), 1f))
                val fileName = wallpaper.filename
                writeMediaStoreVideo(rawBytes, fileName)
                return@runCatching fileName
            }

            if (format == OutputFormat.ORIGINAL && preset == SizePreset.ORIGINAL) {
                onProgress?.invoke(TransferProgressState("SAVING TO GALLERY", rawBytes.size.toLong(), rawBytes.size.toLong(), 1f))
                val ext = wallpaper.format.lowercase().ifBlank { "png" }
                val mime = when (ext) {
                    "jpg", "jpeg" -> "image/jpeg"
                    "webp" -> "image/webp"
                    "gif" -> "image/gif"
                    else -> "image/png"
                }
                writeMediaStoreImage(rawBytes, wallpaper.filename, mime)
                return@runCatching wallpaper.filename
            }

            onProgress?.invoke(TransferProgressState("TRANSCODING", rawBytes.size.toLong(), rawBytes.size.toLong(), 1f))
            val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size)
                ?: error("Failed to decode image for conversion")
            val targetFormat = when (format) {
                OutputFormat.ORIGINAL -> when (wallpaper.format.uppercase()) {
                    "PNG" -> OutputFormat.PNG
                    "WEBP" -> OutputFormat.WEBP
                    else -> OutputFormat.JPEG
                }
                else -> format
            }
            val res = saveBitmapToGallery(decoded, baseName, targetFormat, preset).getOrThrow()
            decoded.recycle()
            res
        }
    }

    suspend fun prepareShareUri(
        wallpaper: Wallpaper,
        onProgress: ((TransferProgressState) -> Unit)? = null,
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = fetchOriginalBytes(wallpaper, stage = "PREPARING SHARE", onProgress = onProgress)
            val dir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeName = wallpaper.filename.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val file = File(dir, safeName)
            file.writeBytes(bytes)
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }

    suspend fun stageLiveVideoAndLaunchChooser(
        wallpaper: Wallpaper,
        onProgress: ((TransferProgressState) -> Unit)? = null,
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = fetchOriginalBytes(wallpaper, stage = "DOWNLOADING VIDEO LOOP", onProgress = onProgress)
            onProgress?.invoke(TransferProgressState("PREPARING LIVE ENGINE", bytes.size.toLong(), bytes.size.toLong(), 1f))
            val dir = File(context.filesDir, "live_loops").apply { mkdirs() }
            val outFile = File(dir, "active_loop.mp4")
            outFile.writeBytes(bytes)
            prefs.setActiveLiveVideoPath(outFile.absolutePath)

            withContext(Dispatchers.Main) {
                val intent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
                    putExtra(
                        WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT,
                        ComponentName(context, VoidLiveWallpaperService::class.java),
                    )
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }

    private fun resizeIfNeeded(bitmap: Bitmap, longEdge: Int?): Bitmap {
        if (longEdge == null) return bitmap
        val currentLong = max(bitmap.width, bitmap.height)
        if (currentLong <= longEdge) return bitmap
        val scale = longEdge.toFloat() / currentLong
        val w = max(1, (bitmap.width * scale).roundToInt())
        val h = max(1, (bitmap.height * scale).roundToInt())
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }

    private fun encodeBitmap(bitmap: Bitmap, format: OutputFormat): ByteArray {
        val stream = ByteArrayOutputStream()
        val compressFormat = when (format) {
            OutputFormat.JPEG -> Bitmap.CompressFormat.JPEG
            OutputFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                Bitmap.CompressFormat.WEBP_LOSSY
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }
            OutputFormat.PNG, OutputFormat.ORIGINAL -> Bitmap.CompressFormat.PNG
        }
        bitmap.compress(compressFormat, 92, stream)
        return stream.toByteArray()
    }

    private fun writeMediaStoreImage(bytes: ByteArray, fileName: String, mimeType: String) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/VOID_WALLS")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("MediaStore image insert failed")
        resolver.openOutputStream(uri)?.use { it.write(bytes) } ?: error("OutputStream unavailable")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
    }

    private fun writeMediaStoreVideo(bytes: ByteArray, fileName: String) {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/VOID_WALLS")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("MediaStore video insert failed")
        resolver.openOutputStream(uri)?.use { it.write(bytes) } ?: error("OutputStream unavailable")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
        }
    }
}

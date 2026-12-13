package com.mvtv.platform

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * User wallpapers. Picked or shared images are copied, downscaled, into private storage, so no
 * storage permission is needed. Images pushed into the app's external "wallpapers" folder are listed too.
 */
class WallpaperStore(private val context: Context) {
    private val internal get() = File(context.filesDir, "wallpapers")
    val externalDir: File? get() = context.getExternalFilesDir("wallpapers")

    suspend fun list(): List<String> = withContext(Dispatchers.IO) {
        listOfNotNull(internal, externalDir)
            .flatMap { it.listFiles()?.toList().orEmpty() }
            .filter { it.isFile && it.extension.lowercase() in EXTENSIONS }
            .sortedByDescending { it.lastModified() }
            .map { it.name }
            .distinct()
    }

    /** Returns the stored file name, or null when [uri] is not a readable image. */
    suspend fun import(uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decode(MAX_WIDTH, MAX_HEIGHT) { context.contentResolver.openInputStream(uri) }
                ?: return@runCatching null
            internal.mkdirs()
            val file = File(internal, "wallpaper-${System.currentTimeMillis()}.jpg")
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            bitmap.recycle()
            // Keep the folder from growing without bound.
            internal.listFiles().orEmpty().sortedByDescending { it.lastModified() }.drop(KEEP).forEach { it.delete() }
            file.name
        }.getOrNull()
    }

    suspend fun load(name: String, width: Int = MAX_WIDTH, height: Int = MAX_HEIGHT): ImageBitmap? =
        withContext(Dispatchers.IO) {
            val file = listOfNotNull(internal, externalDir).map { File(it, name) }.firstOrNull { it.isFile }
                ?: return@withContext null
            runCatching { decode(width, height) { file.inputStream() }?.asImageBitmap() }.getOrNull()
        }

    private fun decode(width: Int, height: Int, open: () -> java.io.InputStream?): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open()?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= width || bounds.outHeight / (sample * 2) >= height) sample *= 2
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return open()?.use { BitmapFactory.decodeStream(it, null, options) }
    }

    private companion object {
        const val MAX_WIDTH = 1920
        const val MAX_HEIGHT = 1080
        const val KEEP = 8
        val EXTENSIONS = setOf("jpg", "jpeg", "png", "webp")
    }
}

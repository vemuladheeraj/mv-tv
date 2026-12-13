package com.mvtv.platform

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.mvtv.domain.AppEntry
import kotlin.math.max
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/** Artwork for one app: its TV banner when it has one, otherwise its icon. */
class AppArt(val image: ImageBitmap, val isBanner: Boolean, val tint: Color)

/** Decodes app artwork off the main thread into a small, size-bounded cache. */
class IconLoader(private val context: Context) {
    private val cache = object : LruCache<String, AppArt>(CACHE_BYTES) {
        override fun sizeOf(key: String, value: AppArt) = value.image.width * value.image.height * 4
    }
    private val permits = Semaphore(3)

    private fun key(app: AppEntry) = "${app.packageName}/${app.activityName}@${app.lastUpdateTime}"

    fun cached(app: AppEntry): AppArt? = cache.get(key(app))

    suspend fun load(app: AppEntry): AppArt? = cached(app) ?: permits.withPermit {
        withContext(Dispatchers.IO) {
            cached(app) ?: decode(app)?.also { cache.put(key(app), it) }
        }
    }

    fun trim() = cache.evictAll()

    private fun decode(app: AppEntry): AppArt? = runCatching {
        val pm = context.packageManager
        val component = ComponentName(app.packageName, app.activityName)
        val info = pm.getActivityInfo(component, 0)
        val banner: Drawable? = info.loadBanner(pm) ?: info.applicationInfo.loadBanner(pm)
        val bitmap = if (banner != null) {
            render(banner, BANNER_WIDTH, BANNER_HEIGHT)
        } else {
            render(info.loadIcon(pm), ICON_SIZE, ICON_SIZE)
        }
        AppArt(bitmap.asImageBitmap(), banner != null, averageColor(bitmap))
    }.getOrNull()

    private fun render(drawable: Drawable, maxWidth: Int, maxHeight: Int): Bitmap {
        var width = maxWidth
        var height = maxHeight
        // Keep the drawable's aspect ratio inside the target box.
        val w = drawable.intrinsicWidth
        val h = drawable.intrinsicHeight
        if (w > 0 && h > 0) {
            val scale = minOf(maxWidth.toFloat() / w, maxHeight.toFloat() / h)
            width = max(1, (w * scale).roundToInt())
            height = max(1, (h * scale).roundToInt())
        }
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, width, height)
        drawable.draw(Canvas(bitmap))
        return bitmap
    }

    /** Average of the opaque pixels on a coarse grid, used to tint the ambient background. */
    private fun averageColor(bitmap: Bitmap): Color {
        var r = 0L
        var g = 0L
        var b = 0L
        var n = 0
        val stepX = max(1, bitmap.width / 16)
        val stepY = max(1, bitmap.height / 16)
        for (x in 0 until bitmap.width step stepX) {
            for (y in 0 until bitmap.height step stepY) {
                val p = bitmap.getPixel(x, y)
                if (android.graphics.Color.alpha(p) < 128) continue
                r += android.graphics.Color.red(p)
                g += android.graphics.Color.green(p)
                b += android.graphics.Color.blue(p)
                n++
            }
        }
        if (n == 0) return Color.Transparent
        return Color((r / n).toInt(), (g / n).toInt(), (b / n).toInt())
    }

    private companion object {
        const val BANNER_WIDTH = 384
        const val BANNER_HEIGHT = 216
        const val ICON_SIZE = 144
        const val CACHE_BYTES = 16 * 1024 * 1024
    }
}

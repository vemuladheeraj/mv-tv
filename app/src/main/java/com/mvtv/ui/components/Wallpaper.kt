package com.mvtv.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.ContentScale
import com.mvtv.domain.BuiltInWallpaper
import com.mvtv.platform.WallpaperStore
import com.mvtv.ui.theme.LocalMotion
import com.mvtv.ui.theme.LocalPalette

/**
 * Background layer. Built-in scenes are drawn as vectors (no bitmap memory); only a user image
 * holds a bitmap, decoded at no more than screen size.
 */
@Composable
fun WallpaperLayer(
    builtIn: BuiltInWallpaper,
    custom: String?,
    store: WallpaperStore,
    ambient: Color,
    modifier: Modifier = Modifier,
) {
    val palette = LocalPalette.current
    val motion = LocalMotion.current
    val image by produceState<ImageBitmap?>(null, custom) { value = custom?.let { store.load(it) } }
    val glow by animateColorAsState(ambient, motion.ambient(), label = "ambient")

    Box(modifier.fillMaxSize().background(palette.background)) {
        Crossfade(targetState = builtIn to image, animationSpec = motion.ambient(), label = "wallpaper") { (scene, picture) ->
            if (picture != null) {
                Image(picture, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            } else {
                Canvas(Modifier.fillMaxSize()) { drawScene(scene, palette.background, palette.isLight) }
            }
        }
        val hasPicture = image != null
        Canvas(Modifier.fillMaxSize()) {
            if (glow.alpha > 0f) {
                drawRect(
                    Brush.radialGradient(
                        listOf(glow.copy(alpha = 0.22f * glow.alpha), Color.Transparent),
                        center = Offset(size.width * 0.2f, size.height * 0.35f),
                        radius = size.width * 0.55f,
                    ),
                )
            }
            // Scrim: keeps text contrast regardless of what the wallpaper is.
            val scrim = palette.background
            drawRect(
                Brush.verticalGradient(
                    0f to scrim.copy(alpha = 0.55f),
                    0.35f to scrim.copy(alpha = if (hasPicture) 0.35f else 0.05f),
                    1f to scrim.copy(alpha = 0.92f),
                ),
            )
            drawRect(Brush.horizontalGradient(0f to scrim.copy(alpha = 0.6f), 0.65f to Color.Transparent))
        }
    }
}

private class Scene(val sky: Color, val light: Color, val far: Color, val near: Color)

private fun sceneColors(wallpaper: BuiltInWallpaper): Scene = when (wallpaper) {
    BuiltInWallpaper.HORIZON -> Scene(Color(0xFF101B33), Color(0xFF6E7FB8), Color(0xFF18213A), Color(0xFF0B101F))
    BuiltInWallpaper.AURORA -> Scene(Color(0xFF07181C), Color(0xFF3FAE8C), Color(0xFF0E2A2C), Color(0xFF07151A))
    BuiltInWallpaper.EMBER -> Scene(Color(0xFF1F1013), Color(0xFFD07A4A), Color(0xFF2C1719), Color(0xFF150B0E))
    BuiltInWallpaper.TIDE -> Scene(Color(0xFF071726), Color(0xFF3B86B5), Color(0xFF0C2538), Color(0xFF07131F))
    BuiltInWallpaper.PLAIN -> Scene(Color.Transparent, Color.Transparent, Color.Transparent, Color.Transparent)
}

/** An original layered landscape: sky, one soft light source, two ridge lines. */
private fun DrawScope.drawScene(wallpaper: BuiltInWallpaper, background: Color, isLight: Boolean) {
    if (wallpaper == BuiltInWallpaper.PLAIN) return
    val colors = sceneColors(wallpaper)
    val wash = if (isLight) 0.28f else 1f
    drawRect(Brush.verticalGradient(listOf(background, colors.sky.copy(alpha = wash))))
    drawRect(
        Brush.radialGradient(
            listOf(colors.light.copy(alpha = 0.55f * wash), Color.Transparent),
            center = Offset(size.width * 0.74f, size.height * 0.3f),
            radius = size.width * 0.42f,
        ),
    )
    ridge(colors.far.copy(alpha = wash), listOf(0.62f, 0.50f, 0.66f, 0.46f, 0.58f, 0.52f))
    ridge(colors.near.copy(alpha = wash), listOf(0.74f, 0.82f, 0.68f, 0.80f, 0.72f, 0.86f))
}

private fun DrawScope.ridge(color: Color, heights: List<Float>) {
    val step = size.width / (heights.size - 1)
    val path = Path().apply {
        moveTo(0f, size.height * heights.first())
        for (i in 1 until heights.size) {
            val previous = size.height * heights[i - 1]
            val next = size.height * heights[i]
            cubicTo(step * (i - 0.5f), previous, step * (i - 0.5f), next, step * i, next)
        }
        lineTo(size.width, size.height)
        lineTo(0f, size.height)
        close()
    }
    drawPath(path, color)
}

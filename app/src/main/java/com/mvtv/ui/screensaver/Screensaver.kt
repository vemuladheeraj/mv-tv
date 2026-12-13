package com.mvtv.ui.screensaver

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.mvtv.R
import com.mvtv.domain.BuiltInWallpaper
import com.mvtv.platform.WallpaperStore
import com.mvtv.ui.components.WallpaperLayer
import com.mvtv.ui.components.rememberNow
import com.mvtv.ui.theme.LocalMotion
import com.mvtv.ui.theme.LocalPalette
import com.mvtv.ui.theme.Space
import kotlinx.coroutines.delay

private const val SCENE_MILLIS = 30_000L

/**
 * In-launcher idle view. It holds no wake lock, so the TV still sleeps on its own schedule.
 * The clock moves with each scene to avoid burn-in.
 */
@Composable
fun Screensaver(wallpapers: WallpaperStore, custom: String?) {
    var step by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(SCENE_MILLIS)
            step++
        }
    }
    val scenes = BuiltInWallpaper.entries - BuiltInWallpaper.PLAIN
    val now by rememberNow()
    val palette = LocalPalette.current
    val lift by animateDpAsState(((step % 4) * 28).dp, LocalMotion.current.ambient(), label = "drift")

    Box(Modifier.fillMaxSize().testTag("screensaver")) {
        WallpaperLayer(scenes[step % scenes.size], custom, wallpapers, Color.Transparent)
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .offset(y = -lift)
                .padding(horizontal = Space.safeH, vertical = Space.xl),
        ) {
            Text(now.time, style = MaterialTheme.typography.displayLarge, color = palette.text)
            Text(now.date, style = MaterialTheme.typography.titleMedium, color = palette.textMuted)
        }
        Text(
            stringResource(R.string.brand_statement),
            modifier = Modifier.align(Alignment.BottomEnd).padding(horizontal = Space.safeH, vertical = Space.xl),
            style = MaterialTheme.typography.labelLarge,
            color = palette.textMuted,
        )
    }
}

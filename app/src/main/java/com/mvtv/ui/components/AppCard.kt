package com.mvtv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Glow
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.mvtv.domain.AppEntry
import com.mvtv.domain.CardSize
import com.mvtv.platform.AppArt
import com.mvtv.platform.IconLoader
import com.mvtv.ui.theme.LocalMotion
import com.mvtv.ui.theme.LocalPalette
import com.mvtv.ui.theme.Radius
import com.mvtv.ui.theme.Space

val CardSize.dimensions: DpSize
    get() = when (this) {
        CardSize.COMPACT -> DpSize(132.dp, 74.dp)
        CardSize.STANDARD -> DpSize(156.dp, 88.dp)
        CardSize.LARGE -> DpSize(196.dp, 110.dp)
    }

@Composable
fun rememberArt(icons: IconLoader, app: AppEntry?): AppArt? {
    val art by produceState(initialValue = app?.let(icons::cached), app) {
        value = app?.let { icons.load(it) }
    }
    return art
}

/** The 16:9 focusable tile every row and grid is built from. */
@Composable
fun FocusCard(
    size: DpSize,
    caption: String,
    onClick: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val palette = LocalPalette.current
    val motion = LocalMotion.current
    val shape = RoundedCornerShape(Radius.card)
    var focused by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier.width(size.width),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            onClick = onClick,
            onLongClick = onMenu,
            modifier = modifier
                .width(size.width)
                .height(size.height)
                .onFocusChanged { focused = it.isFocused }
                .onMenuKey(onMenu)
                .semantics { contentDescription = caption },
            shape = ClickableSurfaceDefaults.shape(shape),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = palette.surface,
                contentColor = palette.text,
                focusedContainerColor = palette.surfaceHigh,
                focusedContentColor = palette.text,
                pressedContainerColor = palette.surfaceHigh,
                pressedContentColor = palette.text,
            ),
            scale = ClickableSurfaceDefaults.scale(focusedScale = motion.focusScale),
            border = ClickableSurfaceDefaults.border(
                focusedBorder = Border(BorderStroke(2.dp, palette.focusRing), shape = shape),
            ),
            glow = ClickableSurfaceDefaults.glow(focusedGlow = Glow(palette.focusRing.copy(alpha = 0.35f), 12.dp)),
        ) { content() }
        Text(
            caption,
            style = MaterialTheme.typography.labelMedium,
            color = if (focused) palette.text else palette.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun AppArtwork(art: AppArt?, height: Dp, badge: String? = null) {
    val palette = LocalPalette.current
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when {
            art == null -> Unit
            art.isBanner -> Image(art.image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else -> {
                val wash = art.tint.copy(alpha = 0.28f).compositeOver(palette.surface)
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(wash, palette.surface))))
                Image(art.image, null, Modifier.size(height * 0.56f))
            }
        }
        if (badge != null) {
            Text(
                badge,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(Space.xs)
                    .background(palette.background.copy(alpha = 0.8f), RoundedCornerShape(4.dp))
                    .padding(horizontal = 6.dp, vertical = 1.dp),
                style = MaterialTheme.typography.labelMedium,
                color = palette.textMuted,
            )
        }
    }
}

@Composable
fun AppCard(
    app: AppEntry,
    icons: IconLoader,
    size: DpSize,
    onClick: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = app.label,
) {
    FocusCard(size, title, onClick, onMenu, modifier) {
        AppArtwork(rememberArt(icons, app), size.height, badge = if (app.isTvApp) null else "Mobile")
    }
}

/** A shortcut whose app is not installed: typographic, dimmed, and still selectable. */
@Composable
fun MissingCard(
    title: String,
    size: DpSize,
    onClick: () -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FocusCard(size, title, onClick, onMenu, modifier) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.alpha(0.65f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text("Not installed", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

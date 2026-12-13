package com.mvtv.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.mvtv.ui.theme.LocalMotion
import com.mvtv.ui.theme.LocalPalette
import com.mvtv.ui.theme.Radius
import com.mvtv.ui.theme.Space

/** Calls [action] when the remote's Menu key is released on the focused element. */
fun Modifier.onMenuKey(action: () -> Unit): Modifier = onKeyEvent {
    if (it.key == Key.Menu && it.type == KeyEventType.KeyUp) {
        action()
        true
    } else {
        false
    }
}

/** Text and/or icon button: translucent at rest, solid accent when focused. */
@Composable
fun PillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    icon: ImageVector? = null,
    description: String? = label,
    selected: Boolean = false,
) {
    val palette = LocalPalette.current
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { if (description != null) contentDescription = description },
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(Radius.PILL_PERCENT)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) palette.surfaceHigh else palette.surface.copy(alpha = 0.6f),
            contentColor = palette.text,
            focusedContainerColor = palette.accent,
            focusedContentColor = palette.onAccent,
            pressedContainerColor = palette.accent,
            pressedContentColor = palette.onAccent,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = LocalMotion.current.focusScale),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (label == null) Space.s else Space.m, vertical = Space.s),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.s),
        ) {
            if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            if (label != null) Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Full-width list row used by panels and settings. */
@Composable
fun ListRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
    subtitle: String? = null,
) {
    val palette = LocalPalette.current
    val shape = RoundedCornerShape(Radius.card)
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = ClickableSurfaceDefaults.shape(shape),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = Color.Transparent,
            contentColor = palette.text,
            focusedContainerColor = palette.accent,
            focusedContentColor = palette.onAccent,
            pressedContainerColor = palette.accent,
            pressedContentColor = palette.onAccent,
        ),
        scale = ClickableSurfaceDefaults.scale(focusedScale = 1f),
        border = ClickableSurfaceDefaults.border(
            focusedBorder = Border(BorderStroke(1.dp, palette.focusRing), shape = shape),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Space.m, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                if (subtitle != null) Text(subtitle, style = MaterialTheme.typography.bodyMedium)
            }
            if (value != null) Text(value, style = MaterialTheme.typography.labelLarge)
        }
    }
}

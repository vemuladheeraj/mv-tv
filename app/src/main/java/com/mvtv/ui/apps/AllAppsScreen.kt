package com.mvtv.ui.apps

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.testTag
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.mvtv.domain.AppCategory
import com.mvtv.domain.AppEntry
import com.mvtv.domain.SortOrder
import com.mvtv.domain.focusKeyAfterChange
import com.mvtv.platform.IconLoader
import com.mvtv.ui.UiState
import com.mvtv.ui.components.AppCard
import com.mvtv.ui.components.FocusMemory
import com.mvtv.ui.components.PillButton
import com.mvtv.ui.components.dimensions
import com.mvtv.ui.components.remembersFocus
import com.mvtv.ui.theme.LocalPalette
import com.mvtv.ui.theme.Space

@Composable
fun AllAppsScreen(
    state: UiState,
    icons: IconLoader,
    focus: FocusMemory,
    overlayOpen: Boolean,
    onOpen: (AppEntry) -> Unit,
    onMenu: (AppEntry) -> Unit,
    onSort: (SortOrder) -> Unit,
) {
    val palette = LocalPalette.current
    var category by rememberSaveable { mutableStateOf<AppCategory?>(null) }
    // Only offer filters that would show something.
    val categories = AppCategory.entries.filter { c -> state.apps.any { it.category == c } }
    val selected = category?.takeIf { it in categories }
    val apps = if (selected == null) state.apps else state.apps.filter { it.category == selected }
    val keys = apps.map { "grid:${it.packageName}" }
    val size = state.settings.cardSize.dimensions
    val grid = rememberLazyGridState()

    var hasFocus by remember { mutableStateOf(false) }
    val previousKeys = remember { mutableStateOf(keys) }
    val coveredKey = remember { mutableStateOf<String?>(null) }
    val focusedAtChange = remember(keys) { focus.lastKey }
    LaunchedEffect(keys, overlayOpen, state.appsLoaded) {
        if (overlayOpen) {
            if (coveredKey.value == null) coveredKey.value = focus.lastKey
            return@LaunchedEffect
        }
        if (!state.appsLoaded) return@LaunchedEffect
        val uncovered = coveredKey.value
        coveredKey.value = null
        if (uncovered != null) focus.lastKey = uncovered
        val before = previousKeys.value
        previousKeys.value = keys
        val last = if (uncovered != null) uncovered else focusedAtChange
        val removed = last != null && last.startsWith("grid:") && last !in keys
        if (removed) focus.lastKey = focusKeyAfterChange(before, keys, last)
        if (uncovered != null || removed || !hasFocus) {
            val index = keys.indexOf(focus.lastKey)
            if (index >= 0 && grid.layoutInfo.visibleItemsInfo.none { it.index == index }) grid.scrollToItem(index)
            focus.restore(keys.firstOrNull(), "filter:all")
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .onFocusChanged { hasFocus = it.hasFocus }
            .testTag("all-apps"),
    ) {
        Column(Modifier.padding(start = Space.safeH, end = Space.safeH, top = Space.safeV)) {
            Text("All apps", style = MaterialTheme.typography.headlineMedium, color = palette.text)
            Row(
                Modifier.fillMaxWidth().padding(top = Space.m),
                horizontalArrangement = Arrangement.spacedBy(Space.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PillButton(
                    { category = null },
                    Modifier.remembersFocus(focus, "filter:all"),
                    label = "All",
                    selected = selected == null,
                )
                if (categories.size > 1) {
                    categories.forEach { c ->
                        PillButton(
                            { category = c },
                            Modifier.remembersFocus(focus, "filter:${c.name}"),
                            label = c.title,
                            selected = selected == c,
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                val order = state.settings.sortOrder
                PillButton(
                    { onSort(SortOrder.entries[(order.ordinal + 1) % SortOrder.entries.size]) },
                    Modifier.remembersFocus(focus, "filter:sort"),
                    label = "Sort: ${order.title}",
                )
            }
        }
        if (apps.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    if (state.appsLoaded) "No apps to show" else "Looking for apps…",
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textMuted,
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(size.width),
                state = grid,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = Space.safeH, vertical = Space.l),
                horizontalArrangement = Arrangement.spacedBy(Space.m),
                verticalArrangement = Arrangement.spacedBy(Space.m),
            ) {
                items(apps, key = { it.packageName }) { app ->
                    Box(contentAlignment = Alignment.TopCenter) {
                        AppCard(
                            app, icons, size,
                            onClick = { onOpen(app) },
                            onMenu = { onMenu(app) },
                            modifier = Modifier.remembersFocus(focus, "grid:${app.packageName}"),
                        )
                    }
                }
            }
        }
    }
}

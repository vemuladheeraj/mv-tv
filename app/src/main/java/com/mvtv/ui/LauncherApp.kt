package com.mvtv.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.mvtv.domain.AppEntry
import com.mvtv.domain.FavouriteItem
import com.mvtv.domain.ThemeId
import com.mvtv.ui.apps.AllAppsScreen
import com.mvtv.ui.components.FocusMemory
import com.mvtv.ui.components.WallpaperLayer
import com.mvtv.ui.components.rememberArt
import com.mvtv.ui.home.HomeActions
import com.mvtv.ui.home.HomeScreen
import com.mvtv.ui.screensaver.Screensaver
import com.mvtv.ui.settings.SettingsScreen
import com.mvtv.ui.theme.LocalPalette
import com.mvtv.ui.theme.MvTvTheme
import com.mvtv.ui.theme.Space
import kotlinx.coroutines.delay

@Composable
fun LauncherApp(viewModel: LauncherViewModel, idle: Boolean) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val settings = state.settings
    MvTvTheme(settings.theme, settings.accent, settings.motion) {
        val palette = LocalPalette.current
        Box(Modifier.fillMaxSize().background(palette.background)) {
            // Nothing is drawn until preferences are read, so the theme never flashes.
            if (state.ready) Content(viewModel, state, idle)
        }
    }
}

@Composable
private fun Content(viewModel: LauncherViewModel, state: UiState, idle: Boolean) {
    val screen by viewModel.screen.collectAsStateWithLifecycle()
    val homePresses by viewModel.homePresses.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val icons = viewModel.container.icons
    val settings = state.settings

    var panel by remember { mutableStateOf<Panel?>(null) }
    var focusedApp by remember { mutableStateOf<AppEntry?>(null) }
    val seenHomePresses = remember { mutableStateOf(homePresses) }
    LaunchedEffect(homePresses) {
        if (homePresses != seenHomePresses.value) {
            seenHomePresses.value = homePresses
            panel = null
        }
    }

    var isDefaultHome by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        isDefaultHome = viewModel.container.launcher.isDefaultHome()
        onPauseOrDispose { }
    }

    val homeFocus = remember { FocusMemory() }
    val gridFocus = remember { FocusMemory() }
    val screens = rememberSaveableStateHolder()

    val actions = remember(viewModel) {
        object : HomeActions {
            override fun openApp(app: AppEntry) = viewModel.open(app)
            override fun openAllApps() = viewModel.navigate(Screen.ALL_APPS)
            override fun openSettings() = viewModel.navigate(Screen.SETTINGS)
            override fun openNetworkSettings() = viewModel.openNetworkSettings()
            override fun appMenu(app: AppEntry, favouriteId: String?) {
                panel = Panel.AppMenu(app, favouriteId)
            }

            override fun missingMenu(item: FavouriteItem.Missing) {
                panel = Panel.MissingMenu(item)
            }

            override fun addFavourite() {
                panel = Panel.PickApp(null)
            }
        }
    }

    val tint = rememberArt(icons, focusedApp.takeIf { screen == Screen.HOME })?.tint ?: Color.Transparent
    WallpaperLayer(settings.wallpaper, settings.customWallpaper, viewModel.container.wallpapers, tint)

    BackHandler(enabled = screen != Screen.HOME) { viewModel.navigate(Screen.HOME) }

    screens.SaveableStateProvider(screen) {
        when (screen) {
            Screen.HOME -> HomeScreen(
                state, icons, homeFocus, actions,
                overlayOpen = panel != null || idle,
                homePresses = homePresses,
                consumeBack = isDefaultHome,
                onFocusedApp = { focusedApp = it },
            )
            Screen.ALL_APPS -> AllAppsScreen(
                state, icons, gridFocus,
                overlayOpen = panel != null || idle,
                onOpen = viewModel::open,
                onMenu = { panel = Panel.AppMenu(it, null) },
                onSort = { viewModel.update { copy(sortOrder = it) } },
            )
            Screen.SETTINGS -> SettingsScreen(state, viewModel, overlayOpen = panel != null || idle) { panel = it }
        }
    }

    panel?.let { open -> PanelHost(open, state, viewModel) { panel = it } }

    message?.let { text ->
        LaunchedEffect(text) {
            delay(3_500)
            viewModel.message.value = null
        }
        Box(Modifier.fillMaxSize().padding(Space.safeV), contentAlignment = Alignment.BottomCenter) {
            val palette = LocalPalette.current
            Text(
                text,
                modifier = Modifier
                    .background(palette.surfaceHigh, RoundedCornerShape(24.dp))
                    .padding(horizontal = Space.l, vertical = 12.dp),
                style = MaterialTheme.typography.bodyLarge,
                color = palette.text,
            )
        }
    }

    // Always dark, whatever the theme: a bright idle screen is hard on the panel and the room.
    if (idle) {
        MvTvTheme(ThemeId.MIDNIGHT, settings.accent, settings.motion) {
            Screensaver(viewModel.container.wallpapers, settings.customWallpaper)
        }
    }
}

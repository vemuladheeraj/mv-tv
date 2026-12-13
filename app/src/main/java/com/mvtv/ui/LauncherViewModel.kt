package com.mvtv.ui

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mvtv.AppContainer
import com.mvtv.domain.AppCatalog
import com.mvtv.domain.AppEntry
import com.mvtv.domain.FavouriteItem
import com.mvtv.domain.Favourites
import com.mvtv.domain.LauncherSettings
import com.mvtv.domain.recordLaunch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class Screen { HOME, ALL_APPS, SETTINGS }

data class UiState(
    val ready: Boolean = false,
    val appsLoaded: Boolean = false,
    val settings: LauncherSettings = LauncherSettings(),
    val favourites: List<FavouriteItem> = emptyList(),
    val recents: List<AppEntry> = emptyList(),
    val apps: List<AppEntry> = emptyList(),
    val hidden: List<AppEntry> = emptyList(),
)

class LauncherViewModel(
    val container: AppContainer,
    private val saved: SavedStateHandle,
) : ViewModel() {
    val state: StateFlow<UiState> =
        combine(container.settings.settings, container.apps.apps) { settings, loaded ->
            val apps = loaded.orEmpty()
            UiState(
                ready = true,
                appsLoaded = loaded != null,
                settings = settings,
                // Until the first scan ends, do not flash "not installed" cards.
                favourites = if (loaded == null) {
                    emptyList()
                } else {
                    Favourites.resolve(settings.favourites, apps, settings.shortcutLinks, settings.hidden)
                },
                recents = AppCatalog.recents(apps, settings),
                apps = AppCatalog.visible(apps, settings),
                hidden = AppCatalog.hidden(apps, settings),
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    val screen: StateFlow<Screen> = saved.getStateFlow(SCREEN, Screen.HOME)

    /** Increments each time Home is pressed while the launcher is already in front. */
    val homePresses = MutableStateFlow(0)

    val message = MutableStateFlow<String?>(null)

    fun navigate(to: Screen) {
        saved[SCREEN] = to
    }

    /**
     * Home button. Coming back from another app keeps the user's place; pressing it again on the
     * launcher itself starts over at the first favourite.
     */
    fun goHome(alreadyInFront: Boolean) {
        navigate(Screen.HOME)
        if (alreadyInFront) homePresses.value++
    }

    fun update(transform: LauncherSettings.() -> LauncherSettings) {
        viewModelScope.launch { container.settings.update { it.transform() } }
    }

    fun resetAll() {
        viewModelScope.launch { container.settings.reset() }
        show("Settings restored to defaults")
    }

    fun open(app: AppEntry) {
        if (container.launcher.launch(app)) {
            update { recordLaunch(app.packageName) }
        } else {
            show("${app.label} could not be opened")
            container.apps.refresh()
        }
    }

    fun openStore(packageName: String) {
        if (!container.launcher.openStoreListing(packageName)) show("Google Play Store is not available on this device")
    }

    fun openAppInfo(packageName: String) {
        if (!container.launcher.openAppInfo(packageName)) show("App settings are not available on this device")
    }

    fun openNetworkSettings() {
        if (!container.launcher.openNetworkSettings()) show("Network settings are not available")
    }

    fun importWallpaper(uri: Uri) {
        viewModelScope.launch {
            val name = container.wallpapers.import(uri)
            if (name == null) {
                show("That picture could not be read")
            } else {
                container.settings.update { it.copy(customWallpaper = name) }
                show("Wallpaper updated")
            }
        }
    }

    fun show(text: String) {
        message.value = text
    }

    private companion object {
        const val SCREEN = "screen"
    }
}

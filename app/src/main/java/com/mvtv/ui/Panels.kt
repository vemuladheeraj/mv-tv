package com.mvtv.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.mvtv.domain.AppEntry
import com.mvtv.domain.FavouriteItem
import com.mvtv.domain.Favourites
import com.mvtv.domain.Shortcuts
import com.mvtv.domain.hide
import com.mvtv.domain.isFavourite
import com.mvtv.domain.linkShortcut
import com.mvtv.domain.toggleFavourite
import com.mvtv.domain.unhide
import com.mvtv.ui.components.ListRow
import com.mvtv.ui.components.SidePanel

/** The side sheet currently open, if any. */
sealed interface Panel {
    data class AppMenu(val app: AppEntry, val favouriteId: String?) : Panel
    data class MissingMenu(val item: FavouriteItem.Missing) : Panel

    /** Choose an app: to add as favourite, or to stand in for [shortcutId]. */
    data class PickApp(val shortcutId: String?) : Panel
}

/** Focuses the row carrying the returned modifier when its panel appears. */
@Composable
private fun initialFocus(panelKey: Any): Modifier {
    val requester = remember(panelKey) { FocusRequester() }
    LaunchedEffect(panelKey) {
        withFrameNanos { }
        runCatching { requester.requestFocus() }
    }
    return Modifier.focusRequester(requester)
}

@Composable
fun PanelHost(panel: Panel, state: UiState, viewModel: LauncherViewModel, show: (Panel?) -> Unit) {
    val dismiss = { show(null) }
    val settings = state.settings
    val visibleIds = state.favourites.map { it.id }

    fun move(id: String, delta: Int) {
        viewModel.update { copy(favourites = Favourites.move(favourites, visibleIds, id, delta)) }
    }

    key(panel) {
        when (panel) {
            is Panel.AppMenu -> {
                val app = panel.app
                val note = if (app.isTvApp) null else "Made for phones; may not suit a remote"
                SidePanel(app.label, dismiss, subtitle = note) {
                    ListRow("Open", { dismiss(); viewModel.open(app) }, initialFocus(panel))
                    if (app.packageName in settings.hidden) {
                        ListRow("Unhide", { viewModel.update { unhide(app.packageName) }; dismiss() })
                    } else {
                        ListRow(
                            if (settings.isFavourite(app.packageName)) "Remove from favourites" else "Add to favourites",
                            { viewModel.update { toggleFavourite(app.packageName) }; dismiss() },
                        )
                        val id = panel.favouriteId
                        if (id != null) {
                            ListRow("Move left", { move(id, -1) })
                            ListRow("Move right", { move(id, 1) })
                            val shortcut = Favourites.shortcutId(id)
                            if (shortcut != null) ListRow("Use a different app", { show(Panel.PickApp(shortcut)) })
                        }
                        ListRow("Hide", { viewModel.update { hide(app.packageName) }; dismiss() })
                    }
                    ListRow("App info / uninstall", { dismiss(); viewModel.openAppInfo(app.packageName) })
                }
            }

            is Panel.MissingMenu -> {
                val shortcut = panel.item.shortcut
                val isStore = Shortcuts.PLAY_STORE_PACKAGE in shortcut.packages
                val subtitle = if (isStore) "Google Play Store is not available on this device" else "Not installed on this TV"
                SidePanel(shortcut.title, dismiss, subtitle = subtitle) {
                    val first = initialFocus(panel)
                    if (!isStore) {
                        ListRow("Get from Play Store", { dismiss(); viewModel.openStore(shortcut.packages.first()) }, first)
                    }
                    ListRow(
                        "Use an installed app",
                        { show(Panel.PickApp(shortcut.id)) },
                        if (isStore) first else Modifier,
                    )
                    ListRow("Move left", { move(panel.item.id, -1) })
                    ListRow("Move right", { move(panel.item.id, 1) })
                    ListRow(
                        "Remove from favourites",
                        { viewModel.update { copy(favourites = Favourites.remove(favourites, panel.item.id)) }; dismiss() },
                    )
                }
            }

            is Panel.PickApp -> {
                val shortcut = panel.shortcutId?.let(Shortcuts::byId)
                val choices =
                    if (shortcut != null) state.apps else state.apps.filter { !settings.isFavourite(it.packageName) }
                val title = if (shortcut == null) "Add to favourites" else "Choose app for ${shortcut.title}"
                SidePanel(title, dismiss) {
                    val first = initialFocus(panel)
                    if (choices.isEmpty()) ListRow("Every app is already a favourite", dismiss, first)
                    choices.forEachIndexed { index, app ->
                        ListRow(
                            app.label,
                            {
                                viewModel.update {
                                    if (shortcut == null) {
                                        toggleFavourite(app.packageName)
                                    } else {
                                        linkShortcut(shortcut.id, app.packageName)
                                    }
                                }
                                dismiss()
                            },
                            if (index == 0) first else Modifier,
                        )
                    }
                }
            }
        }
    }
}

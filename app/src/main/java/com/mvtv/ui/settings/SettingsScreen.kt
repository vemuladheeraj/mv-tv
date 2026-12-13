package com.mvtv.ui.settings

import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.mvtv.BuildConfig
import com.mvtv.R
import com.mvtv.domain.AccentId
import com.mvtv.domain.BuiltInWallpaper
import com.mvtv.domain.CardSize
import com.mvtv.domain.FavouriteItem
import com.mvtv.domain.LauncherSettings
import com.mvtv.domain.MotionLevel
import com.mvtv.domain.SCREENSAVER_CHOICES
import com.mvtv.domain.SortOrder
import com.mvtv.domain.ThemeId
import com.mvtv.domain.restoreDefaultFavourites
import com.mvtv.domain.unhide
import com.mvtv.platform.NetworkState
import com.mvtv.platform.deviceInfo
import com.mvtv.platform.networkState
import com.mvtv.ui.LauncherViewModel
import com.mvtv.ui.Panel
import com.mvtv.ui.UiState
import com.mvtv.ui.components.ListRow
import com.mvtv.ui.theme.LocalPalette
import com.mvtv.ui.theme.Space

private enum class Section(val title: String) {
    APPEARANCE("Appearance"),
    HOME("Home layout"),
    APPS("Apps"),
    MOTION("Motion & idle"),
    LAUNCHER("Default launcher"),
    SYSTEM("System"),
}

private inline fun <reified T : Enum<T>> T.next(): T = enumValues<T>()[(ordinal + 1) % enumValues<T>().size]

private fun onOff(value: Boolean) = if (value) "On" else "Off"

@Composable
fun SettingsScreen(state: UiState, viewModel: LauncherViewModel, overlayOpen: Boolean, show: (Panel) -> Unit) {
    val palette = LocalPalette.current
    var section by rememberSaveable { mutableStateOf(Section.APPEARANCE) }
    val railRequesters = remember { Section.entries.associateWith { FocusRequester() } }
    var hasFocus by remember { mutableStateOf(false) }
    val firstRow = remember { FocusRequester() }
    val first = Modifier.focusRequester(firstRow)

    LaunchedEffect(overlayOpen) {
        if (overlayOpen) return@LaunchedEffect
        withFrameNanos { }
        if (!hasFocus) runCatching { railRequesters.getValue(section).requestFocus() }
    }

    Row(
        Modifier
            .fillMaxSize()
            .onFocusChanged { hasFocus = it.hasFocus }
            .testTag("settings")
            .padding(horizontal = Space.safeH, vertical = Space.safeV),
        horizontalArrangement = Arrangement.spacedBy(Space.xl),
    ) {
        Column(
            Modifier
                .width(220.dp)
                .fillMaxHeight()
                // Coming back from the right lands on the current section, not the nearest row.
                .focusProperties { onEnter = { railRequesters.getValue(section).requestFocus() } }
                .focusGroup(),
            verticalArrangement = Arrangement.spacedBy(Space.xs),
        ) {
            Text("Settings", style = MaterialTheme.typography.headlineMedium, color = palette.text)
            Column(Modifier.padding(top = Space.m)) {
                Section.entries.forEach { s ->
                    ListRow(
                        s.title,
                        { section = s },
                        Modifier
                            .focusRequester(railRequesters.getValue(s))
                            .onFocusChanged { if (it.isFocused) section = s },
                        value = if (s == section) "›" else null,
                    )
                }
            }
        }
        LazyColumn(
            Modifier
                .fillMaxSize()
                .focusProperties {
                    onEnter = { if (requestedFocusDirection == FocusDirection.Right) firstRow.requestFocus() }
                }
                .focusGroup(),
            verticalArrangement = Arrangement.spacedBy(Space.xs),
        ) {
            when (section) {
                Section.APPEARANCE -> appearance(state.settings, viewModel, first)
                Section.HOME -> homeLayout(state.settings, viewModel, first)
                Section.APPS -> apps(state, viewModel, show, first)
                Section.MOTION -> motion(state.settings, viewModel, first)
                Section.LAUNCHER -> item { DefaultLauncher(viewModel, first) }
                Section.SYSTEM -> item { SystemDashboard(state, viewModel, first) }
            }
        }
    }
}

private fun LazyListScope.heading(text: String) {
    item(key = "heading:$text") {
        Text(
            text,
            modifier = Modifier.padding(start = Space.m, top = Space.m, bottom = Space.xs),
            style = MaterialTheme.typography.labelLarge,
            color = LocalPalette.current.textMuted,
        )
    }
}

private fun LazyListScope.appearance(settings: LauncherSettings, viewModel: LauncherViewModel, first: Modifier) {
    item {
        ListRow("Theme", { viewModel.update { copy(theme = theme.next<ThemeId>()) } }, first, value = settings.theme.title)
    }
    item {
        ListRow(
            "Accent colour",
            { viewModel.update { copy(accent = accent.next<AccentId>()) } },
            value = settings.accent.title,
        )
    }
    item {
        ListRow(
            "Wallpaper",
            {
                viewModel.update {
                    if (customWallpaper != null) {
                        copy(customWallpaper = null)
                    } else {
                        copy(wallpaper = wallpaper.next<BuiltInWallpaper>())
                    }
                }
            },
            value = if (settings.customWallpaper != null) "Your picture" else settings.wallpaper.title,
        )
    }
    item { CustomWallpapers(settings, viewModel) }
}

@Composable
private fun CustomWallpapers(settings: LauncherSettings, viewModel: LauncherViewModel) {
    val context = LocalContext.current
    val store = viewModel.container.wallpapers
    var revision by remember { mutableIntStateOf(0) }
    val images by produceState(emptyList<String>(), settings.customWallpaper, revision) { value = store.list() }
    // Files may have been copied in while the launcher was in the background.
    LifecycleResumeEffect(Unit) {
        revision++
        onPauseOrDispose { }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) viewModel.importWallpaper(uri)
    }
    val hasPicker = remember {
        val intent = Intent(Intent.ACTION_GET_CONTENT).setType("image/*").addCategory(Intent.CATEGORY_OPENABLE)
        val target = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        // TVs without a file picker ship a stub that only shows an error.
        target != null && !target.activityInfo.packageName.contains("frameworkpackagestubs")
    }
    Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        if (hasPicker) {
            ListRow(
                "Choose a picture…",
                { runCatching { picker.launch("image/*") }.onFailure { viewModel.show("No picker available") } },
            )
        } else {
            ListRow(
                "Add your own picture",
                { viewModel.show("Share an image to MvTV from a file manager, or copy it with adb") },
                subtitle = "This TV has no picture picker. Share an image to MvTV, or copy it to " +
                    (store.externalDir?.path ?: "the app folder"),
            )
        }
        images.forEachIndexed { index, name ->
            ListRow(
                "Your picture ${index + 1}",
                { viewModel.update { copy(customWallpaper = name) } },
                value = if (settings.customWallpaper == name) "Selected" else null,
            )
        }
    }
}

private fun LazyListScope.homeLayout(settings: LauncherSettings, viewModel: LauncherViewModel, first: Modifier) {
    item {
        ListRow("Card size", { viewModel.update { copy(cardSize = cardSize.next<CardSize>()) } }, first, value = settings.cardSize.title)
    }
    item { ListRow("Clock", { viewModel.update { copy(showClock = !showClock) } }, value = onOff(settings.showClock)) }
    item { ListRow("Date", { viewModel.update { copy(showDate = !showDate) } }, value = onOff(settings.showDate)) }
    item {
        ListRow("Greeting", { viewModel.update { copy(showGreeting = !showGreeting) } }, value = onOff(settings.showGreeting))
    }
    item {
        ListRow(
            "Recently opened row",
            { viewModel.update { copy(showRecents = !showRecents) } },
            value = onOff(settings.showRecents),
            subtitle = "Only apps opened from this launcher",
        )
    }
    item {
        ListRow(
            "Clear recent and usage history",
            {
                viewModel.update { copy(recents = emptyList(), launchCounts = emptyMap()) }
                viewModel.show("History cleared")
            },
        )
    }
}

private fun LazyListScope.apps(
    state: UiState,
    viewModel: LauncherViewModel,
    show: (Panel) -> Unit,
    first: Modifier,
) {
    val settings = state.settings
    item {
        ListRow("Sort apps by", { viewModel.update { copy(sortOrder = sortOrder.next<SortOrder>()) } }, first, value = settings.sortOrder.title)
    }
    item {
        ListRow(
            "Show phone apps",
            { viewModel.update { copy(showPhoneApps = !showPhoneApps) } },
            value = onOff(settings.showPhoneApps),
            subtitle = "Sideloaded apps without a TV screen",
        )
    }
    heading("Favourites (select to rearrange or remove)")
    state.favourites.forEach { item ->
        item(key = "fav:${item.id}") {
            ListRow(
                item.title,
                {
                    show(
                        when (item) {
                            is FavouriteItem.Installed -> Panel.AppMenu(item.app, item.id)
                            is FavouriteItem.Missing -> Panel.MissingMenu(item)
                        },
                    )
                },
                value = if (item is FavouriteItem.Missing) "Not installed" else null,
            )
        }
    }
    item(key = "add") { ListRow("Add a favourite…", { show(Panel.PickApp(null)) }) }
    item(key = "restore") {
        ListRow("Restore default favourites", { viewModel.update { restoreDefaultFavourites() } })
    }
    heading(if (state.hidden.isEmpty()) "No hidden apps" else "Hidden apps (select to unhide)")
    state.hidden.forEach { app ->
        item(key = "hidden:${app.packageName}") {
            ListRow(app.label, { viewModel.update { unhide(app.packageName) } }, value = "Unhide")
        }
    }
}

private fun LazyListScope.motion(settings: LauncherSettings, viewModel: LauncherViewModel, first: Modifier) {
    item {
        ListRow("Animations", { viewModel.update { copy(motion = motion.next<MotionLevel>()) } }, first, value = settings.motion.title)
    }
    item {
        ListRow(
            "Screensaver after",
            {
                viewModel.update {
                    val index = SCREENSAVER_CHOICES.indexOf(screensaverMinutes)
                    copy(screensaverMinutes = SCREENSAVER_CHOICES[(index + 1) % SCREENSAVER_CHOICES.size])
                }
            },
            value = if (settings.screensaverMinutes == 0) "Off" else "${settings.screensaverMinutes} min",
            subtitle = "While the launcher is on screen. Your TV's sleep timer still applies.",
        )
    }
}

@Composable
private fun DefaultLauncher(viewModel: LauncherViewModel, first: Modifier) {
    val launcher = viewModel.container.launcher
    var isDefault by remember { mutableStateOf(launcher.isDefaultHome()) }
    var redirectOn by remember { mutableStateOf(launcher.isHomeRedirectOn()) }
    LifecycleResumeEffect(Unit) {
        isDefault = launcher.isDefaultHome()
        redirectOn = launcher.isHomeRedirectOn()
        onPauseOrDispose { }
    }
    val roleRequest = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        isDefault = launcher.isDefaultHome()
        if (!isDefault) viewModel.show("Not changed. Some TVs only allow this through adb; see the README.")
    }
    Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        ListRow(
            "Use MvTV as home screen",
            {
                val request = launcher.homeRoleRequest()
                when {
                    isDefault -> viewModel.show("MvTV is already your home screen")
                    request != null -> roleRequest.launch(request)
                    !launcher.openHomeSettings() -> viewModel.show("This TV has no home-app setting; see the README")
                }
            },
            modifier = first,
            value = if (isDefault) "Active" else "Not set",
            subtitle = "Some manufacturers do not allow the home screen to be replaced.",
        )
        ListRow(
            "Replace the TV's home screen",
            { if (!launcher.openAccessibilitySettings()) viewModel.show("Not available on this TV") },
            value = if (redirectOn) "On" else "Off",
            subtitle = "If Home still opens the TV's own screen, turn on MvTV in Accessibility settings.",
        )
        ListRow("Home app settings", { if (!launcher.openHomeSettings()) viewModel.show("Not available on this TV") })
        ListRow("TV settings", { if (!launcher.openSystemSettings()) viewModel.show("Not available on this TV") })
    }
}

@Composable
private fun SystemDashboard(state: UiState, viewModel: LauncherViewModel, first: Modifier) {
    val context = LocalContext.current
    val info = remember { deviceInfo(context) }
    val network by remember { networkState(context) }.collectAsStateWithLifecycle(NetworkState.OFFLINE)
    var confirmReset by remember { mutableStateOf(false) }
    val rows = info + listOf(
        "Network" to network.title,
        "Installed apps" to "${state.apps.size + state.hidden.size} (${state.hidden.size} hidden)",
        stringResource(R.string.app_name) to "${BuildConfig.VERSION_NAME} · no ads, no tracking, no internet access",
        stringResource(R.string.brand_full_name) to stringResource(R.string.brand_tagline),
    )
    Column(verticalArrangement = Arrangement.spacedBy(Space.xs)) {
        // Focusable so the remote can scroll through them.
        rows.forEachIndexed { index, (label, value) ->
            ListRow(label, {}, if (index == 0) first else Modifier, value = value)
        }
        ListRow(
            if (confirmReset) "Press again to erase all preferences" else "Reset to defaults",
            {
                if (confirmReset) viewModel.resetAll()
                confirmReset = !confirmReset
            },
            Modifier.onFocusChanged { if (!it.isFocused) confirmReset = false },
        )
    }
}

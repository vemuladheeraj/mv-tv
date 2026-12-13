package com.mvtv.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import com.mvtv.domain.AppEntry
import com.mvtv.domain.FavouriteItem
import com.mvtv.domain.focusKeyAfterChange
import com.mvtv.platform.IconLoader
import com.mvtv.platform.NetworkState
import com.mvtv.platform.networkState
import com.mvtv.ui.UiState
import com.mvtv.ui.components.AppCard
import com.mvtv.ui.components.FocusCard
import com.mvtv.ui.components.FocusMemory
import com.mvtv.ui.components.MissingCard
import com.mvtv.ui.components.PillButton
import com.mvtv.ui.components.dimensions
import com.mvtv.ui.components.rememberNow
import com.mvtv.ui.components.remembersFocus
import com.mvtv.ui.theme.LocalPalette
import com.mvtv.ui.theme.Space
import kotlinx.coroutines.launch

/** What the user can do from the home screen. */
interface HomeActions {
    fun openApp(app: AppEntry)
    fun openAllApps()
    fun openSettings()
    fun openNetworkSettings()
    fun appMenu(app: AppEntry, favouriteId: String?)
    fun missingMenu(item: FavouriteItem.Missing)
    fun addFavourite()
}

private const val ADD_KEY = "fav:add"

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    state: UiState,
    icons: IconLoader,
    focus: FocusMemory,
    actions: HomeActions,
    overlayOpen: Boolean,
    homePresses: Int,
    consumeBack: Boolean,
    onFocusedApp: (AppEntry?) -> Unit,
) {
    val settings = state.settings
    val size = settings.cardSize.dimensions
    val scroll = rememberScrollState()
    val scope = rememberCoroutineScope()
    var hasFocus by remember { mutableStateOf(false) }
    var heroTitle by remember { mutableStateOf<String?>(null) }

    val favouriteKeys = state.favourites.map { "fav:${it.id}" } + ADD_KEY
    val recentKeys = state.recents.map { "recent:${it.packageName}" }
    val appKeys = state.apps.map { "app:${it.packageName}" }
    val keys = favouriteKeys + recentKeys + appKeys

    // Give focus back after returning to this screen, closing a panel, or losing the focused item.
    val previousKeys = remember { mutableStateOf(keys) }
    // Where focus was when a panel or the screensaver covered this screen.
    val coveredKey = remember { mutableStateOf<String?>(null) }
    // Captured while composing, before a removed card can hand focus to something else.
    val focusedAtChange = remember(keys) { focus.lastKey }
    LaunchedEffect(keys, overlayOpen, state.appsLoaded) {
        if (overlayOpen) {
            if (coveredKey.value == null) coveredKey.value = focus.lastKey
            return@LaunchedEffect
        }
        if (!state.appsLoaded) return@LaunchedEffect
        // Removing the cover lets the system focus the first button, so ask for the old target back.
        val uncovered = coveredKey.value
        coveredKey.value = null
        if (uncovered != null) focus.lastKey = uncovered
        val before = previousKeys.value
        previousKeys.value = keys
        val last = if (uncovered != null) uncovered else focusedAtChange
        val removed = last != null && !last.startsWith("top:") && last !in keys
        if (removed) focus.lastKey = focusKeyAfterChange(before, keys, last)
        if (!focus.settled) {
            // The window hands focus to the first button on its own; start on the favourites instead.
            focus.settled = true
            focus.lastKey = favouriteKeys.first()
            focus.restore()
        } else if (uncovered != null || removed || !hasFocus) {
            focus.restore(favouriteKeys.first())
        }
    }
    LifecycleResumeEffect(Unit) {
        val job = scope.launch {
            if (!hasFocus && !overlayOpen && state.appsLoaded) focus.restore(favouriteKeys.first())
        }
        onPauseOrDispose { job.cancel() }
    }

    suspend fun returnToStart() {
        focus.lastKey = favouriteKeys.first()
        scroll.animateScrollTo(0)
        focus.restore()
    }
    val handledHomePresses = remember { mutableStateOf(homePresses) }
    LaunchedEffect(homePresses) {
        if (homePresses != handledHomePresses.value) {
            handledHomePresses.value = homePresses
            returnToStart()
        }
    }
    // A home screen has nowhere to go back to; Back returns to the first favourite instead.
    BackHandler(enabled = consumeBack && !overlayOpen) { scope.launch { returnToStart() } }

    // A frame later, so this wins over the scroll that focusing the element itself requests.
    fun showTop() {
        scope.launch {
            withFrameNanos { }
            scroll.animateScrollTo(0)
        }
    }

    // TV's default keeps the focused item 30% down the screen, which would push the greeting under
    // the top bar. Vertically, scroll only as far as needed to show the card and its labels.
    val rowScrolling = LocalBringIntoViewSpec.current
    val margin = with(LocalDensity.current) { 48.dp.toPx() }
    val pageScrolling = remember(margin) { KeepVisible(margin) }

    Column(
        Modifier
            .fillMaxSize()
            .onFocusChanged { hasFocus = it.hasFocus }
            .testTag("home"),
    ) {
        TopBar(state, focus, actions, onFocused = ::showTop)
        CompositionLocalProvider(LocalBringIntoViewSpec provides pageScrolling) {
            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(scroll)) {
                Hero(state, heroTitle)

                Section("Favourites", rowScrolling, Modifier.onFocusChanged { if (it.hasFocus) showTop() }) {
                    items(state.favourites, key = { it.id }) { item ->
                        val key = "fav:${item.id}"
                        val modifier = Modifier.remembersFocus(focus, key).onFocusChanged {
                            if (it.isFocused) {
                                heroTitle = item.title
                                onFocusedApp((item as? FavouriteItem.Installed)?.app)
                            }
                        }
                        when (item) {
                            is FavouriteItem.Installed -> AppCard(
                                item.app, icons, size,
                                onClick = { actions.openApp(item.app) },
                                onMenu = { actions.appMenu(item.app, item.id) },
                                modifier = modifier,
                                title = item.title,
                            )
                            is FavouriteItem.Missing -> MissingCard(
                                item.title, size,
                                onClick = { actions.missingMenu(item) },
                                onMenu = { actions.missingMenu(item) },
                                modifier = modifier,
                            )
                        }
                    }
                    if (state.appsLoaded) {
                        item(key = "add") {
                            FocusCard(
                                size, "Add app", actions::addFavourite, actions::addFavourite,
                                Modifier.remembersFocus(focus, ADD_KEY).onFocusChanged {
                                    if (it.isFocused) {
                                        heroTitle = "Add a favourite"
                                        onFocusedApp(null)
                                    }
                                },
                            ) {
                                Column(
                                    Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.Center,
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) { Icon(Icons.Default.Add, contentDescription = null) }
                            }
                        }
                    }
                }

                if (state.recents.isNotEmpty()) {
                    Section("Recently opened", rowScrolling) {
                        items(state.recents, key = { it.packageName }) { app ->
                            HomeAppCard(app, "recent:${app.packageName}", state, icons, focus, actions) {
                                heroTitle = app.label
                                onFocusedApp(app)
                            }
                        }
                    }
                }

                Section("Your apps", rowScrolling) {
                    items(state.apps, key = { it.packageName }) { app ->
                        HomeAppCard(app, "app:${app.packageName}", state, icons, focus, actions) {
                            heroTitle = app.label
                            onFocusedApp(app)
                        }
                    }
                }
                Spacer(Modifier.height(Space.safeV))
            }
        }
    }
}

@Composable
private fun HomeAppCard(
    app: AppEntry,
    key: String,
    state: UiState,
    icons: IconLoader,
    focus: FocusMemory,
    actions: HomeActions,
    onFocused: () -> Unit,
) {
    AppCard(
        app, icons, state.settings.cardSize.dimensions,
        onClick = { actions.openApp(app) },
        onMenu = { actions.appMenu(app, null) },
        modifier = Modifier.remembersFocus(focus, key).onFocusChanged { if (it.isFocused) onFocused() },
    )
}

@Composable
private fun TopBar(state: UiState, focus: FocusMemory, actions: HomeActions, onFocused: () -> Unit) {
    val palette = LocalPalette.current
    val context = LocalContext.current
    val network by remember { networkState(context) }.collectAsStateWithLifecycle(NetworkState.OFFLINE)
    val now by rememberNow()
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = Space.safeH, end = Space.safeH, top = Space.safeV, bottom = Space.s)
            .onFocusChanged { if (it.hasFocus) onFocused() }
            // Pressing Up always lands on the first button, whichever card it came from.
            .focusProperties {
                onEnter = {
                    if (requestedFocusDirection == FocusDirection.Up) focus.requester("top:apps").requestFocus()
                }
            }
            .focusGroup(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        PillButton(actions::openAllApps, Modifier.remembersFocus(focus, "top:apps"), label = "All apps")
        PillButton(
            actions::openSettings,
            Modifier.remembersFocus(focus, "top:settings"),
            icon = Icons.Default.Settings,
            description = "Settings",
        )
        PillButton(actions::openNetworkSettings, Modifier.remembersFocus(focus, "top:network"), label = network.title)
        Spacer(Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.End) {
            if (state.settings.showClock) {
                Text(now.time, style = MaterialTheme.typography.titleLarge, color = palette.text)
            }
            if (state.settings.showDate) {
                Text(now.date, style = MaterialTheme.typography.labelMedium, color = palette.textMuted)
            }
        }
    }
}

@Composable
private fun Hero(state: UiState, title: String?) {
    val palette = LocalPalette.current
    val now by rememberNow()
    Column(
        Modifier
            .fillMaxWidth()
            .height(144.dp)
            .padding(horizontal = Space.safeH),
        verticalArrangement = Arrangement.Center,
    ) {
        if (state.settings.showGreeting) {
            Text(now.greeting, style = MaterialTheme.typography.titleMedium, color = palette.accent)
        }
        Text(
            title ?: "Welcome home",
            style = MaterialTheme.typography.displayLarge,
            color = palette.text,
            maxLines = 1,
        )
        Text("Hold OK on any app for options", style = MaterialTheme.typography.bodyMedium, color = palette.textMuted)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Section(
    title: String,
    rowScrolling: BringIntoViewSpec,
    modifier: Modifier = Modifier,
    content: LazyListScope.() -> Unit,
) {
    Column(modifier.fillMaxWidth()) {
        Text(
            title,
            modifier = Modifier.padding(horizontal = Space.safeH),
            style = MaterialTheme.typography.labelLarge,
            color = LocalPalette.current.textMuted,
        )
        CompositionLocalProvider(LocalBringIntoViewSpec provides rowScrolling) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = Space.safeH, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(Space.m),
                content = content,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
private class KeepVisible(private val margin: Float) : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float {
        val start = offset - margin
        val end = offset + size + margin
        return when {
            start >= 0f && end <= containerSize -> 0f
            start < 0f -> start
            else -> end - containerSize
        }
    }
}

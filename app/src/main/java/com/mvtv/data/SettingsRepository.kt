package com.mvtv.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.mvtv.domain.LauncherSettings
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Local-only persistence of [LauncherSettings] in DataStore Preferences. */
class SettingsRepository(private val store: DataStore<Preferences>) {
    val settings: Flow<LauncherSettings> = store.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map(::read)
        .distinctUntilChanged()

    suspend fun update(transform: (LauncherSettings) -> LauncherSettings) {
        store.edit { write(it, transform(read(it))) }
    }

    suspend fun reset() {
        store.edit { it.clear() }
    }

    private object Keys {
        val theme = stringPreferencesKey("theme")
        val accent = stringPreferencesKey("accent")
        val wallpaper = stringPreferencesKey("wallpaper")
        val customWallpaper = stringPreferencesKey("custom_wallpaper")
        val favourites = stringPreferencesKey("favourites")
        val hidden = stringPreferencesKey("hidden")
        val links = stringPreferencesKey("shortcut_links")
        val sort = stringPreferencesKey("sort")
        val cardSize = stringPreferencesKey("card_size")
        val motion = stringPreferencesKey("motion")
        val clock = booleanPreferencesKey("show_clock")
        val date = booleanPreferencesKey("show_date")
        val greeting = booleanPreferencesKey("show_greeting")
        val showRecents = booleanPreferencesKey("show_recents")
        val phoneApps = booleanPreferencesKey("show_phone_apps")
        val screensaver = intPreferencesKey("screensaver_minutes")
        val recents = stringPreferencesKey("recents")
        val counts = stringPreferencesKey("launch_counts")
    }

    private fun read(p: Preferences): LauncherSettings {
        val d = LauncherSettings()
        return LauncherSettings(
            theme = enumOr(p[Keys.theme], d.theme),
            accent = enumOr(p[Keys.accent], d.accent),
            wallpaper = enumOr(p[Keys.wallpaper], d.wallpaper),
            customWallpaper = p[Keys.customWallpaper],
            // A stored empty string means "no favourites", which differs from never set.
            favourites = p[Keys.favourites]?.lines()?.filter { it.isNotBlank() } ?: d.favourites,
            hidden = p[Keys.hidden]?.lines()?.filter { it.isNotBlank() }?.toSet() ?: d.hidden,
            shortcutLinks = decodeMap(p[Keys.links]),
            sortOrder = enumOr(p[Keys.sort], d.sortOrder),
            cardSize = enumOr(p[Keys.cardSize], d.cardSize),
            motion = enumOr(p[Keys.motion], d.motion),
            showClock = p[Keys.clock] ?: d.showClock,
            showDate = p[Keys.date] ?: d.showDate,
            showGreeting = p[Keys.greeting] ?: d.showGreeting,
            showRecents = p[Keys.showRecents] ?: d.showRecents,
            showPhoneApps = p[Keys.phoneApps] ?: d.showPhoneApps,
            screensaverMinutes = p[Keys.screensaver] ?: d.screensaverMinutes,
            recents = p[Keys.recents]?.lines()?.filter { it.isNotBlank() } ?: d.recents,
            launchCounts = decodeMap(p[Keys.counts]).mapNotNull { (k, v) -> v.toIntOrNull()?.let { k to it } }.toMap(),
        )
    }

    private fun write(p: androidx.datastore.preferences.core.MutablePreferences, s: LauncherSettings) {
        p[Keys.theme] = s.theme.name
        p[Keys.accent] = s.accent.name
        p[Keys.wallpaper] = s.wallpaper.name
        val custom = s.customWallpaper
        if (custom == null) p.remove(Keys.customWallpaper) else p[Keys.customWallpaper] = custom
        p[Keys.favourites] = s.favourites.joinToString("\n")
        p[Keys.hidden] = s.hidden.joinToString("\n")
        p[Keys.links] = encodeMap(s.shortcutLinks)
        p[Keys.sort] = s.sortOrder.name
        p[Keys.cardSize] = s.cardSize.name
        p[Keys.motion] = s.motion.name
        p[Keys.clock] = s.showClock
        p[Keys.date] = s.showDate
        p[Keys.greeting] = s.showGreeting
        p[Keys.showRecents] = s.showRecents
        p[Keys.phoneApps] = s.showPhoneApps
        p[Keys.screensaver] = s.screensaverMinutes
        p[Keys.recents] = s.recents.joinToString("\n")
        p[Keys.counts] = encodeMap(s.launchCounts.mapValues { it.value.toString() })
    }

    private inline fun <reified T : Enum<T>> enumOr(name: String?, fallback: T): T =
        enumValues<T>().firstOrNull { it.name == name } ?: fallback

    private fun encodeMap(map: Map<String, String>) = map.entries.joinToString("\n") { "${it.key}=${it.value}" }

    private fun decodeMap(text: String?): Map<String, String> = text.orEmpty().lines()
        .filter { '=' in it }
        .associate { it.substringBefore('=') to it.substringAfter('=') }
}

package com.mvtv

import com.mvtv.domain.AccentId
import com.mvtv.domain.AppCatalog
import com.mvtv.domain.AppEntry
import com.mvtv.domain.FavouriteItem
import com.mvtv.domain.Favourites
import com.mvtv.domain.LauncherSettings
import com.mvtv.domain.Shortcuts
import com.mvtv.domain.SortOrder
import com.mvtv.domain.ThemeId
import com.mvtv.domain.focusKeyAfterChange
import com.mvtv.domain.hide
import com.mvtv.domain.linkShortcut
import com.mvtv.domain.recordLaunch
import com.mvtv.domain.restoreDefaultFavourites
import com.mvtv.domain.toggleFavourite
import com.mvtv.domain.unhide
import com.mvtv.ui.theme.paletteOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private fun app(pkg: String, label: String = pkg, installed: Long = 0, updated: Long = 0, tv: Boolean = true) =
    AppEntry(pkg, "$pkg.Main", label, isTvApp = tv, firstInstallTime = installed, lastUpdateTime = updated)

private val youtube = app("com.google.android.youtube.tv", "YouTube")
private val netflixPhone = app("com.netflix.mediaclient", "Netflix", tv = false)
private val netflixTv = app("com.netflix.ninja", "Netflix")
private val vlc = app("org.videolan.vlc", "VLC")

private fun resolve(settings: LauncherSettings, vararg apps: AppEntry) =
    Favourites.resolve(settings.favourites, apps.toList(), settings.shortcutLinks, settings.hidden)

class DefaultShortcutTest {
    @Test
    fun `defaults are the five curated shortcuts in order`() {
        assertEquals(
            listOf("Netflix", "Prime Video", "JioHotstar", "YouTube", "Play Store"),
            resolve(LauncherSettings()).map { it.title },
        )
    }

    @Test
    fun `no package is claimed by two shortcuts`() {
        val packages = Shortcuts.all.flatMap { it.packages }
        assertEquals(packages.size, packages.toSet().size)
    }

    @Test
    fun `missing apps resolve to an unavailable state`() {
        assertTrue(resolve(LauncherSettings()).all { it is FavouriteItem.Missing })
    }

    @Test
    fun `TV build is preferred over the phone build`() {
        val netflix = resolve(LauncherSettings(), netflixPhone, netflixTv).first() as FavouriteItem.Installed
        assertEquals("com.netflix.ninja", netflix.app.packageName)
    }

    @Test
    fun `alternative package satisfies a shortcut`() {
        val netflix = resolve(LauncherSettings(), netflixPhone).first() as FavouriteItem.Installed
        assertEquals("com.netflix.mediaclient", netflix.app.packageName)
    }

    @Test
    fun `user link overrides the built-in package list`() {
        val regional = app("com.vendor.netflix")
        val settings = LauncherSettings().linkShortcut("netflix", regional.packageName)
        val netflix = resolve(settings, netflixTv, regional).first() as FavouriteItem.Installed
        assertEquals(regional.packageName, netflix.app.packageName)
    }

    @Test
    fun `linking an app already pinned does not show it twice`() {
        val settings = LauncherSettings().toggleFavourite(vlc.packageName).linkShortcut("prime", vlc.packageName)
        assertEquals(1, resolve(settings, vlc).count { it is FavouriteItem.Installed })
    }
}

class FavouriteManagementTest {
    @Test
    fun `adding a curated app restores its shortcut rather than duplicating it`() {
        val without = LauncherSettings().toggleFavourite(youtube.packageName)
        assertTrue("shortcut:youtube" !in without.favourites)
        val again = without.toggleFavourite(youtube.packageName)
        assertEquals("shortcut:youtube", again.favourites.last())
    }

    @Test
    fun `an uninstalled favourite is kept and returns after reinstall`() {
        val settings = LauncherSettings().toggleFavourite(vlc.packageName)
        assertTrue(resolve(settings).none { it.id == "app:${vlc.packageName}" })
        assertTrue(resolve(settings, vlc).any { it.id == "app:${vlc.packageName}" })
    }

    @Test
    fun `move swaps with the neighbour on screen, skipping entries not shown`() {
        val stored = listOf("a", "gone", "b")
        assertEquals(listOf("b", "gone", "a"), Favourites.move(stored, listOf("a", "b"), "a", 1))
    }

    @Test
    fun `move past either end changes nothing`() {
        val list = listOf("a", "b")
        assertEquals(list, Favourites.move(list, list, "a", -1))
        assertEquals(list, Favourites.move(list, list, "b", 1))
    }

    @Test
    fun `restore defaults brings back removed and hidden shortcuts`() {
        val settings = LauncherSettings().hide(youtube.packageName).linkShortcut("netflix", "x").restoreDefaultFavourites()
        assertEquals(Favourites.defaults, settings.favourites)
        assertTrue(youtube.packageName !in settings.hidden)
        assertTrue(settings.shortcutLinks.isEmpty())
    }
}

class CatalogTest {
    private val apps = listOf(
        app("b", "beta", installed = 1, updated = 9),
        app("a", "Alpha", installed = 2, updated = 1),
        app("c", "Gamma", installed = 3, updated = 2, tv = false),
    )

    private fun sorted(order: SortOrder, counts: Map<String, Int> = emptyMap()) =
        AppCatalog.sort(apps, order, counts).map { it.packageName }

    @Test
    fun sorting() {
        assertEquals(listOf("a", "b", "c"), sorted(SortOrder.NAME))
        assertEquals(listOf("c", "a", "b"), sorted(SortOrder.RECENTLY_INSTALLED))
        assertEquals(listOf("b", "c", "a"), sorted(SortOrder.RECENTLY_UPDATED))
        assertEquals(listOf("c", "a", "b"), sorted(SortOrder.MOST_USED, mapOf("c" to 4)))
    }

    @Test
    fun `hidden apps leave the drawer, recents and favourites, and can come back`() {
        val hidden = LauncherSettings().recordLaunch("a").toggleFavourite("a").hide("a")
        assertEquals(listOf("b", "c"), AppCatalog.visible(apps, hidden).map { it.packageName })
        assertEquals(listOf("a"), AppCatalog.hidden(apps, hidden).map { it.packageName })
        assertTrue(AppCatalog.recents(apps, hidden).isEmpty())
        assertTrue("app:a" !in hidden.favourites)
        assertEquals(3, AppCatalog.visible(apps, hidden.unhide("a")).size)
    }

    @Test
    fun `phone apps can be left out`() {
        val visible = AppCatalog.visible(apps, LauncherSettings(showPhoneApps = false))
        assertEquals(listOf("a", "b"), visible.map { it.packageName })
    }

    @Test
    fun `install, update and removal`() {
        val installed = AppCatalog.applyChange(apps, "d", app("d"))
        assertEquals(4, installed.size)
        val updated = AppCatalog.applyChange(installed, "d", app("d", "Delta"))
        assertEquals(4, updated.size)
        assertEquals("Delta", updated.single { it.packageName == "d" }.label)
        assertEquals(apps, AppCatalog.applyChange(updated, "d", null))
    }

    @Test
    fun `recents are newest first, unique, and optional`() {
        val settings = LauncherSettings().recordLaunch("a").recordLaunch("b").recordLaunch("a")
        assertEquals(listOf("a", "b"), AppCatalog.recents(apps, settings).map { it.packageName })
        assertEquals(2, settings.launchCounts["a"])
        assertTrue(AppCatalog.recents(apps, settings.copy(showRecents = false)).isEmpty())
    }
}

class FocusRestorationTest {
    private val before = listOf("a", "b", "c")

    @Test
    fun `focus stays on a surviving item`() {
        assertEquals("b", focusKeyAfterChange(before, listOf("c", "b"), "b"))
    }

    @Test
    fun `focus moves to the item that took its place`() {
        assertEquals("c", focusKeyAfterChange(before, listOf("a", "c"), "b"))
        assertEquals("b", focusKeyAfterChange(before, listOf("a", "b"), "c"))
    }

    @Test
    fun `nothing to focus in an empty list`() {
        assertNull(focusKeyAfterChange(before, emptyList(), "a"))
    }
}

class ThemeSelectionTest {
    @Test
    fun `every theme and accent keeps text readable`() {
        for (theme in ThemeId.entries) {
            for (accent in AccentId.entries) {
                val p = paletteOf(theme, accent)
                assertTrue("$theme text", contrast(p.text, p.background) >= 7)
                assertTrue("$theme $accent focused", contrast(p.onAccent, p.accent) >= 4.5)
                assertTrue("$theme muted", contrast(p.textMuted, p.surface) >= 4.5)
            }
        }
    }

    @Test
    fun `accent choice changes the focus colour`() {
        assertNotEquals(
            paletteOf(ThemeId.MIDNIGHT, AccentId.SKY).focusRing,
            paletteOf(ThemeId.MIDNIGHT, AccentId.ROSE).focusRing,
        )
    }

    private fun contrast(a: androidx.compose.ui.graphics.Color, b: androidx.compose.ui.graphics.Color): Double {
        fun channel(c: Float) = if (c <= 0.04045f) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        fun luminance(c: androidx.compose.ui.graphics.Color) =
            0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
        val (hi, lo) = listOf(luminance(a), luminance(b)).sortedDescending()
        return (hi + 0.05) / (lo + 0.05)
    }
}

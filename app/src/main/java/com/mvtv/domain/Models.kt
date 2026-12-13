package com.mvtv.domain

enum class AppCategory(val title: String) {
    VIDEO("Video"), MUSIC("Music"), GAMES("Games"), OTHER("Apps")
}

/** One launchable application, one entry per package. */
data class AppEntry(
    val packageName: String,
    val activityName: String,
    val label: String,
    val category: AppCategory = AppCategory.OTHER,
    /** True when the package declares a Leanback (TV) launcher activity. */
    val isTvApp: Boolean = true,
    val firstInstallTime: Long = 0,
    val lastUpdateTime: Long = 0,
)

enum class ThemeId(val title: String) { MIDNIGHT("Midnight"), ONYX("Onyx"), LINEN("Linen (light)") }

enum class AccentId(val title: String) { IVORY("Ivory"), SKY("Sky"), AMBER("Amber"), ROSE("Rose"), MINT("Mint") }

enum class BuiltInWallpaper(val title: String) { HORIZON("Horizon"), AURORA("Aurora"), EMBER("Ember"), TIDE("Tide"), PLAIN("Plain") }

enum class SortOrder(val title: String) {
    NAME("Name"), RECENTLY_INSTALLED("Newest installed"), RECENTLY_UPDATED("Recently updated"), MOST_USED("Most used")
}

enum class CardSize(val title: String) { COMPACT("Compact"), STANDARD("Standard"), LARGE("Large") }

enum class MotionLevel(val title: String) { FULL("Full"), REDUCED("Reduced"), OFF("Off") }

val SCREENSAVER_CHOICES = listOf(0, 2, 5, 10, 30)

data class LauncherSettings(
    val theme: ThemeId = ThemeId.MIDNIGHT,
    val accent: AccentId = AccentId.IVORY,
    val wallpaper: BuiltInWallpaper = BuiltInWallpaper.HORIZON,
    /** File name of a user image; takes precedence over [wallpaper] when set. */
    val customWallpaper: String? = null,
    /** Ordered favourite ids, see [Favourites]. */
    val favourites: List<String> = Favourites.defaults,
    val hidden: Set<String> = emptySet(),
    /** Curated shortcut id to the package the user linked it to. */
    val shortcutLinks: Map<String, String> = emptyMap(),
    val sortOrder: SortOrder = SortOrder.NAME,
    val cardSize: CardSize = CardSize.STANDARD,
    val motion: MotionLevel = MotionLevel.FULL,
    val showClock: Boolean = true,
    val showDate: Boolean = true,
    val showGreeting: Boolean = true,
    val showRecents: Boolean = true,
    val showPhoneApps: Boolean = true,
    val screensaverMinutes: Int = 5,
    /** Packages launched from this launcher, most recent first. */
    val recents: List<String> = emptyList(),
    val launchCounts: Map<String, Int> = emptyMap(),
)

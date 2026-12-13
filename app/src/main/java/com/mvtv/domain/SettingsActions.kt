package com.mvtv.domain

/** State transitions triggered by the user, kept pure so they are testable. */
fun LauncherSettings.recordLaunch(packageName: String): LauncherSettings = copy(
    recents = (listOf(packageName) + (recents - packageName)).take(12),
    launchCounts = launchCounts + (packageName to (launchCounts[packageName] ?: 0) + 1),
)

fun LauncherSettings.isFavourite(packageName: String): Boolean =
    Favourites.idFor(packageName, shortcutLinks) in favourites

fun LauncherSettings.toggleFavourite(packageName: String): LauncherSettings {
    val id = Favourites.idFor(packageName, shortcutLinks)
    return copy(
        favourites = if (id in favourites) Favourites.remove(favourites, id) else Favourites.add(favourites, id),
    )
}

/** Hiding also removes the app from favourites, so it really disappears from the home screen. */
fun LauncherSettings.hide(packageName: String): LauncherSettings = copy(
    hidden = hidden + packageName,
    favourites = Favourites.remove(favourites, Favourites.idFor(packageName, shortcutLinks)),
)

fun LauncherSettings.unhide(packageName: String): LauncherSettings = copy(hidden = hidden - packageName)

fun LauncherSettings.linkShortcut(shortcutId: String, packageName: String): LauncherSettings = copy(
    shortcutLinks = shortcutLinks.filterValues { it != packageName } + (shortcutId to packageName),
    hidden = hidden - packageName,
    // The app may already be a favourite in its own right; do not show it twice.
    favourites = favourites - "app:$packageName",
)

fun LauncherSettings.restoreDefaultFavourites(): LauncherSettings = copy(
    favourites = Favourites.defaults,
    shortcutLinks = emptyMap(),
    hidden = hidden - Shortcuts.all.flatMap { it.packages }.toSet(),
)

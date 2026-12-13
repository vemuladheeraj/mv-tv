package com.mvtv.domain

/** A favourite as shown on screen. */
sealed interface FavouriteItem {
    val id: String
    val title: String

    data class Installed(override val id: String, val app: AppEntry, override val title: String = app.label) : FavouriteItem
    data class Missing(override val id: String, val shortcut: CuratedShortcut) : FavouriteItem {
        override val title: String get() = shortcut.title
    }
}

/**
 * Favourite ids are either `shortcut:<id>` (curated) or `app:<package>`.
 * All functions are pure so they can be tested without Android.
 */
object Favourites {
    private const val SHORTCUT = "shortcut:"
    private const val APP = "app:"

    val defaults: List<String> = Shortcuts.all.map { SHORTCUT + it.id }

    fun idFor(packageName: String, links: Map<String, String> = emptyMap()): String {
        val linked = links.entries.firstOrNull { it.value == packageName }?.key
        val curated = linked ?: Shortcuts.forPackage(packageName)?.id
        return if (curated != null) SHORTCUT + curated else APP + packageName
    }

    fun shortcutId(favouriteId: String): String? =
        if (favouriteId.startsWith(SHORTCUT)) favouriteId.removePrefix(SHORTCUT) else null

    fun resolve(
        favourites: List<String>,
        apps: List<AppEntry>,
        links: Map<String, String>,
        hidden: Set<String>,
    ): List<FavouriteItem> {
        val byPackage = apps.associateBy { it.packageName }
        return favourites.mapNotNull { id ->
            val shortcutId = shortcutId(id)
            if (shortcutId == null) {
                val app = byPackage[id.removePrefix(APP)]?.takeUnless { it.packageName in hidden }
                // Uninstalled apps stay stored, so they come back after a reinstall.
                app?.let { FavouriteItem.Installed(id, it) }
            } else {
                val shortcut = Shortcuts.byId(shortcutId) ?: return@mapNotNull null
                val candidates = listOfNotNull(links[shortcut.id]) + shortcut.packages
                val app = candidates.firstNotNullOfOrNull { byPackage[it] }
                when {
                    app == null -> FavouriteItem.Missing(id, shortcut)
                    app.packageName in hidden -> null
                    else -> FavouriteItem.Installed(id, app, shortcut.title)
                }
            }
        }
    }

    fun add(favourites: List<String>, id: String) = if (id in favourites) favourites else favourites + id

    fun remove(favourites: List<String>, id: String) = favourites - id

    /**
     * Moves [id] one place among the favourites currently on screen ([visible]), so that entries
     * which are not displayed never make a key press appear to do nothing.
     */
    fun move(favourites: List<String>, visible: List<String>, id: String, delta: Int): List<String> {
        val from = visible.indexOf(id)
        if (from < 0) return favourites
        val other = visible.getOrNull(from + delta) ?: return favourites
        val a = favourites.indexOf(id)
        val b = favourites.indexOf(other)
        if (a < 0 || b < 0) return favourites
        return favourites.toMutableList().apply {
            set(a, other)
            set(b, id)
        }
    }
}

package com.mvtv.domain

/** Pure operations over the discovered application list. */
object AppCatalog {
    /** Applies an install, update (non-null [entry]) or removal (null) of one package. */
    fun applyChange(apps: List<AppEntry>, packageName: String, entry: AppEntry?): List<AppEntry> {
        val others = apps.filterNot { it.packageName == packageName }
        return if (entry == null) others else others + entry
    }

    fun sort(apps: List<AppEntry>, order: SortOrder, launchCounts: Map<String, Int>): List<AppEntry> {
        val byName = compareBy(String.CASE_INSENSITIVE_ORDER) { app: AppEntry -> app.label }.thenBy { it.packageName }
        val comparator = when (order) {
            SortOrder.NAME -> byName
            SortOrder.RECENTLY_INSTALLED -> compareByDescending<AppEntry> { it.firstInstallTime }.then(byName)
            SortOrder.RECENTLY_UPDATED -> compareByDescending<AppEntry> { it.lastUpdateTime }.then(byName)
            SortOrder.MOST_USED -> compareByDescending<AppEntry> { launchCounts[it.packageName] ?: 0 }.then(byName)
        }
        return apps.sortedWith(comparator)
    }

    fun visible(apps: List<AppEntry>, settings: LauncherSettings): List<AppEntry> = sort(
        apps.filter { it.packageName !in settings.hidden && (settings.showPhoneApps || it.isTvApp) },
        settings.sortOrder,
        settings.launchCounts,
    )

    fun hidden(apps: List<AppEntry>, settings: LauncherSettings): List<AppEntry> =
        sort(apps.filter { it.packageName in settings.hidden }, SortOrder.NAME, emptyMap())

    fun recents(apps: List<AppEntry>, settings: LauncherSettings, limit: Int = 8): List<AppEntry> {
        if (!settings.showRecents) return emptyList()
        val byPackage = apps.associateBy { it.packageName }
        return settings.recents.filter { it !in settings.hidden }.mapNotNull { byPackage[it] }.take(limit)
    }
}

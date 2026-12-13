package com.mvtv.domain

/**
 * A curated shortcut. Nothing is bundled: it resolves to whichever candidate package is installed.
 * Candidates are ordered TV build first. Manufacturers and regions differ, so users can also link a
 * shortcut to any installed app.
 */
data class CuratedShortcut(
    val id: String,
    val title: String,
    val packages: List<String>,
)

object Shortcuts {
    const val PLAY_STORE_PACKAGE = "com.android.vending"

    val all = listOf(
        CuratedShortcut("netflix", "Netflix", listOf("com.netflix.ninja", "com.netflix.mediaclient")),
        CuratedShortcut(
            "prime", "Prime Video",
            listOf("com.amazon.amazonvideo.livingroom", "com.amazon.avod.thirdpartyclient"),
        ),
        CuratedShortcut(
            "hotstar", "JioHotstar",
            listOf("in.startv.hotstar", "in.startv.hotstar.dplus", "com.disney.disneyplus"),
        ),
        CuratedShortcut(
            "youtube", "YouTube",
            listOf("com.google.android.youtube.tv", "com.google.android.youtube"),
        ),
        CuratedShortcut("play", "Play Store", listOf(PLAY_STORE_PACKAGE)),
    )

    fun byId(id: String) = all.firstOrNull { it.id == id }
    fun forPackage(packageName: String) = all.firstOrNull { packageName in it.packages }
}

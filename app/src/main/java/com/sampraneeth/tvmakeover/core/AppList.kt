package com.sampraneeth.tvmakeover.core

/** One app that can be opened from the launcher. Icons are loaded separately. */
data class AppEntry(val packageName: String, val label: String, val isTvApp: Boolean) {
    val initial: String get() = label.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
}

object AppList {
    /** Streaming apps shown first when they're installed. Package names only, no accounts. */
    val defaultFavourites = listOf(
        "com.google.android.youtube.tv",
        "com.netflix.ninja",
        "com.amazon.amazonvideo.livingroom",
    )

    /**
     * Joins the TV launcher list with the phone launcher list. An app in both keeps
     * its TV entry. This launcher is left out, favourites come first in their own
     * order, and the rest are sorted by name.
     */
    fun merge(
        tvApps: List<AppEntry>,
        phoneApps: List<AppEntry>,
        ownPackage: String,
        favourites: List<String> = defaultFavourites,
    ): List<AppEntry> {
        val byPackage = LinkedHashMap<String, AppEntry>()
        (tvApps + phoneApps).forEach { app ->
            if (app.packageName == ownPackage) return@forEach
            val clean = if (app.label.isBlank()) app.copy(label = app.packageName) else app.copy(label = app.label.trim())
            val existing = byPackage[app.packageName]
            if (existing == null || (!existing.isTvApp && clean.isTvApp)) byPackage[app.packageName] = clean
        }
        val rank = favourites.withIndex().associate { (i, p) -> p to i }
        return byPackage.values.sortedWith(
            compareBy<AppEntry> { rank[it.packageName] ?: Int.MAX_VALUE }.thenBy { it.label.lowercase() },
        )
    }
}

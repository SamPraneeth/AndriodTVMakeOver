package com.sampraneeth.tvmakeover.core

/**
 * One row of Android's "Watch Next" list: what an app says you were watching.
 * Only apps that share their list with the TV show up here.
 */
data class WatchNextItem(
    val title: String,
    val packageName: String,
    val posterUri: String?,
    val intentUri: String?,
    val lastEngagedAt: Long,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
) {
    /** How far in, 0 to 1, or null when the app didn't say. */
    val progress: Float? get() = if (durationMs > 0 && positionMs > 0) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else null
}

object WatchNextRows {
    const val MAX = 12

    /** Newest first, one entry per title per app, blank titles dropped. */
    fun order(items: List<WatchNextItem>): List<WatchNextItem> =
        items.filter { it.title.isNotBlank() }
            .sortedByDescending { it.lastEngagedAt }
            .distinctBy { it.packageName + "|" + it.title.lowercase() }
            .take(MAX)

    /** A poster the launcher can load itself (https only). */
    fun loadablePoster(uri: String?): String? = uri?.takeIf { it.startsWith("https://") }
}

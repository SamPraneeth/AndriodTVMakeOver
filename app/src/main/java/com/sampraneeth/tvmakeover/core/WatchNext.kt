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

/** Why Continue watching shows what it shows, for Settings. */
enum class WatchNextStatus { NoPermission, Blocked, NoneShared, Showing }

object WatchNextRows {
    const val MAX = 12

    fun status(granted: Boolean, readFailed: Boolean, count: Int): WatchNextStatus = when {
        !granted -> WatchNextStatus.NoPermission
        readFailed -> WatchNextStatus.Blocked
        count == 0 -> WatchNextStatus.NoneShared
        else -> WatchNextStatus.Showing
    }

    fun statusLine(s: WatchNextStatus, count: Int): String = when (s) {
        WatchNextStatus.NoPermission -> "Continue watching: off. It needs a one-time step from the Mac."
        WatchNextStatus.Blocked -> "Continue watching: allowed, but Android refused to share the list with TV Makeover."
        WatchNextStatus.NoneShared -> "Continue watching: on. No app has shared anything you were watching yet."
        WatchNextStatus.Showing -> "Continue watching: on, $count ${if (count == 1) "title" else "titles"} from apps that share them."
    }

    /** Newest first, one entry per title per app, blank titles dropped. */
    fun order(items: List<WatchNextItem>): List<WatchNextItem> =
        items.filter { it.title.isNotBlank() }
            .sortedByDescending { it.lastEngagedAt }
            .distinctBy { it.packageName + "|" + it.title.lowercase() }
            .take(MAX)

    enum class PictureSource { Https, Content }

    /**
     * Where the app's own picture for a card can be read from: https (from the
     * app's own picture server) or content:// (from the app on the TV). Anything
     * else (http, file, other schemes) isn't loaded.
     */
    fun pictureSource(uri: String?): PictureSource? {
        val u = uri?.trim().orEmpty()
        return when {
            u.startsWith("https://", ignoreCase = true) && host(u).isNotEmpty() -> PictureSource.Https
            u.startsWith("content://", ignoreCase = true) && host(u).isNotEmpty() -> PictureSource.Content
            else -> null
        }
    }

    /** For the log: scheme and host only, never the title or the full address. */
    fun logLabel(uri: String?): String {
        val u = uri?.trim().orEmpty()
        val scheme = u.substringBefore("://", "").lowercase().ifEmpty { "none" }
        return if (u.contains("://")) "$scheme://${host(u)}" else scheme
    }

    private fun host(u: String): String = u.substringAfter("://").substringBefore('/').substringBefore('?').substringBefore('#').substringAfterLast('@').lowercase()
}

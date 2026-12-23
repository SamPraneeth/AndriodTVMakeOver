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
    /** Android's watch-next type: 0 continue, 1 next episode, 2 new, 3 watchlist; null when not given. */
    val watchNextType: Int? = null,
    val browsable: Boolean = true,
    val episodeTitle: String? = null,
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

    const val TYPE_NEW = 2
    const val TYPE_WATCHLIST = 3
    const val OLD_MS = 90L * 24 * 60 * 60 * 1000
    const val FINISHED = 0.95f

    /** Per app: rows shared, rows shown, and why the rest were dropped. */
    data class AppCount(val packageName: String, val shared: Int, val kept: Int, val dropped: Map<String, Int>)

    data class Result(val items: List<WatchNextItem>, val counts: List<AppCount>)

    /** Why a row isn't shown, or null to keep it. Missing or zero times never count as old or finished. */
    fun dropReason(i: WatchNextItem, now: Long): String? = when {
        !i.browsable -> "not browsable"
        i.watchNextType == TYPE_NEW || i.watchNextType == TYPE_WATCHLIST -> "promotion"
        (i.progress ?: 0f) >= FINISHED -> "finished"
        i.lastEngagedAt > 0 && now - i.lastEngagedAt > OLD_MS -> "older than 90 days"
        else -> null
    }

    /**
     * Every app that shares gets a place: apps take turns, newest first within each
     * app, and the app with the newest row goes first (so the first card is the
     * newest overall). Rows with no time come after the dated ones. A blank title
     * becomes the episode title, else the app's name; with neither the row is dropped.
     */
    fun arrange(items: List<WatchNextItem>, now: Long, appName: (String) -> String? = { null }): Result {
        val named = items.map { i ->
            val t = i.title.trim().ifEmpty { i.episodeTitle?.trim().orEmpty() }.ifEmpty { appName(i.packageName)?.trim().orEmpty() }
            i.copy(title = t)
        }
        val counts = LinkedHashMap<String, Pair<Int, MutableMap<String, Int>>>()
        val kept = named.filter { i ->
            val c = counts.getOrPut(i.packageName) { 0 to LinkedHashMap() }
            counts[i.packageName] = (c.first + 1) to c.second
            val why = if (i.title.isBlank()) "no name" else dropReason(i, now)
            if (why != null) c.second[why] = (c.second[why] ?: 0) + 1
            why == null
        }
        val newestFirst = compareByDescending<WatchNextItem> { it.lastEngagedAt > 0 }.thenByDescending { it.lastEngagedAt }
        // One card per title per app: the newest of its rows.
        val unique = kept.sortedWith(newestFirst).distinctBy { it.packageName + "|" + it.title.lowercase() }
        val byApp = unique.groupBy { it.packageName }.values.map { it.sortedWith(newestFirst) }
            .sortedWith(compareBy(newestFirst) { it.first() })
            .map { ArrayDeque(it) }
        val out = ArrayList<WatchNextItem>()
        while (out.size < MAX && byApp.any { it.isNotEmpty() }) {
            for (q in byApp) {
                if (out.size >= MAX) break
                q.removeFirstOrNull()?.let { out += it }
            }
        }
        val shownPerApp = out.groupingBy { it.packageName }.eachCount()
        return Result(out, counts.map { (pkg, c) -> AppCount(pkg, c.first, shownPerApp[pkg] ?: 0, c.second) })
    }

    fun order(items: List<WatchNextItem>, now: Long = System.currentTimeMillis()): List<WatchNextItem> = arrange(items, now).items

    /** "Netflix: 14 shared, 12 shown · Prime Video: 0 shared", for Settings. */
    fun countsLine(counts: List<AppCount>, appName: (String) -> String): String =
        counts.joinToString(" · ") { c -> "${appName(c.packageName)}: ${c.shared} shared" + if (c.shared > 0) ", ${c.kept} shown" else "" }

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

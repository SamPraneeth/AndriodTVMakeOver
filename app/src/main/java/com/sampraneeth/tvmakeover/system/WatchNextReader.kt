package com.sampraneeth.tvmakeover.system

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.tv.TvContract
import android.net.Uri
import com.sampraneeth.tvmakeover.core.WatchNextItem
import com.sampraneeth.tvmakeover.core.WatchNextRows

/**
 * Android's "Watch Next" list: what apps on the TV say you were watching. It
 * needs READ_TV_LISTINGS, which the owner grants from the Mac
 * (adb shell pm grant ... android.permission.READ_TV_LISTINGS). Only apps that
 * share their list show up. Nothing leaves the TV.
 */
object WatchNextReader {
    /** Declared by Android's TV provider (protection level "dangerous"), so adb can grant it; not in the public SDK constants. */
    const val PERMISSION = "android.permission.READ_TV_LISTINGS"

    fun granted(context: Context): Boolean =
        context.checkSelfPermission(PERMISSION) == PackageManager.PERMISSION_GRANTED

    /** What the last read found, for Settings. */
    @Volatile var lastStatus: com.sampraneeth.tvmakeover.core.WatchNextStatus = com.sampraneeth.tvmakeover.core.WatchNextStatus.NoPermission
        private set
    @Volatile var lastCount = 0
        private set
    /** Per app: rows shared and shown, for Settings and the log. */
    @Volatile var lastCounts: List<WatchNextRows.AppCount> = emptyList()
        private set

    /** Video apps worth listing in Settings even when they share nothing. */
    private val known = listOf("com.netflix.ninja", "com.amazon.amazonvideo.livingroom", "com.google.android.youtube.tv", "in.startv.hotstar")

    fun appName(context: Context, pkg: String): String? = runCatching {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    }.getOrNull()

    fun load(context: Context): List<WatchNextItem> {
        if (!granted(context)) {
            lastStatus = WatchNextRows.status(false, false, 0)
            return emptyList()
        }
        val p = TvContract.WatchNextPrograms.COLUMN_PACKAGE_NAME
        val cols = arrayOf(
            TvContract.WatchNextPrograms.COLUMN_TITLE,
            p,
            TvContract.WatchNextPrograms.COLUMN_POSTER_ART_URI,
            TvContract.WatchNextPrograms.COLUMN_INTENT_URI,
            TvContract.WatchNextPrograms.COLUMN_LAST_ENGAGEMENT_TIME_UTC_MILLIS,
            TvContract.WatchNextPrograms.COLUMN_LAST_PLAYBACK_POSITION_MILLIS,
            TvContract.WatchNextPrograms.COLUMN_DURATION_MILLIS,
            TvContract.WatchNextPrograms.COLUMN_WATCH_NEXT_TYPE,
            TvContract.WatchNextPrograms.COLUMN_BROWSABLE,
            TvContract.WatchNextPrograms.COLUMN_EPISODE_TITLE,
        )
        val items = ArrayList<WatchNextItem>()
        val read = runCatching {
            context.contentResolver.query(TvContract.WatchNextPrograms.CONTENT_URI, cols, null, null, null)?.use { c ->
                while (c.moveToNext()) {
                    items += WatchNextItem(
                        title = c.getString(0).orEmpty(),
                        packageName = c.getString(1).orEmpty(),
                        posterUri = c.getString(2),
                        intentUri = c.getString(3),
                        lastEngagedAt = c.getLong(4),
                        positionMs = c.getLong(5),
                        durationMs = c.getLong(6),
                        watchNextType = if (c.isNull(7)) null else c.getInt(7),
                        browsable = c.isNull(8) || c.getInt(8) != 0,
                        episodeTitle = c.getString(9),
                    )
                }
            }
        }
        val result = WatchNextRows.arrange(items, System.currentTimeMillis()) { appName(context, it) }
        val list = result.items
        // Apps that share nothing still get a line ("Prime Video: 0 shared"), if installed.
        val counts = result.counts + known.filter { k -> result.counts.none { it.packageName == k } && appName(context, k) != null }
            .map { WatchNextRows.AppCount(it, 0, 0, emptyMap()) }
        lastCounts = counts
        runCatching {
            counts.forEach { c -> android.util.Log.i("TVMakeover", "continue watching: ${c.packageName} ${c.shared} shared, ${c.kept} shown, dropped ${c.dropped}") }
        }
        lastCount = list.size
        lastStatus = WatchNextRows.status(true, read.isFailure, list.size)
        return list
    }

    /** Opens the item where the app said to; if that fails, opens the app. */
    fun open(context: Context, item: WatchNextItem) {
        val opened = item.intentUri?.let { uri ->
            runCatching {
                val intent = if (uri.startsWith("intent:")) Intent.parseUri(uri, Intent.URI_INTENT_SCHEME)
                else Intent(Intent.ACTION_VIEW, Uri.parse(uri)).setPackage(item.packageName)
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }.isSuccess
        } ?: false
        if (!opened) SystemActions.launchApp(context, item.packageName)
    }
}

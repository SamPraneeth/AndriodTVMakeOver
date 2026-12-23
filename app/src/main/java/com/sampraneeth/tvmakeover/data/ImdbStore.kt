package com.sampraneeth.tvmakeover.data

import android.content.Context
import android.os.StatFs
import android.util.Log
import com.sampraneeth.tvmakeover.core.ImdbRatings
import com.sampraneeth.tvmakeover.core.Title
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.FilterInputStream
import java.io.InputStream
import java.io.RandomAccessFile
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.GZIPInputStream

/**
 * The TV's copy of IMDb's ratings file (see [ImdbRatings]). Fetched in the
 * background a minute after the launcher comes up, then once a day. A failed try
 * is tried again after 5 minutes, then 30 minutes, 2 hours, 6 hours, and every
 * 12 hours after that; an app update starts that count over. The download is
 * read as it arrives (the text is never held), the titles kept are sorted in
 * memory, and the compact copy replaces the old one only when complete and sane.
 * Lookups read 8-byte records from the file; the last 2,000 answers are kept in memory.
 */
class ImdbStore(private val context: Context) {
    private val dir = File(context.filesDir, "imdb").apply { mkdirs() }
    private val file = File(dir, "ratings.bin")
    private val prefs = context.getSharedPreferences("imdb", Context.MODE_PRIVATE)
    private val lock = Any()
    private var raf: RandomAccessFile? = null
    private var count = 0
    private val memo = object : LinkedHashMap<Int, ImdbRatings.Row?>(256, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, ImdbRatings.Row?>?) = size > 2_000
    }

    private val _version = MutableStateFlow(prefs.getLong("updated_at", 0L))
    /** Changes when a new copy is swapped in, so lists re-sort with the new scores. */
    val version: StateFlow<Long> = _version

    val ready: Boolean get() = file.exists() && file.length() >= ImdbRatings.RECORD

    fun find(imdbId: String?): ImdbRatings.Row? {
        val id = ImdbRatings.idOf(imdbId) ?: return null
        synchronized(lock) {
            if (memo.containsKey(id)) return memo[id]
            val r = open() ?: return null
            val row = runCatching {
                ImdbRatings.find({ i, buf -> r.seek(i.toLong() * ImdbRatings.RECORD); r.readFully(buf) }, count, id)
            }.getOrNull()
            memo[id] = row
            return row
        }
    }

    /** Home went to the background: forget remembered answers and close the file (opened again on the next lookup). */
    fun trim() = synchronized(lock) {
        memo.clear()
        runCatching { raf?.close() }
        raf = null
    }

    /** The title with IMDb's score and votes from the file, when the file has it. */
    fun apply(t: Title): Title = if (t.imdbId == null) t else ImdbRatings.apply(t, find(t.imdbId))

    private fun open(): RandomAccessFile? {
        raf?.let { return it }
        if (!ready) return null
        return runCatching { RandomAccessFile(file, "r") }.getOrNull()?.also {
            raf = it
            count = (file.length() / ImdbRatings.RECORD).toInt()
        }
    }

    /** When to try next: a day after the last good copy, or after the wait for the failures so far. */
    fun nextTryAt(): Long {
        resetAfterUpdate()
        val failures = prefs.getInt("failures", 0)
        val good = prefs.getLong("updated_at", 0L)
        if (failures == 0) return if (ready && good > 0) good + DAY else 0L
        return prefs.getLong("tried_at", 0L) + retryWait(failures)
    }

    fun due(now: Long): Boolean = now >= nextTryAt()

    /** An app update clears the failure count, so a fixed build tries again within minutes. */
    private fun resetAfterUpdate() {
        val installed = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime }.getOrDefault(0L)
        if (installed != 0L && prefs.getLong("installed_at", 0L) != installed) {
            prefs.edit().putLong("installed_at", installed).putInt("failures", 0).putLong("tried_at", 0L).apply()
        }
    }

    /**
     * Downloads and swaps in a new copy. Runs on a background thread only. Stops
     * cleanly (keeping the old copy) when space is short, the download breaks or
     * the file doesn't look right.
     */
    fun refresh(now: Long) {
        resetAfterUpdate()
        prefs.edit().putLong("tried_at", now).apply()
        val free = runCatching { StatFs(dir.path).availableBytes }.getOrDefault(0L)
        if (free < MIN_FREE_BYTES) return fail("not enough space on the TV (${free / 1_048_576} MB free)")
        val tmp = File(dir, "ratings.tmp")
        tmp.delete()
        val start = System.currentTimeMillis()
        var downloaded = 0L
        val result = runCatching {
            val c = URL(ImdbRatings.URL).openConnection() as HttpURLConnection
            c.connectTimeout = 15_000
            c.readTimeout = 30_000
            try {
                if (c.responseCode !in 200..299) return fail("IMDb answered ${c.responseCode}")
                val counted = object : FilterInputStream(c.inputStream) {
                    override fun read(): Int = super.read().also { if (it >= 0) downloaded++ }
                    override fun read(b: ByteArray, off: Int, len: Int): Int = super.read(b, off, len).also { if (it > 0) downloaded += it }
                }
                GZIPInputStream(counted, 64 * 1024).use { gz: InputStream ->
                    BufferedOutputStream(FileOutputStream(tmp), 64 * 1024).use { out -> ImdbRatings.convert(gz, out) }
                }
            } finally {
                c.disconnect()
            }
        }
        val r = result.getOrElse { e ->
            tmp.delete()
            return fail(if (e is java.io.IOException && free < 2 * MIN_FREE_BYTES) "ran out of space or the download broke" else "the download broke")
        }
        if (!r.ok) {
            tmp.delete()
            return fail("the file didn't look right (${r.reason})")
        }
        val seconds = (System.currentTimeMillis() - start) / 1000
        synchronized(lock) {
            runCatching { raf?.close() }
            raf = null
            memo.clear()
            if (!tmp.renameTo(file)) {
                tmp.delete()
                return fail("couldn't replace the old copy")
            }
        }
        prefs.edit().putLong("updated_at", now).putInt("rows_kept", r.rowsKept).putInt("rows_read", r.rowsRead)
            .putLong("download_bytes", downloaded).putLong("seconds", seconds).putLong("peak_heap", r.peakHeap)
            .putInt("failures", 0).remove("last_error").apply()
        runCatching {
            Log.i(TAG, "imdb file: download ${downloaded} bytes in ${seconds}s, ${r.rowsRead} rows read, ${r.rowsKept} kept, " +
                "${r.duplicates} repeated, ${file.length()} bytes on the TV, memory peak ${r.peakHeap / 1_048_576} MB of ${Runtime.getRuntime().maxMemory() / 1_048_576} MB")
        }
        _version.value = now
    }

    private fun fail(why: String) {
        val failures = prefs.getInt("failures", 0) + 1
        prefs.edit().putString("last_error", why).putInt("failures", failures).apply()
        runCatching { Log.i(TAG, "imdb file: kept the old copy, $why; next try in ${retryWait(failures) / 60_000} min (app memory limit ${Runtime.getRuntime().maxMemory() / 1_048_576} MB)") }
    }

    /** For Settings: when, how big, how long, and the last problem if any. */
    fun status(): String {
        val at = prefs.getLong("updated_at", 0L)
        return ImdbRatings.status(
            updated = if (at > 0 && ready) SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(at)) else null,
            rowsKept = prefs.getInt("rows_kept", 0),
            bytesOnTv = if (ready) file.length() else 0L,
            downloadBytes = prefs.getLong("download_bytes", 0L),
            seconds = prefs.getLong("seconds", 0L),
            lastError = prefs.getString("last_error", null)?.let { e ->
                val next = nextTryAt()
                if (next > 0) "$e; next try ${SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(next))}" else e
            },
        )
    }

    companion object {
        private const val TAG = "TVMakeover"
        private const val HOUR = 60L * 60 * 1000
        private const val DAY = 24 * HOUR
        /** 5 min, 30 min, 2 h, 6 h, then 12 h. */
        fun retryWait(failures: Int): Long = when (failures) {
            0 -> 0L
            1 -> 5 * 60_000L
            2 -> 30 * 60_000L
            3 -> 2 * HOUR
            4 -> 6 * HOUR
            else -> 12 * HOUR
        }
        /** Room for the new copy (unmeasured; likely under 15 MB) next to the old one, with margin. */
        private const val MIN_FREE_BYTES = 64L * 1024 * 1024
    }
}

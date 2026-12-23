package com.sampraneeth.tvmakeover.core

import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream

/**
 * IMDb's own daily ratings file (title.ratings.tsv.gz on datasets.imdbws.com):
 * gzipped, tab separated, UTF-8, a header line, then one row per title:
 * tconst ("tt0111161"), averageRating ("9.3"), numVotes ("3012345"). "\N" means
 * missing. Personal, non-commercial use, with IMDb's credit line shown.
 *
 * The file isn't in number order (ids of different lengths come in text order,
 * so tt10000001 can come before tt1000001). [convert] reads it line by line,
 * never holding the text, keeps each title it wants as one 8-byte number in
 * memory, sorts them, drops repeated ids and writes a compact copy: 8 bytes a
 * title (id, votes, rating), sorted by id, so [find] is a binary search with
 * about 21 reads from the file.
 */
object ImdbRatings {
    const val URL = "https://datasets.imdbws.com/title.ratings.tsv.gz"
    const val HEADER = "tconst\taverageRating\tnumVotes"
    const val CREDIT = "Information courtesy of IMDb (https://www.imdb.com). Used with permission."
    const val RECORD = 8
    /** Rows with fewer votes are left out to save space; such a title falls back to OMDb's score. Every list floor is 50 or more. */
    const val KEEP_MIN_VOTES = 20
    /** Fewer rows than this means a broken or partial file: the old copy stays. (The real file has well over a million.) */
    const val MIN_ROWS = 300_000
    private const val MAX_VOTES = 0xFFFFFF
    /** First size of the in-memory array (8 MB); it grows by half when full. */
    const val START_CAPACITY = 1 shl 20
    /** Room kept free in the app's memory after each step. */
    const val MEMORY_MARGIN = 24L * 1024 * 1024

    /**
     * Peak memory for [kept] titles: while the array grows, the old and the new
     * array are both held (1 + 1.5 times), 8 bytes a title.
     */
    fun peakBytes(kept: Int, start: Int = START_CAPACITY): Long {
        var cap = start.toLong()
        var peak = cap * 8
        while (cap < kept) {
            val next = cap + cap / 2
            peak = maxOf(peak, (cap + next) * 8)
            cap = next
        }
        return peak
    }

    /** The app's own memory: whether [bytes] more fit with [MEMORY_MARGIN] to spare. */
    fun heapHas(bytes: Long): Boolean {
        val rt = Runtime.getRuntime()
        val used = rt.totalMemory() - rt.freeMemory()
        return rt.maxMemory() - used - bytes > MEMORY_MARGIN
    }

    fun heapUsed(): Long = Runtime.getRuntime().let { it.totalMemory() - it.freeMemory() }

    data class Row(val id: Int, val rating10: Int, val votes: Int) {
        val rating: Double get() = rating10 / 10.0
    }

    /** "tt0111161" to 111161; null if it isn't a title id. */
    fun idOf(tconst: String?): Int? {
        if (tconst == null || !tconst.startsWith("tt") || tconst.length < 3) return null
        return tconst.substring(2).toIntOrNull()?.takeIf { it > 0 }
    }

    fun parse(line: String): Row? {
        val p = line.split('\t')
        if (p.size != 3) return null
        val id = idOf(p[0]) ?: return null
        val rating = p[1].toDoubleOrNull()?.takeIf { it in 0.0..10.0 } ?: return null
        val votes = p[2].toIntOrNull()?.takeIf { it >= 0 } ?: return null
        return Row(id, Math.round(rating * 10).toInt(), votes)
    }

    /** [peakHeap]: the most memory the app used while converting, as Java's runtime reports it. */
    data class Result(val ok: Boolean, val rowsRead: Int, val rowsKept: Int, val reason: String, val duplicates: Int = 0, val peakHeap: Long = 0L)

    /** id in the top 32 bits, then votes (24), then rating (8): sorting the numbers sorts by id, then votes. */
    fun pack(r: Row): Long = (r.id.toLong() shl 32) or (minOf(r.votes, MAX_VOTES).toLong() shl 8) or (r.rating10.toLong() and 0xFF)
    fun unpack(x: Long): Row = Row((x ushr 32).toInt(), (x and 0xFF).toInt(), ((x ushr 8) and 0xFFFFFF).toInt())

    /**
     * Reads the unzipped file from [input] and writes the compact copy to [out].
     * Any order works. Fails (and the caller keeps the old copy) when the header
     * is different, too many lines don't read, there are too few rows, or the
     * app's memory runs short ([hasRoom] says whether that many more bytes fit).
     */
    fun convert(
        input: InputStream,
        out: OutputStream,
        minRows: Int = MIN_ROWS,
        keepMinVotes: Int = KEEP_MIN_VOTES,
        startCapacity: Int = START_CAPACITY,
        hasRoom: (Long) -> Boolean = ::heapHas,
    ): Result {
        val reader = BufferedReader(InputStreamReader(input, Charsets.UTF_8), 64 * 1024)
        val header = reader.readLine()?.removePrefix("\uFEFF")?.trimEnd('\r')
        if (header != HEADER) return Result(false, 0, 0, "header was different")
        var read = 0
        var kept = 0
        var bad = 0
        var peak = heapUsed()
        if (!hasRoom(startCapacity.toLong() * 8)) return Result(false, 0, 0, "not enough memory")
        var rows = try { LongArray(startCapacity) } catch (e: OutOfMemoryError) { return Result(false, 0, 0, "not enough memory") }
        while (true) {
            val line = reader.readLine() ?: break
            if (line.isEmpty()) continue
            read++
            val row = parse(line.trimEnd('\r'))
            if (row == null) {
                bad++
                continue
            }
            if (row.votes < keepMinVotes) continue
            if (kept == rows.size) {
                val next = rows.size + maxOf(rows.size / 2, 16)
                if (!hasRoom(next.toLong() * 8)) return Result(false, read, kept, "not enough memory at $kept titles")
                rows = try { rows.copyOf(next) } catch (e: OutOfMemoryError) { return Result(false, read, kept, "not enough memory at $kept titles") }
                peak = maxOf(peak, heapUsed())
            }
            rows[kept++] = pack(row)
        }
        if (read < minRows) return Result(false, read, kept, "only $read rows")
        if (bad > read / 100) return Result(false, read, kept, "$bad rows didn't read")
        java.util.Arrays.sort(rows, 0, kept) // in place, no second array
        peak = maxOf(peak, heapUsed())
        val buf = ByteArray(RECORD)
        var written = 0
        var duplicates = 0
        for (i in 0 until kept) {
            // Repeated id: the numbers are sorted by votes within an id, so the last one has the most.
            if (i + 1 < kept && (rows[i + 1] ushr 32) == (rows[i] ushr 32)) {
                duplicates++
                continue
            }
            val r = unpack(rows[i])
            buf[0] = (r.id ushr 24).toByte(); buf[1] = (r.id ushr 16).toByte(); buf[2] = (r.id ushr 8).toByte(); buf[3] = r.id.toByte()
            buf[4] = (r.votes ushr 16).toByte(); buf[5] = (r.votes ushr 8).toByte(); buf[6] = r.votes.toByte()
            buf[7] = r.rating10.toByte()
            out.write(buf)
            written++
        }
        return Result(true, read, written, "ok", duplicates, peak)
    }

    /** Reads record [index] (8 bytes) into [buf]; the store does this from the file on disk. */
    fun interface Records {
        fun read(index: Int, buf: ByteArray)
    }

    fun find(records: Records, count: Int, id: Int): Row? {
        val buf = ByteArray(RECORD)
        var lo = 0
        var hi = count - 1
        while (lo <= hi) {
            val mid = (lo + hi) ushr 1
            records.read(mid, buf)
            val got = ((buf[0].toInt() and 0xFF) shl 24) or ((buf[1].toInt() and 0xFF) shl 16) or ((buf[2].toInt() and 0xFF) shl 8) or (buf[3].toInt() and 0xFF)
            when {
                got < id -> lo = mid + 1
                got > id -> hi = mid - 1
                else -> {
                    val votes = ((buf[4].toInt() and 0xFF) shl 16) or ((buf[5].toInt() and 0xFF) shl 8) or (buf[6].toInt() and 0xFF)
                    return Row(id, buf[7].toInt() and 0xFF, votes)
                }
            }
        }
        return null
    }

    /** IMDb's file wins over a saved OMDb score; Rotten Tomatoes and Metacritic stay from OMDb. */
    fun apply(t: Title, row: Row?): Title {
        if (row == null) return t
        val s = t.scores ?: Scores(null, null, null)
        return t.copy(scores = s.copy(imdb = row.rating), imdbVotes = row.votes)
    }

    /** "IMDb scores: updated Dec 22, 21:40 · 612,345 titles, 4.9 MB on the TV · download 7.3 MB in 12 s". */
    fun status(updated: String?, rowsKept: Int, bytesOnTv: Long, downloadBytes: Long, seconds: Long, lastError: String?): String {
        val first = if (updated == null) "IMDb scores: not downloaded yet (OMDb's scores until then)" else
            "IMDb scores: updated $updated · ${"%,d".format(rowsKept)} titles, ${mb(bytesOnTv)} on the TV · download ${mb(downloadBytes)} in ${seconds} s"
        return if (lastError != null) "$first. Last try: $lastError" else first
    }

    private fun mb(b: Long) = "%.1f MB".format(b / 1_048_576.0)
}

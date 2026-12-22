package com.sampraneeth.tvmakeover.core

import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Locale

/** One service in India and the audio tracks it lists for a title. */
data class AudioService(val service: String, val country: String, val audios: List<String>)

/** A title from the saved audio list, with where each audio language is offered. */
data class AudioEntry(
    val key: String,
    val kind: Kind,
    val tmdbId: Long,
    val title: String,
    val year: Int?,
    /** Original language, ISO 639-1 ("ml"). */
    val language: String,
    /** The API's genre ids ("action", "scifi", ...). */
    val genres: List<String>,
    val services: List<AudioService>,
    /** Lower is more popular (page and place it came in). */
    val rank: Int,
    /** The month (yyyyMM) it was last seen in the API's answers. */
    val seen: String,
)

/** One run of search pages: one country's catalogs, one original language, movies or series. */
data class AudioSlot(val country: String, val language: String, val kind: Kind, val pages: Int = 0, val cursor: String? = null, val hasMore: Boolean = true) {
    fun same(o: AudioSlot) = country == o.country && language == o.language && kind == o.kind
}

data class AudioIndexState(
    val month: String,
    val slots: List<AudioSlot>,
    val entries: Map<String, AudioEntry>,
    val updatedAt: Long = 0L,
    /** Set to this month when the API refused for quota: nothing more until next month. */
    val pausedMonth: String? = null,
    /** Refusals (HTTP 429) this month; the third pauses the month. */
    val refusals: Int = 0,
)

/** One parsed search page. */
data class AudioPage(val entries: List<AudioEntry>, val hasMore: Boolean, val nextCursor: String?)

/**
 * A saved list of which titles in India have which audio tracks, so picking
 * Telugu can show a Malayalam film with a Telugu track.
 *
 * TMDB has no dub data, and the Streaming Availability API can't search by audio
 * language, but its filter search returns each title's audio tracks, 20 titles a
 * page. So the launcher walks the US catalogs first (what plays at home with no
 * VPN), then India's, every service the API has in each, by original language,
 * most popular first, a few pages a day, and keeps what it finds. Pages are saved
 * as they arrive and the walk resumes after a restart. Each new month it walks
 * again from the top, keeping what it already has.
 */
object AudioIndex {
    /** Catalogs walked, in order: the US (no VPN) first, then India. */
    val COUNTRIES = listOf("us", "in")
    /** Original languages walked per country. Titles made in Telugu already come from TMDB. */
    private val movieLanguages = mapOf("us" to listOf("ml", "ta", "hi", "kn"), "in" to listOf("ml", "ta", "hi", "kn", "en"))
    private val seriesLanguages = mapOf("us" to listOf("ml", "ta", "hi"), "in" to listOf("ml", "ta", "hi", "en"))
    const val PAGES_PER_SLOT = 15
    /** Pages a day, so the list fills in about a week without a burst of requests. */
    const val DAILY_PAGES = 30
    /** Pages a month for the list; the rest of the 900 a month stays for Details. */
    const val MONTHLY_PAGES = 300
    /** A language list adds at most this many titles from the saved list (each may need an OMDb lookup once). */
    const val MAX_EXTRA = 60

    /** Movies first, then series; in each, the US then India. */
    fun freshSlots(): List<AudioSlot> =
        COUNTRIES.flatMap { c -> movieLanguages.getValue(c).map { AudioSlot(c, it, Kind.Movie) } } +
            COUNTRIES.flatMap { c -> seriesLanguages.getValue(c).map { AudioSlot(c, it, Kind.Series) } }

    fun empty(month: String) = AudioIndexState(month, freshSlots(), emptyMap())

    val totalPages: Int get() = freshSlots().size * PAGES_PER_SLOT

    /**
     * Which slot to fetch next. Malayalam and Tamil movies in the US weigh least,
     * so the first day already covers the dubs most likely to have Telugu audio
     * that play with no VPN; then other US movies and India's Malayalam and Tamil
     * movies, then the rest, series last.
     */
    fun next(state: AudioIndexState): AudioSlot? =
        state.slots.withIndex()
            .filter { it.value.hasMore && it.value.pages < PAGES_PER_SLOT }
            .minByOrNull { (i, s) -> (s.pages + 1) * weight(s) * 100 + i }
            ?.value

    private fun weight(s: AudioSlot): Int {
        val south = s.language == "ml" || s.language == "ta"
        val us = s.country == "us"
        return when {
            s.kind == Kind.Movie && us && south -> 1
            s.kind == Kind.Movie && (us || south) -> 2
            s.kind == Kind.Movie -> 3
            us -> 3
            else -> 4
        }
    }

    fun pagesDone(state: AudioIndexState): Int = state.slots.sumOf { if (it.hasMore) it.pages else PAGES_PER_SLOT }

    /** A new month: walk again from the top. Titles not seen this month or last are dropped. */
    fun forMonth(state: AudioIndexState, month: String, previousMonth: String): AudioIndexState {
        if (state.month == month) return state
        val kept = state.entries.filterValues { it.seen == month || it.seen == previousMonth || it.seen == state.month }
        return AudioIndexState(month, freshSlots(), kept, state.updatedAt)
    }

    fun searchUrl(slot: AudioSlot): String {
        val type = if (slot.kind == Kind.Movie) "movie" else "series"
        val cursor = slot.cursor?.let { "&cursor=" + URLEncoder.encode(it, "UTF-8") }.orEmpty()
        return "${StreamJson.BASE}/shows/search/filters?country=${slot.country}&show_type=$type&series_granularity=show" +
            "&show_original_language=${slot.language}&order_by=popularity_alltime&order_direction=desc&output_language=en$cursor"
    }

    /** One search page. Only titles with at least one audio track listed are kept. */
    fun parsePage(json: String, slot: AudioSlot, month: String): AudioPage? = runCatching {
        val o = JSONObject(json)
        val shows = o.optJSONArray("shows") ?: return null
        val list = ArrayList<AudioEntry>()
        for (i in 0 until shows.length()) {
            val s = shows.optJSONObject(i) ?: continue
            val tmdb = s.optString("tmdbId")
            val kind = when {
                tmdb.startsWith("movie/") -> Kind.Movie
                tmdb.startsWith("tv/") -> Kind.Series
                else -> continue
            }
            val id = tmdb.substringAfter('/').toLongOrNull() ?: continue
            val links = StreamJson.parse(s.toString())
            // One service may list the title more than once in a country (an original
            // and a dub as separate entries): their audio tracks are combined.
            val services = links.flatMap { (country, ls) ->
                ls.filter { it.audios.isNotEmpty() }.groupBy { it.serviceName }.map { (name, group) ->
                    AudioService(name, country, group.flatMap { it.audios }.distinct())
                }
            }
            if (services.isEmpty()) continue
            val year = (if (kind == Kind.Movie) s.optInt("releaseYear", 0) else s.optInt("firstAirYear", 0)).takeIf { it > 0 }
            val genres = s.optJSONArray("genres")?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it)?.optString("id")?.lowercase(Locale.US)?.takeIf { g -> g.isNotEmpty() } } }.orEmpty()
            list += AudioEntry(
                key = "${kind.name}:$id",
                kind = kind,
                tmdbId = id,
                title = s.optString("title").ifBlank { s.optString("originalTitle") },
                year = year,
                language = slot.language,
                genres = genres,
                services = services,
                rank = slot.pages * 20 + i,
                seen = month,
            )
        }
        AudioPage(list, o.optBoolean("hasMore", false), o.optString("nextCursor").takeIf { it.isNotEmpty() })
    }.getOrNull()

    /** Adds a fetched page and moves that slot on. */
    fun merge(state: AudioIndexState, slot: AudioSlot, page: AudioPage, now: Long): AudioIndexState {
        val slots = state.slots.map {
            if (it.same(slot)) it.copy(pages = it.pages + 1, cursor = page.nextCursor, hasMore = page.hasMore && page.nextCursor != null) else it
        }
        val entries = state.entries.toMutableMap()
        page.entries.forEach { e ->
            val old = entries[e.key]
            entries[e.key] = if (old == null) e else e.copy(rank = minOf(old.rank, e.rank), services = combine(old.services, e.services))
        }
        return state.copy(slots = slots, entries = entries, updatedAt = now)
    }

    /** Same service and country: audio tracks combined; otherwise both kept. */
    fun combine(a: List<AudioService>, b: List<AudioService>): List<AudioService> =
        (a + b).groupBy { it.service to it.country }.map { (k, g) -> AudioService(k.first, k.second, g.flatMap { it.audios }.distinct()) }

    /** The API refused (HTTP 429): the third refusal in a month pauses the list until next month. */
    fun refused(state: AudioIndexState): AudioIndexState {
        val n = state.refusals + 1
        return state.copy(refusals = n, pausedMonth = if (n >= 3) state.month else state.pausedMonth)
    }

    /** Titles that list [audioLanguage] (a name, "Telugu") on some service, most popular first. */
    fun withAudio(state: AudioIndexState, audioLanguage: String, kind: Kind): List<AudioEntry> =
        state.entries.values
            .filter { e -> e.kind == kind && e.services.any { s -> s.audios.any { it.equals(audioLanguage, ignoreCase = true) } } }
            .sortedBy { it.rank }

    /** Does the entry belong in this genre? The API's genre ids, matched to our names ("Sci-fi" is "scifi"). */
    fun inGenre(e: AudioEntry, g: GenreEntry): Boolean {
        if (g == GenreBrowse.ALL) return true
        val id = when (val n = g.name.lowercase(Locale.US).replace("-", "")) {
            "kids" -> "family"
            else -> n
        }
        return id in e.genres
    }

    /** Does the entry fit the years chosen? Last 12 months uses this year and last (the list keeps years, not dates). */
    fun inYears(e: AudioEntry, choice: YearChoice, currentYear: Int): Boolean = when (choice) {
        YearChoice.AllTime -> true
        YearChoice.Last12 -> e.year != null && e.year >= currentYear - 1
        is YearChoice.Year -> e.year == choice.year
    }

    /**
     * "Telugu audio: Prime Video (US, no VPN), Netflix (India)", or null when it has none.
     * [home] is the TV's own country, where it plays with no VPN; it comes first.
     */
    fun mark(e: AudioEntry?, audioLanguage: String, home: String, countryName: (String) -> String): String? {
        val where = e?.services?.filter { s -> s.audios.any { it.equals(audioLanguage, ignoreCase = true) } }.orEmpty()
            .sortedBy { if (it.country.equals(home, ignoreCase = true)) 0 else 1 }
        if (where.isEmpty()) return null
        return "$audioLanguage audio: " + where.take(2).joinToString(", ") {
            val c = countryName(it.country.uppercase(Locale.US))
            "${it.service} (" + (if (it.country.equals(home, ignoreCase = true)) "$c, no VPN" else c) + ")"
        }
    }

    /** "Audio list (US, then India): 60 of 240 pages, 312 with Telugu audio, updated 22:40", for Settings. */
    fun progress(state: AudioIndexState, audioLanguage: String, clock: (Long) -> String): String {
        val count = state.entries.values.count { e -> e.services.any { s -> s.audios.any { it.equals(audioLanguage, ignoreCase = true) } } }
        val paused = if (state.pausedMonth == state.month) " Paused until next month (the API's monthly limit)." else ""
        val updated = if (state.updatedAt > 0) ", updated ${clock(state.updatedAt)}" else ", not started yet"
        return "Audio list (US, then India): ${pagesDone(state)} of $totalPages pages, $count with $audioLanguage audio$updated.$paused"
    }

    // ---- saved on the TV ----

    fun encode(s: AudioIndexState): String = JSONObject().apply {
        put("month", s.month); put("updatedAt", s.updatedAt); put("pausedMonth", s.pausedMonth ?: ""); put("refusals", s.refusals)
        put("slots", JSONArray().apply {
            s.slots.forEach { put(JSONObject().put("country", it.country).put("language", it.language).put("kind", it.kind.name).put("pages", it.pages).put("cursor", it.cursor ?: "").put("hasMore", it.hasMore)) }
        })
        put("entries", JSONArray().apply {
            s.entries.values.forEach { e ->
                put(JSONObject().put("key", e.key).put("kind", e.kind.name).put("id", e.tmdbId).put("title", e.title).put("year", e.year ?: 0)
                    .put("language", e.language).put("genres", JSONArray(e.genres)).put("rank", e.rank).put("seen", e.seen)
                    .put("services", JSONArray().apply { e.services.forEach { a -> put(JSONObject().put("service", a.service).put("country", a.country).put("audios", JSONArray(a.audios))) } }))
            }
        })
    }.toString()

    fun decode(json: String?, month: String): AudioIndexState = runCatching {
        val o = JSONObject(json ?: return empty(month))
        fun strings(a: JSONArray?) = if (a == null) emptyList() else (0 until a.length()).map { a.optString(it) }
        val slots = o.optJSONArray("slots")?.let { a ->
            (0 until a.length()).mapNotNull { i ->
                val x = a.optJSONObject(i) ?: return@mapNotNull null
                AudioSlot(x.optString("country").ifEmpty { "in" }, x.optString("language"), Kind.valueOf(x.optString("kind")), x.optInt("pages"), x.optString("cursor").ifEmpty { null }, x.optBoolean("hasMore", true))
            }
        }?.takeIf { it.isNotEmpty() } ?: freshSlots()
        val entries = o.optJSONArray("entries")?.let { a ->
            (0 until a.length()).mapNotNull { i ->
                val x = a.optJSONObject(i) ?: return@mapNotNull null
                runCatching {
                    AudioEntry(
                        key = x.getString("key"), kind = Kind.valueOf(x.getString("kind")), tmdbId = x.getLong("id"), title = x.optString("title"),
                        year = x.optInt("year").takeIf { it > 0 }, language = x.optString("language"), genres = strings(x.optJSONArray("genres")),
                        services = x.optJSONArray("services")?.let { sa -> (0 until sa.length()).mapNotNull { j -> sa.optJSONObject(j)?.let { y -> AudioService(y.optString("service"), y.optString("country"), strings(y.optJSONArray("audios"))) } } }.orEmpty(),
                        rank = x.optInt("rank"), seen = x.optString("seen"),
                    )
                }.getOrNull()
            }
        }.orEmpty().associateBy { it.key }
        AudioIndexState(o.optString("month").ifEmpty { month }, slots, entries, o.optLong("updatedAt"), o.optString("pausedMonth").ifEmpty { null }, o.optInt("refusals"))
    }.getOrDefault(empty(month))
}

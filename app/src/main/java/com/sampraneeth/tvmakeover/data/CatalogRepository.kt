package com.sampraneeth.tvmakeover.data

import android.content.Context
import com.sampraneeth.tvmakeover.BuildConfig
import com.sampraneeth.tvmakeover.core.CacheRule
import com.sampraneeth.tvmakeover.core.DeepLinks
import com.sampraneeth.tvmakeover.core.VpnCountry
import com.sampraneeth.tvmakeover.core.AudioIndexState
import com.sampraneeth.tvmakeover.core.AudioIndex
import com.sampraneeth.tvmakeover.core.CatalogUrls
import com.sampraneeth.tvmakeover.core.GenreBrowse
import com.sampraneeth.tvmakeover.core.GenreEntry
import com.sampraneeth.tvmakeover.core.GenreSource
import com.sampraneeth.tvmakeover.core.ListKind
import com.sampraneeth.tvmakeover.core.OmdbReply
import com.sampraneeth.tvmakeover.core.ScoreOutcome
import com.sampraneeth.tvmakeover.core.TopList
import com.sampraneeth.tvmakeover.core.YearChoice
import com.sampraneeth.tvmakeover.core.MonthlyBudget
import com.sampraneeth.tvmakeover.core.StreamJson
import com.sampraneeth.tvmakeover.core.StreamLink
import com.sampraneeth.tvmakeover.core.Kind
import com.sampraneeth.tvmakeover.core.OmdbJson
import com.sampraneeth.tvmakeover.core.Picks
import com.sampraneeth.tvmakeover.core.PickRotation
import com.sampraneeth.tvmakeover.core.Regions
import com.sampraneeth.tvmakeover.core.Title
import com.sampraneeth.tvmakeover.core.TitleCodec
import com.sampraneeth.tvmakeover.core.TmdbJson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

/** What Home shows: Tonight's pick and the row, chosen fresh each start. */
data class HomePicks(val tonight: Title?, val row: List<Title>, val source: Source)

enum class Source { Real, NoKeys, Offline }

/**
 * Real titles from TMDB, with IMDb, Rotten Tomatoes and Metacritic scores from
 * OMDb. A pool of candidates is kept on the TV for a few hours; each start picks
 * a new random set from it, so Home is never the same twice.
 *
 * OMDb's free key allows 1,000 lookups a day, so lookups are cached for days,
 * failures for half a day, and the launcher stops at 900 a day.
 */
class CatalogRepository private constructor(private val context: Context) {
    private val tmdbKey = BuildConfig.TMDB_API_KEY
    private val omdbKey = BuildConfig.OMDB_API_KEY
    private val streamingKey = BuildConfig.STREAMING_API_KEY
    val hasKeys = CatalogUrls.hasKeys(tmdbKey, omdbKey)
    /** The optional Streaming Availability key: links that open a title inside its app. */
    val hasStreamingKey = CatalogUrls.hasKeys(streamingKey, streamingKey)
    private val linkLock = Mutex()
    /** The last 60 titles' links (the rest are read from the TV's disk again). */
    private val linkMemory = object : LinkedHashMap<String, Map<String, List<StreamLink>>>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Map<String, List<StreamLink>>>?) = size > 60
    }

    /**
     * Home went to the background: drop what can be read again from the TV's disk
     * (pool, scores, saved details, links, the audio list, IMDb lookups).
     * Background jobs that hold their own copy finish with it and let it go.
     */
    fun trim() {
        synchronized(linkMemory) { linkMemory.clear() }
        poolMemory = null
        scoredCache = null
        indexState = null
        shownMemory = null
        imdb.trim()
        background.launch { detailsLock.withLock { if (flushJob?.isActive != true) details = null } }
    }
    private val urls = CatalogUrls(tmdbKey, omdbKey)
    // "catalog2": titles saved before logos and languages were added are fetched again.
    private val dir = File(context.cacheDir, "catalog2").apply { mkdirs() }
    private val prefs = context.getSharedPreferences("catalog", Context.MODE_PRIVATE)
    private val lookups = Semaphore(4)
    /** OMDb gets at most two calls at once, so a long list doesn't trip its rate limit. */
    private val omdbGate = Semaphore(2)
    private val detailsLock = Mutex()
    private val poolLock = Mutex()
    private var details: MutableMap<String, Pair<Long, Title>>? = null
    private val failed = HashMap<String, Long>()
    private val background = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** IMDb's own daily ratings file: its score and votes win over OMDb's (see [ImdbStore]). */
    private val imdb = ImdbStore(context)
    val imdbVersion: kotlinx.coroutines.flow.StateFlow<Long> get() = imdb.version
    private var imdbJob: Job? = null

    /**
     * A minute after the launcher comes up, fetch IMDb's file when it's due (see
     * [ImdbStore]), then keep waiting for the next due time while the launcher runs.
     * Never on the UI thread.
     */
    fun startImdbRefresh() {
        if (!hasKeys) return
        synchronized(this) {
            if (imdbJob?.isActive == true) return
            imdbJob = background.launch {
                delay(60_000)
                while (true) {
                    if (imdb.due(now())) imdb.refresh(now())
                    delay((imdb.nextTryAt() - now()).coerceIn(60_000L, 6 * 60 * 60_000L))
                }
            }
        }
    }

    /** Home's picks with the newest IMDb scores (when a new copy of the file comes in). */
    suspend fun rescore(p: HomePicks): HomePicks = withContext(Dispatchers.IO) { p.copy(tonight = p.tonight?.let(imdb::apply), row = p.row.map(imdb::apply)) }
    suspend fun rescore(list: List<Title>): List<Title> = withContext(Dispatchers.IO) { list.map(imdb::apply) }

    fun imdbStatus(): String = imdb.status()
    private var flushJob: Job? = null
    private var refreshing: Job? = null

    /** The TV's own country, for the Watch on row. TMDB calls the UK "GB". */
    val region: String = Locale.getDefault().country.uppercase().ifBlank { "US" }.let { if (it == "UK") "GB" else it }
    private val keepRegions = (Regions.shown + region).toSet()

    /**
     * [exclude]: what Home shows now, for the Refresh button. Refresh picks from
     * the saved pool, so a press costs no OMDb lookups.
     */
    suspend fun homePicks(seed: Int = Random.nextInt(), exclude: Set<String> = emptySet()): HomePicks = withContext(Dispatchers.IO) {
        if (!hasKeys) {
            if (exclude.isEmpty()) return@withContext samples(Source.NoKeys)
            val shuffled = Picks.choose(SampleMovies.all, max = 13, seed = seed, exclude = exclude)
            return@withContext if (shuffled.isEmpty()) samples(Source.NoKeys) else HomePicks(shuffled.first(), shuffled.drop(1), Source.NoKeys)
        }
        val cached = readPool()
        val pool = if (cached == null || cached.second.isEmpty()) fetchPool() else cached.second
        refreshPoolRegionsOnce(pool)
        val started = now()
        val scored = scoredPool(pool)
        // Grows the pool in the background (TMDB only, scored from IMDb's file), adding to it.
        if (cached == null || !CacheRule.fresh(cached.first, now(), CacheRule.PICKS_MS) || PickRotation.summaryUsable(scored) < POOL_TARGET) growPoolInBackground()
        val shown = shownTitles()
        val r = PickRotation.choose(scored, shown, exclude, seed)
        if (r.picks.isEmpty()) return@withContext samples(Source.Offline)
        saveShown(PickRotation.record(shown, r.picks, now(), scored.map { it.key }.toSet()))
        runCatching { android.util.Log.i(LOG_TAG, "picks: ${PickRotation.summary(scored)}, ${r.filledBelowRule} below 7.5 to fill the row, ${now() - started} ms") }
        HomePicks(r.picks.first(), r.picks.drop(1), Source.Real)
    }

    // ---- Home's pool: grows in the background, scored from IMDb's file ----

    @Volatile private var scoredCache: Triple<Int, Long, List<Title>>? = null

    /** The pool with IMDb's scores, worked out once per pool and per copy of the file. */
    private fun scoredPool(pool: List<Title>): List<Title> {
        val v = imdb.version.value
        scoredCache?.let { (id, ver, list) -> if (id == System.identityHashCode(pool) && ver == v) return list }
        return pool.map(imdb::apply).also { scoredCache = Triple(System.identityHashCode(pool), v, it) }
    }

    /** The saved pool, read from the TV once and kept in memory (Refresh stays quick with a big pool). */
    @Volatile private var poolMemory: Pair<Long, List<Title>>? = null
    private fun readPool(): Pair<Long, List<Title>>? = poolMemory ?: readTimed(poolFile)?.also { poolMemory = it }
    private fun writePool(list: List<Title>) {
        writeTimed(poolFile, list)
        poolMemory = now() to list
    }

    private val shownFile get() = File(dir, "shown.txt")
    @Volatile private var shownMemory: Map<String, Long>? = null
    private fun shownTitles(): Map<String, Long> = shownMemory ?: PickRotation.decode(runCatching { shownFile.takeIf { it.exists() }?.readText() }.getOrNull()).also { shownMemory = it }
    private fun saveShown(m: Map<String, Long>) {
        shownMemory = m
        background.launch { writeAtomic(shownFile, PickRotation.encode(m)) }
    }

    private var growing: Job? = null

    private fun growPoolInBackground() {
        synchronized(this) {
            if (growing?.isActive == true) return
            growing = background.launch { growPool() }
        }
    }

    /**
     * Adds up to [GROW_PER_RUN] new titles: the next TMDB discover page for each
     * language, movies and series in turn, then one TMDB details call per new title
     * (its IMDb id and where to watch; saved, so never asked again). No OMDb here:
     * scores come from IMDb's file. One TMDB call at a time, a quarter second apart.
     */
    private suspend fun growPool() = poolLock.withLock {
        val pool = LinkedHashMap<String, Title>()
        readPool()?.second?.forEach { pool[it.key] = it }
        var added = 0
        val slots = CatalogUrls.languages.flatMap { lang -> listOf(Kind.Movie, Kind.Series).map { lang to it } }
        for ((lang, kind) in slots) {
            if (added >= GROW_PER_RUN || pool.size >= POOL_MAX) break
            val key = "pool_page_${lang}_${kind.name}"
            val page = prefs.getInt(key, 1)
            delay(250)
            val found = Http.text(urls.discover(kind, lang, page))?.let { TmdbJson.results(it, kind) } ?: continue
            prefs.edit().putInt(key, if (found.isEmpty() || page >= POOL_PAGES) 1 else page + 1).apply()
            for (t in found) {
                if (added >= GROW_PER_RUN || pool.size >= POOL_MAX) break
                if (t.key in pool) continue
                delay(250)
                val d = cachedEntry(t)?.second ?: Http.text(urls.details(t.kind, t.id))?.let { TmdbJson.details(it, t.kind, keepRegions) }?.let { d ->
                    t.copy(
                        posterPath = t.posterPath ?: d.posterPath, backdropPath = t.backdropPath ?: d.backdropPath,
                        overview = t.overview.ifBlank { d.overview.orEmpty() }, genres = t.genres.ifEmpty { d.genres },
                        runtime = d.runtime, imdbId = d.imdbId, offers = d.offers, spokenLanguages = d.spokenLanguages,
                    )
                } ?: continue
                if (d.imdbId == null) continue
                pool[d.key] = d
                added++
            }
        }
        if (added > 0) {
            writePool(pool.values.toList())
            runCatching { android.util.Log.i(LOG_TAG, "pool grew by $added: ${PickRotation.summary(pool.values.map(imdb::apply))}") }
        } else {
            // Nothing new this time: mark the pool fresh so it isn't asked again for 6 hours.
            readPool()?.second?.takeIf { it.isNotEmpty() }?.let { writePool(it) }
        }
    }

    /** Rotten Tomatoes and Metacritic for the titles on screen only (OMDb, inside its daily limit; saved after). */
    suspend fun fillScores(p: HomePicks): HomePicks = withContext(Dispatchers.IO) {
        val all = listOfNotNull(p.tonight) + p.row
        val done = all.map { t -> if (t.scores?.rottenTomatoes != null || t.scores?.metacritic != null) t else enrich(t) }
        HomePicks(done.firstOrNull(), done.drop(1), p.source)
    }

    suspend fun trending(): List<Title> = withContext(Dispatchers.IO) {
        if (!hasKeys) return@withContext SampleMovies.trending
        val file = File(dir, "trending.json")
        val saved = readTimed(file)
        val list = if (saved != null && CacheRule.fresh(saved.first, now(), CacheRule.PICKS_MS)) saved.second else {
            val fresh = Http.text(urls.trending())?.let { TmdbJson.results(it, Kind.Movie) }.orEmpty().take(6)
            val enriched = enrichAll(fresh)
            if (enriched.any { it.scores != null }) writeTimed(file, enriched)
            enriched.ifEmpty { saved?.second.orEmpty() }
        }
        list.take(3).map(imdb::apply)
    }

    suspend fun search(query: String): List<Title> = withContext(Dispatchers.IO) {
        if (!hasKeys) return@withContext SampleMovies.all.filter { it.name.contains(query, ignoreCase = true) }
        Http.text(urls.search(query))?.let { TmdbJson.results(it, Kind.Movie) }.orEmpty().distinctBy { it.key }.take(20)
    }

    /**
     * Adds runtime, IMDb id, where to watch, IMDb's genres and the three scores.
     * Scores are kept 3 days (30 for titles two or more years old). A title with
     * no score remembers why (see [scoreNote]) and is asked about again later:
     * failed lookups after 15 minutes, "not rated yet" after a day.
     */
    suspend fun enrich(title: Title): Title = withContext(Dispatchers.IO) { imdb.apply(enrichInner(title)) }

    private suspend fun enrichInner(title: Title): Title = withContext(Dispatchers.IO) {
        if (!hasKeys || title.id < 0) return@withContext title
        cachedEntry(title)?.let { (savedAt, cached) ->
            return@withContext if (savedAt < regionsSince) refreshOffers(cached) else cached
        }
        missFor(title.key)?.let { m ->
            if (now() - m.at < TopList.retryAfterMs(m.outcome) && m.outcome != ScoreOutcome.DailyLimit) return@withContext m.title ?: title
            // With IMDb's file, a title still gets its score when OMDb's daily limit is used up.
            if (m.outcome == ScoreOutcome.DailyLimit && !omdbBudgetLeft() && !imdb.ready) return@withContext m.title ?: title
        }
        lookups.withPermit {
            val d = Http.text(urls.details(title.kind, title.id))?.let { TmdbJson.details(it, title.kind, keepRegions) }
            if (d == null) {
                recordMiss(title, ScoreOutcome.LookupFailed)
                return@withContext title
            }
            var imdbId = d.imdbId
            var reply: OmdbReply? = if (imdbId != null) omdbCall(urls.omdb(imdbId)) else null
            if (imdbId == null || reply?.outcome == ScoreOutcome.NotOnImdb) {
                // TMDB often has no IMDb id for new or regional titles: ask OMDb by
                // name and year, and use it only if it's clearly the same title.
                val byName = omdbCall(urls.omdbByTitle(title.name, title.year, title.kind))
                val found = byName.outcome == ScoreOutcome.Scored || byName.outcome == ScoreOutcome.NotRatedYet
                reply = when {
                    found && OmdbJson.sameTitle(byName, title.name, title.year) -> byName.also { imdbId = it.imdbId ?: imdbId }
                    reply != null -> reply
                    byName.outcome == ScoreOutcome.LookupFailed || byName.outcome == ScoreOutcome.DailyLimit -> byName
                    else -> OmdbReply(ScoreOutcome.NotOnImdb, null)
                }
            }
            val r = reply ?: OmdbReply(ScoreOutcome.NotOnImdb, null)
            val full = title.copy(
                posterPath = title.posterPath ?: d.posterPath,
                backdropPath = title.backdropPath ?: d.backdropPath,
                overview = title.overview.ifBlank { d.overview.orEmpty() },
                genres = title.genres.ifEmpty { d.genres },
                runtime = d.runtime,
                imdbId = imdbId,
                offers = d.offers,
                spokenLanguages = d.spokenLanguages,
                scores = r.result?.scores ?: title.scores,
                imdbVotes = r.result?.imdbVotes ?: title.imdbVotes,
                imdbGenres = r.result?.genres?.ifEmpty { null } ?: title.imdbGenres,
            )
            // Saved only once OMDb answered, so Rotten Tomatoes and Metacritic come too.
            // Until then the title is looked up again (TMDB only once OMDb's day is used
            // up) and IMDb's file still gives it a score.
            if (r.outcome == ScoreOutcome.Scored) {
                clearMiss(full.key)
                saveDetails(full)
            } else {
                recordMiss(full, r.outcome)
            }
            full
        }
    }

    /** Why a title has no IMDb score, in words for the screen. */
    fun scoreNote(t: Title): String = TopList.scoreNote(missFor(t.key)?.outcome)

    /** One OMDb call within the daily budget; one quiet retry if the network fails. */
    private suspend fun omdbCall(url: String?): OmdbReply {
        if (url == null) return OmdbReply(ScoreOutcome.NotOnImdb, null)
        if (!takeOmdbBudget()) return OmdbReply(ScoreOutcome.DailyLimit, null)
        return omdbGate.withPermit {
            var text = Http.text(url)
            if (text == null) {
                delay(1_500)
                text = Http.text(url)
            }
            OmdbJson.reply(text).also { if (it.outcome == ScoreOutcome.DailyLimit) useUpOmdbBudget() }
        }
    }

    // ---- titles with no score: why, and when to ask again ----

    private class Miss(val outcome: ScoreOutcome, val at: Long, val title: Title?)

    private val misses: HashMap<String, Miss> by lazy { loadMisses() }

    private fun missFor(key: String): Miss? = synchronized(misses) { misses[key] }

    private fun recordMiss(t: Title, outcome: ScoreOutcome) {
        synchronized(misses) {
            misses[t.key] = Miss(outcome, now(), t)
            misses.entries.removeAll { now() - it.value.at > TopList.MAX_SCORE_TTL_MS }
            saveMisses()
        }
    }

    private fun clearMiss(key: String) {
        synchronized(misses) { if (misses.remove(key) != null) saveMisses() }
    }

    private var missesJob: Job? = null

    /** Written once things go quiet, not after every title. Call holding the misses lock. */
    private fun saveMisses() {
        missesJob?.cancel()
        missesJob = background.launch {
            delay(2_000)
            val lines = synchronized(misses) { misses.entries.joinToString("\n") { "${it.key}|${it.value.outcome.name}|${it.value.at}" } }
            writeAtomic(File(dir, "misses.txt"), lines)
        }
    }

    private fun loadMisses(): HashMap<String, Miss> = runCatching {
        val f = File(dir, "misses.txt")
        val map = HashMap<String, Miss>()
        if (f.exists()) f.readLines().forEach { line ->
            val p = line.split('|')
            if (p.size == 3) {
                val o = runCatching { ScoreOutcome.valueOf(p[1]) }.getOrNull()
                val at = p[2].toLongOrNull()
                if (o != null && at != null) map[p[0]] = Miss(o, at, null)
            }
        }
        map
    }.getOrDefault(HashMap())

    // ---- Australia and New Zealand were added: saved titles fetch where-to-watch again once ----

    /** When this TV first ran with the five countries; titles saved before it fetch where-to-watch again. */
    private val regionsSince: Long by lazy {
        if (prefs.getInt("regions_version", 1) < Regions.VERSION) {
            val t = now()
            prefs.edit().putInt("regions_version", Regions.VERSION).putLong("regions_since", t).apply()
            t
        } else {
            prefs.getLong("regions_since", 0L)
        }
    }

    /** TMDB only (no OMDb lookup): where to watch for the five countries. */
    private suspend fun refreshOffers(t: Title): Title = lookups.withPermit {
        val d = Http.text(urls.details(t.kind, t.id))?.let { TmdbJson.details(it, t.kind, keepRegions) } ?: return@withPermit t
        val fresh = t.copy(offers = d.offers, spokenLanguages = d.spokenLanguages.ifEmpty { t.spokenLanguages })
        saveDetails(fresh)
        fresh
    }

    /**
     * Deep links and audio/subtitle languages per country, for one title. Asked
     * only when Details opens or a service is pressed, cached for a week, and
     * capped each month so the free plan's limit is never reached.
     */
    suspend fun streamLinks(title: Title): Map<String, List<StreamLink>> = withContext(Dispatchers.IO) {
        if (!hasStreamingKey || title.id < 0) return@withContext emptyMap()
        val key = title.key
        linkLock.withLock {
            synchronized(linkMemory) { linkMemory[key] }?.let { return@withContext it }
            val file = File(linkDir, key.replace(':', '-') + ".json")
            val saved = runCatching {
                if (!file.exists()) null else {
                    val text = file.readText()
                    text.substringBefore('\n').toLong() to text.substringAfter('\n')
                }
            }.getOrNull()
            if (saved != null && CacheRule.fresh(saved.first, now(), LINKS_MS)) {
                return@withContext StreamJson.parse(saved.second).also { synchronized(linkMemory) { linkMemory[key] = it } }
            }
            if (recentlyFailed("links:$key") || !takeStreamingBudget()) {
                return@withContext saved?.let { StreamJson.parse(it.second) }.orEmpty()
            }
            val body = Http.text(StreamJson.showUrl(title.kind, title.id), headers = mapOf("X-API-Key" to streamingKey))
            val parsed = body?.let { StreamJson.parse(it) }
            if (body == null || parsed == null) {
                markFailed("links:$key")
                return@withContext saved?.let { StreamJson.parse(it.second) }.orEmpty()
            }
            // Keep only what the launcher shows: the five countries and this TV's.
            val kept = parsed.filterKeys { it in keepRegions }
            // What the API said, per country and service (no key in it), to check dub data on the TV.
            runCatching {
                // Each entry on its own line part, so a second Prime entry with a dub shows up.
                android.util.Log.i(LOG_TAG, "audio ${title.key} ${title.name}: " + DeepLinks.logLine(kept))
            }
            writeAtomic(file, "${now()}\n" + StreamJson.encode(kept))
            synchronized(linkMemory) { linkMemory[key] = kept }
            kept
        }
    }

    private val linkDir get() = File(dir, "links").apply { mkdirs() }

    private fun takeStreamingBudget(): Boolean = synchronized(prefs) {
        val month = SimpleDateFormat("yyyyMM", Locale.US).format(Date())
        val r = MonthlyBudget.take(prefs.getString("links_month", null), prefs.getInt("links_used", 0), month, STREAMING_MONTHLY_LIMIT)
        if (r.allowed) prefs.edit().putString("links_month", month).putInt("links_used", r.used).apply()
        r.allowed
    }

    /** A genre list: the titles to show, whether OMDb's daily limit cut it short, and where it came from. */
    data class GenreList(val titles: List<Title>, val limitHit: Boolean, val source: GenreSource?)

    /**
     * Browse by genre, one kind (movies or series) at a time. All time and single
     * years: top 50 by real IMDb score with a vote minimum (see [TopList]).
     * Last 12 months: newest titles, best IMDb score first. TMDB candidates are
     * saved (a week for all time and past years, a day for this year, 12 hours
     * for the last 12 months); scores are looked up through [enrich], which
     * caches them, so titles shared between lists are looked up once.
     */
    suspend fun genreList(
        genre: GenreEntry,
        kind: ListKind,
        choice: YearChoice,
        language: String? = null,
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ): GenreList = withContext(Dispatchers.IO) {
        val source = TopList.source(genre, kind.kind)
        val today = java.time.LocalDate.now()
        if (!hasKeys) {
            val samples = SampleMovies.all.filter { t ->
                t.kind == kind.kind && (genre == GenreBrowse.ALL || t.genres.any { it.equals(genre.name, true) }) && (language == null || t.language == language)
            }
            return@withContext GenreList(GenreBrowse.sort(samples), false, source)
        }
        if (source == null) return@withContext GenreList(emptyList(), false, null)
        val choiceKey = when (choice) {
            YearChoice.AllTime -> "all"
            YearChoice.Last12 -> "recent"
            is YearChoice.Year -> choice.year.toString()
        }
        val file = File(dir, "genre-" + genre.name.lowercase(Locale.US).filter { it.isLetterOrDigit() } + "-${kind.name.lowercase(Locale.US)}-$choiceKey-${language ?: "any"}.json")
        val ttl = when (choice) {
            YearChoice.Last12 -> GENRE_MS
            is YearChoice.Year -> if (choice.year >= today.year) DAY_MS else WEEK_MS
            YearChoice.AllTime -> WEEK_MS
        }
        val saved = readTimed(file)?.takeIf { it.second.isNotEmpty() && CacheRule.fresh(it.first, now(), ttl) }?.second
        val fetched = saved ?: fetchCandidates(source, kind.kind, choice, today, language).also { if (it.isNotEmpty()) writeTimed(file, it) }
        // Picking a language also brings titles made in another language that have
        // an audio track in it, from the saved audio list (no new lookups for the list).
        val audioName = TopList.languages.firstOrNull { it.code == language }?.label
        val extras = if (audioName == null) emptyList() else {
            AudioIndex.withAudio(audioIndex(), audioName, kind.kind)
                .filter { it.language != language && AudioIndex.inGenre(it, genre) && AudioIndex.inYears(it, choice, today.year) }
                .take(AudioIndex.MAX_EXTRA)
                .map { e -> Title(e.tmdbId, e.kind, e.title, e.year, emptyList(), "", e.language, null, null) }
        }
        val candidates = (fetched + extras).distinctBy { it.key }
        val extraKeys = extras.map { it.key }.toSet()
        coroutineScope {
            val done = java.util.concurrent.atomic.AtomicInteger(0)
            onProgress(0, candidates.size)
            val enriched = candidates.map { t ->
                async { enrich(t).also { onProgress(done.incrementAndGet(), candidates.size) } }
            }.awaitAll()
            val outcomes = enriched.groupingBy { if (it.scores?.imdb != null) ScoreOutcome.Scored else missFor(it.key)?.outcome ?: ScoreOutcome.LookupFailed }.eachCount()
            runCatching { android.util.Log.i(LOG_TAG, "genre ${genre.name} ${kind.name} $choiceKey ${language ?: "any"}: ${enriched.size} candidates, $outcomes") }
            val shown = TopList.select(enriched, choice, today.year, source, language, extraKeys)
            GenreList(shown, limitHit = (outcomes[ScoreOutcome.DailyLimit] ?: 0) > 0, source = source)
        }
    }

    private suspend fun fetchCandidates(source: GenreSource, kind: Kind, choice: YearChoice, today: java.time.LocalDate, language: String?): List<Title> = coroutineScope {
        fun get(url: String) = Http.text(url)?.let { TmdbJson.results(it, kind) }.orEmpty().filter { it.kind == kind }
        if (choice == YearChoice.Last12) {
            val (from, to) = GenreBrowse.window(today)
            val more = if (source.borrowed) 2 else 1
            if (language != null) {
                return@coroutineScope get(urls.discoverRecent(kind, source.tmdbIds, language, from, to)).take(20 * more)
            }
            val perLanguage = CatalogUrls.languages.associateWith { lang ->
                async { get(urls.discoverRecent(kind, source.tmdbIds, lang, from, to)).take(6 * more) }
            }.mapValues { it.value.await() }
            val anyLanguage = async { get(urls.discoverRecent(kind, source.tmdbIds, null, from, to)).take(10 * more) }.await()
            GenreBrowse.mix(perLanguage, anyLanguage, perLanguageMax = 6 * more, anyMax = 10 * more)
        } else {
            val year = (choice as? YearChoice.Year)?.year
            TopList.plan(choice, kind, source.borrowed, language).map { q ->
                async { get(urls.discoverTop(kind, source.tmdbIds, q.language, year, q.minTmdbVotes, q.page, today.toString())).take(q.take) }
            }.awaitAll().flatten().distinctBy { it.key }
        }
    }

    // ---- saved audio list (which titles in India have which audio tracks) ----

    private val indexLock = Mutex()
    private var indexJob: Job? = null
    @Volatile private var indexState: AudioIndexState? = null
    private val indexFile get() = File(dir, "audio-index.json")

    private fun month(): String = java.time.YearMonth.now().toString().replace("-", "")
    private fun previousMonth(): String = java.time.YearMonth.now().minusMonths(1).toString().replace("-", "")

    /** The saved audio list (read from the TV once, then kept in memory). */
    fun audioIndex(): AudioIndexState = indexState ?: AudioIndex.decode(runCatching { indexFile.takeIf { it.exists() }?.readText() }.getOrNull(), month()).also { indexState = it }

    /** "Telugu audio on Prime Video, India" for a title made in another language, or null. */
    fun audioMark(t: Title, audioLanguage: String): String? {
        if (TopList.languages.firstOrNull { it.label == audioLanguage }?.code == t.language) return null
        return AudioIndex.mark(audioIndex().entries[t.key], audioLanguage, region) { VpnCountry.name(it) }
    }

    /** From the saved audio list (no lookups): does this service list [audioLanguage] for the title in [country]? */
    fun indexHasAudio(t: Title, country: String, offer: com.sampraneeth.tvmakeover.core.WatchOffer, audioLanguage: String): Boolean {
        val e = audioIndex().entries[t.key] ?: return false
        val name = offer.providerName.lowercase(Locale.US).filter { it.isLetterOrDigit() }.removeSuffix("plus")
        return e.services.any { s ->
            s.country.equals(country, ignoreCase = true) &&
                s.audios.any { it.equals(audioLanguage, ignoreCase = true) } &&
                s.service.lowercase(Locale.US).filter { it.isLetterOrDigit() }.removeSuffix("plus").let { n -> n.isNotEmpty() && (n.contains(name) || name.contains(n)) }
        }
    }

    /** Whether the TV has a network that offers internet right now. */
    fun online(): Boolean = runCatching {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }.getOrDefault(true)

    fun audioIndexProgress(audioLanguage: String): String =
        if (!hasStreamingKey) "Audio list: off (no Streaming Availability key)." else AudioIndex.progress(audioIndex(), audioLanguage) { SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(it)) }

    /**
     * Walks a few more pages of the audio list in the background: at most
     * [AudioIndex.DAILY_PAGES] a day and [AudioIndex.MONTHLY_PAGES] a month,
     * inside the 900-a-month cap shared with Details. Each page is saved as it
     * arrives. A refusal from the API (HTTP 429) stops for the day; the third in
     * a month pauses until next month.
     */
    fun startAudioIndex() {
        if (!hasStreamingKey) return
        synchronized(this) {
            if (indexJob?.isActive == true) return
            indexJob = background.launch { runAudioIndex() }
        }
    }

    private suspend fun runAudioIndex() = indexLock.withLock {
        var state = AudioIndex.forMonth(audioIndex(), month(), previousMonth())
        if (state !== indexState) saveIndex(state)
        if (state.pausedMonth == state.month) return@withLock
        repeat(AudioIndex.DAILY_PAGES) {
            val slot = AudioIndex.next(state) ?: return@withLock
            if (!takeIndexBudget()) return@withLock
            if (!takeStreamingBudget()) return@withLock
            val answer = Http.fetch(AudioIndex.searchUrl(slot), timeoutMs = 15_000, headers = mapOf("X-API-Key" to streamingKey))
            if (answer.status == 429) {
                state = AudioIndex.refused(state)
                saveIndex(state)
                runCatching { android.util.Log.i(LOG_TAG, "audio list: refused by the API (${state.refusals} this month)") }
                return@withLock
            }
            val page = answer.body?.let { AudioIndex.parsePage(it, slot, state.month) } ?: return@withLock
            state = AudioIndex.merge(state, slot, page, now())
            saveIndex(state)
            delay(1_500)
        }
    }

    private fun saveIndex(state: AudioIndexState) {
        indexState = state
        writeAtomic(indexFile, AudioIndex.encode(state))
    }

    /** The list's own daily and monthly page counts (on top of the shared monthly cap). */
    private fun takeIndexBudget(): Boolean = synchronized(prefs) {
        val day = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        val m = month()
        val dayUsed = if (prefs.getString("index_day", "") == day) prefs.getInt("index_day_used", 0) else 0
        val monthUsed = if (prefs.getString("index_month", "") == m) prefs.getInt("index_month_used", 0) else 0
        if (dayUsed >= AudioIndex.DAILY_PAGES || monthUsed >= AudioIndex.MONTHLY_PAGES) return false
        prefs.edit().putString("index_day", day).putInt("index_day_used", dayUsed + 1)
            .putString("index_month", m).putInt("index_month_used", monthUsed + 1).apply()
        true
    }

    /** Once after Australia and New Zealand were added: the saved pool gets their where-to-watch (TMDB only). */
    private fun refreshPoolRegionsOnce(pool: List<Title>) {
        if (prefs.getInt("pool_regions", 1) >= Regions.VERSION || pool.isEmpty()) return
        prefs.edit().putInt("pool_regions", Regions.VERSION).apply()
        background.launch {
            val refreshed = enrichAll(pool)
            poolLock.withLock { writePool(refreshed) }
        }
    }

    private fun refreshInBackground() {
        synchronized(this) {
            if (refreshing?.isActive == true) return
            refreshing = background.launch { fetchPool() }
        }
    }

    /** One pool fetch at a time; a second caller waits and reuses the first's result. */
    private suspend fun fetchPool(): List<Title> = poolLock.withLock {
        readPool()?.takeIf { CacheRule.fresh(it.first, now(), CacheRule.PICKS_MS) && it.second.isNotEmpty() }?.let { return it.second }
        coroutineScope {
            val rnd = Random(now())
            val candidates = CatalogUrls.languages.flatMap { lang ->
                listOf(Kind.Movie to 5, Kind.Series to 3).map { (kind, take) ->
                    async {
                        val page = 1 + rnd.nextInt(2)
                        val first = Http.text(urls.discover(kind, lang, page))?.let { TmdbJson.results(it, kind) }.orEmpty()
                        val list = first.ifEmpty {
                            if (page == 1) emptyList()
                            else Http.text(urls.discover(kind, lang, 1))?.let { TmdbJson.results(it, kind) }.orEmpty()
                        }
                        list.shuffled(rnd).take(take)
                    }
                }
            }.awaitAll().flatten()
            val enriched = enrichAll(candidates)
            // Keep the pool only if enough titles pass the rating rules; otherwise
            // (scores missing, the daily limit reached) try again next start.
            if (Picks.choose(enriched, max = 13, seed = 0).size >= MIN_POOL_PICKS) writePool(enriched)
            enriched
        }
    }

    private suspend fun enrichAll(list: List<Title>): List<Title> = coroutineScope {
        list.map { async { enrich(it) } }.awaitAll()
    }

    private fun samples(source: Source) = HomePicks(SampleMovies.tonight, SampleMovies.forYou, source)

    // ---- OMDb daily budget ----

    private fun takeOmdbBudget(): Boolean = synchronized(prefs) {
        val day = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        val used = if (prefs.getString("omdb_day", "") == day) prefs.getInt("omdb_used", 0) else 0
        if (used >= OMDB_DAILY_LIMIT) return false
        prefs.edit().putString("omdb_day", day).putInt("omdb_used", used + 1).apply()
        true
    }

    private fun omdbBudgetLeft(): Boolean = synchronized(prefs) {
        val day = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        val used = if (prefs.getString("omdb_day", "") == day) prefs.getInt("omdb_used", 0) else 0
        used < OMDB_DAILY_LIMIT
    }

    /** OMDb said its daily limit was reached: stop asking until tomorrow. */
    private fun useUpOmdbBudget() = synchronized(prefs) {
        val day = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        prefs.edit().putString("omdb_day", day).putInt("omdb_used", OMDB_DAILY_LIMIT).apply()
    }

    private fun recentlyFailed(key: String) = synchronized(failed) { failed[key]?.let { CacheRule.fresh(it, now(), FAILED_MS) } == true }
    private fun markFailed(key: String) = synchronized(failed) { failed[key] = now() }

    // ---- small file cache ----

    private val poolFile get() = File(dir, "pool.json")

    private fun readTimed(file: File): Pair<Long, List<Title>>? = runCatching {
        if (!file.exists()) return null
        val text = file.readText()
        val savedAt = text.substringBefore('\n').toLong()
        savedAt to TitleCodec.decode(text.substringAfter('\n'))
    }.getOrNull()

    private fun writeTimed(file: File, list: List<Title>) = writeAtomic(file, "${now()}\n${TitleCodec.encode(list)}")

    private fun writeAtomic(file: File, text: String) {
        runCatching {
            val tmp = File.createTempFile(file.name, ".tmp", dir)
            tmp.writeText(text)
            if (!tmp.renameTo(file)) tmp.delete()
        }
    }

    /** The saved details and when they were saved, if still fresh (longer for older titles). */
    private suspend fun cachedEntry(t: Title): Pair<Long, Title>? = detailsLock.withLock {
        val map = details ?: loadDetails().also { details = it }
        map[t.key]?.takeIf { CacheRule.fresh(it.first, now(), TopList.scoreTtlMs(it.second.year, currentYear())) }
    }

    private fun currentYear() = java.time.LocalDate.now().year

    private suspend fun saveDetails(t: Title) {
        detailsLock.withLock {
            val map = details ?: loadDetails().also { details = it }
            map[t.key] = now() to t
            map.entries.removeAll { !CacheRule.fresh(it.value.first, now(), TopList.MAX_SCORE_TTL_MS) }
        }
        scheduleFlush()
    }

    /** Writes the details cache once things go quiet, not after every lookup. */
    private fun scheduleFlush() {
        synchronized(this) {
            flushJob?.cancel()
            flushJob = background.launch {
                delay(2_000)
                val snapshot = detailsLock.withLock { details?.toMap().orEmpty() }
                val stamps = snapshot.entries.joinToString(",") { "${it.key}=${it.value.first}" }
                writeAtomic(File(dir, "details.json"), stamps + "\n" + TitleCodec.encode(snapshot.values.map { it.second }))
            }
        }
    }

    private fun loadDetails(): MutableMap<String, Pair<Long, Title>> = runCatching {
        val text = File(dir, "details.json").takeIf { it.exists() }?.readText() ?: return mutableMapOf()
        val stamps = text.substringBefore('\n').split(',').mapNotNull { e ->
            val k = e.substringBeforeLast('=', "")
            val v = e.substringAfterLast('=', "").toLongOrNull()
            if (k.isEmpty() || v == null) null else k to v
        }.toMap()
        TitleCodec.decode(text.substringAfter('\n')).mapNotNull { t -> stamps[t.key]?.let { t.key to (it to t) } }.toMap().toMutableMap()
    }.getOrDefault(mutableMapOf())

    private fun now() = System.currentTimeMillis()

    companion object {
        private const val MIN_POOL_PICKS = 6
        /** Aim for this many titles that pass 7.5+ and 200 votes. */
        private const val POOL_TARGET = 300
        private const val POOL_MAX = 900
        private const val POOL_PAGES = 10
        private const val GROW_PER_RUN = 120
        private const val OMDB_DAILY_LIMIT = 900
        private const val FAILED_MS = 12L * 60 * 60 * 1000
        private const val LINKS_MS = 7L * 24 * 60 * 60 * 1000
        private const val GENRE_MS = 12L * 60 * 60 * 1000
        private const val DAY_MS = 24L * 60 * 60 * 1000
        private const val WEEK_MS = 7 * DAY_MS
        private const val LOG_TAG = "TVMakeover"
        /** Below the free plan's monthly requests, so the launcher never hits the limit. */
        private const val STREAMING_MONTHLY_LIMIT = 900

        @Volatile private var instance: CatalogRepository? = null

        fun get(context: Context): CatalogRepository =
            instance ?: synchronized(this) { instance ?: CatalogRepository(context.applicationContext).also { instance = it } }
    }
}

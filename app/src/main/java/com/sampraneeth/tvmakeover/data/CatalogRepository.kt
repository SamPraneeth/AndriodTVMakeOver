package com.sampraneeth.tvmakeover.data

import android.content.Context
import com.sampraneeth.tvmakeover.BuildConfig
import com.sampraneeth.tvmakeover.core.CacheRule
import com.sampraneeth.tvmakeover.core.CatalogUrls
import com.sampraneeth.tvmakeover.core.GenreBrowse
import com.sampraneeth.tvmakeover.core.GenreEntry
import com.sampraneeth.tvmakeover.core.MonthlyBudget
import com.sampraneeth.tvmakeover.core.StreamJson
import com.sampraneeth.tvmakeover.core.StreamLink
import com.sampraneeth.tvmakeover.core.Kind
import com.sampraneeth.tvmakeover.core.OmdbJson
import com.sampraneeth.tvmakeover.core.Picks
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
    private val linkMemory = HashMap<String, Map<String, List<StreamLink>>>()
    private val urls = CatalogUrls(tmdbKey, omdbKey)
    // "catalog2": titles saved before logos and languages were added are fetched again.
    private val dir = File(context.cacheDir, "catalog2").apply { mkdirs() }
    private val prefs = context.getSharedPreferences("catalog", Context.MODE_PRIVATE)
    private val lookups = Semaphore(4)
    private val detailsLock = Mutex()
    private val poolLock = Mutex()
    private var details: MutableMap<String, Pair<Long, Title>>? = null
    private val failed = HashMap<String, Long>()
    private val background = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var flushJob: Job? = null
    private var refreshing: Job? = null

    /** The TV's own country, for the Watch on row. TMDB calls the UK "GB". */
    val region: String = Locale.getDefault().country.uppercase().ifBlank { "US" }.let { if (it == "UK") "GB" else it }
    private val keepRegions = (Regions.shown + region).toSet()

    suspend fun homePicks(seed: Int = Random.nextInt()): HomePicks = withContext(Dispatchers.IO) {
        if (!hasKeys) return@withContext samples(Source.NoKeys)
        val cached = readTimed(poolFile)
        val pool = when {
            cached == null || cached.second.isEmpty() -> fetchPool()
            CacheRule.fresh(cached.first, now(), CacheRule.PICKS_MS) -> cached.second
            else -> {
                // Show the saved pool at once (Home ready fast) and refresh it for next time.
                refreshInBackground()
                cached.second
            }
        }
        val chosen = Picks.choose(pool, max = 13, seed = seed) // a new random set every start
        if (chosen.isEmpty()) samples(Source.Offline) else HomePicks(chosen.first(), chosen.drop(1), Source.Real)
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
        list.take(3)
    }

    suspend fun search(query: String): List<Title> = withContext(Dispatchers.IO) {
        if (!hasKeys) return@withContext SampleMovies.all.filter { it.name.contains(query, ignoreCase = true) }
        Http.text(urls.search(query))?.let { TmdbJson.results(it, Kind.Movie) }.orEmpty().distinctBy { it.key }.take(20)
    }

    /** Adds runtime, IMDb id, where to watch and the three scores. Cached for a few days. */
    suspend fun enrich(title: Title): Title = withContext(Dispatchers.IO) {
        if (!hasKeys || title.id < 0) return@withContext title
        cachedDetails(title.key)?.let { return@withContext it }
        if (recentlyFailed(title.key)) return@withContext title
        lookups.withPermit {
            val d = Http.text(urls.details(title.kind, title.id))?.let { TmdbJson.details(it, title.kind, keepRegions) }
            if (d == null) {
                markFailed(title.key)
                return@withContext title
            }
            val imdbId = d.imdbId
            val omdb = if (imdbId != null && takeOmdbBudget()) urls.omdb(imdbId)?.let { Http.text(it) }?.let { OmdbJson.parse(it) } else null
            val full = title.copy(
                runtime = d.runtime,
                imdbId = imdbId,
                offers = d.offers,
                spokenLanguages = d.spokenLanguages,
                scores = omdb?.scores ?: title.scores,
                imdbVotes = omdb?.imdbVotes ?: title.imdbVotes,
            )
            if (omdb != null) saveDetails(full) else markFailed(title.key)
            full
        }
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
            linkMemory[key]?.let { return@withContext it }
            val file = File(linkDir, key.replace(':', '-') + ".json")
            val saved = runCatching {
                if (!file.exists()) null else {
                    val text = file.readText()
                    text.substringBefore('\n').toLong() to text.substringAfter('\n')
                }
            }.getOrNull()
            if (saved != null && CacheRule.fresh(saved.first, now(), LINKS_MS)) {
                return@withContext StreamJson.parse(saved.second).also { linkMemory[key] = it }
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
            // Keep only what the launcher shows: the three countries and this TV's.
            val kept = parsed.filterKeys { it in keepRegions }
            writeAtomic(file, "${now()}\n" + StreamJson.encode(kept))
            linkMemory[key] = kept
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

    /**
     * Browse by genre: titles released in the last 12 months, sorted by IMDb
     * score (no 7.5 floor). A few from each of the owner's languages first, then
     * popular ones in any language: up to about 57 titles. The list is saved for
     * 12 hours and scores for 3 days, so a genre costs at most ~57 OMDb lookups
     * the first time and none when opened again the same day.
     */
    suspend fun genreTitles(genre: GenreEntry, onProgress: (done: Int, total: Int) -> Unit = { _, _ -> }): List<Title> =
        withContext(Dispatchers.IO) {
            if (!hasKeys) {
                return@withContext GenreBrowse.sort(SampleMovies.all.filter { t -> t.genres.any { it.equals(genre.name, true) } })
            }
            val file = File(dir, "genre-" + genre.name.lowercase(Locale.US).filter { it.isLetterOrDigit() } + ".json")
            readTimed(file)?.takeIf { it.second.isNotEmpty() && CacheRule.fresh(it.first, now(), GENRE_MS) }?.let {
                return@withContext GenreBrowse.sort(it.second)
            }
            val (from, to) = GenreBrowse.window(java.time.LocalDate.now())
            val kinds = listOfNotNull(genre.movieId?.let { Kind.Movie to it }, genre.seriesId?.let { Kind.Series to it })
            fun fetch(kind: Kind, id: Int, lang: String?): List<Title> =
                Http.text(urls.discoverRecent(kind, id, lang, from, to))?.let { TmdbJson.results(it, kind) }.orEmpty()
            coroutineScope {
                val perLanguage = CatalogUrls.languages.associateWith { lang ->
                    async { kinds.flatMap { (k, id) -> fetch(k, id, lang).take(if (k == Kind.Movie) 4 else 3) } }
                }.mapValues { it.value.await() }
                val anyLanguage = kinds.map { (k, id) -> async { fetch(k, id, null).take(8) } }.awaitAll().flatten()
                val candidates = GenreBrowse.mix(perLanguage, anyLanguage, perLanguageMax = 7, anyMax = 8)
                val done = java.util.concurrent.atomic.AtomicInteger(0)
                onProgress(0, candidates.size)
                val enriched = candidates.map { t ->
                    async { enrich(t).also { onProgress(done.incrementAndGet(), candidates.size) } }
                }.awaitAll()
                if (enriched.any { it.scores?.imdb != null }) writeTimed(file, enriched)
                GenreBrowse.sort(enriched)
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
        readTimed(poolFile)?.takeIf { CacheRule.fresh(it.first, now(), CacheRule.PICKS_MS) && it.second.isNotEmpty() }?.let { return it.second }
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
            if (Picks.choose(enriched, max = 13, seed = 0).size >= MIN_POOL_PICKS) writeTimed(poolFile, enriched)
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

    private suspend fun cachedDetails(key: String): Title? = detailsLock.withLock {
        val map = details ?: loadDetails().also { details = it }
        map[key]?.takeIf { CacheRule.fresh(it.first, now(), CacheRule.DETAILS_MS) }?.second
    }

    private suspend fun saveDetails(t: Title) {
        detailsLock.withLock {
            val map = details ?: loadDetails().also { details = it }
            map[t.key] = now() to t
            map.entries.removeAll { !CacheRule.fresh(it.value.first, now(), CacheRule.DETAILS_MS) }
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
        private const val OMDB_DAILY_LIMIT = 900
        private const val FAILED_MS = 12L * 60 * 60 * 1000
        private const val LINKS_MS = 7L * 24 * 60 * 60 * 1000
        private const val GENRE_MS = 12L * 60 * 60 * 1000
        /** Below the free plan's monthly requests, so the launcher never hits the limit. */
        private const val STREAMING_MONTHLY_LIMIT = 900

        @Volatile private var instance: CatalogRepository? = null

        fun get(context: Context): CatalogRepository =
            instance ?: synchronized(this) { instance ?: CatalogRepository(context.applicationContext).also { instance = it } }
    }
}

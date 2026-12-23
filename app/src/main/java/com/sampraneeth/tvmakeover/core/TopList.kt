package com.sampraneeth.tvmakeover.core

import java.text.NumberFormat
import java.util.Locale

/** Movies or series: each has its own list. */
enum class ListKind(val label: String, val kind: Kind, val plural: String) {
    Movies("Movies", Kind.Movie, "movies"),
    Series("Series", Kind.Series, "series"),
}

/** Which years a genre list covers. */
sealed class YearChoice {
    abstract val label: String

    object AllTime : YearChoice() {
        override val label = "All time"
    }

    object Last12 : YearChoice() {
        override val label = "Last 12 months"
    }

    data class Year(val year: Int) : YearChoice() {
        override val label get() = year.toString()
    }
}

/** A language filter: null code means all languages. Matches a title's original language (TMDB doesn't list dubs). */
data class LanguageChoice(val code: String?, val label: String)

/**
 * Where a genre's candidates come from on TMDB. [imdbWord] is IMDb's name for
 * the genre; when [borrowed] is true TMDB has no such genre for this kind, so
 * candidates come from nearby TMDB genres and only titles IMDb (through OMDb)
 * lists under [imdbWord] are kept.
 */
data class GenreSource(val tmdbIds: List<Int>, val imdbWord: String?, val borrowed: Boolean)

/** One TMDB discover call for candidates. */
data class CandidateQuery(val language: String?, val minTmdbVotes: Int, val page: Int, val take: Int)

/**
 * Top lists by genre, sorted by the real IMDb score from OMDb.
 *
 * TMDB can't sort by IMDb score, so candidates are gathered from TMDB (its
 * best-rated titles with a vote floor, plus the best in each of the owner's
 * languages), each is looked up on OMDb, and the list is sorted by IMDb score.
 * A title needs a minimum number of IMDb votes, so a handful of fans can't put
 * it at the top.
 */
object TopList {
    const val MAX = 50

    /** All time: at least this many IMDb votes. IMDb's own Top 250 uses 25,000; this keeps strong regional titles in. */
    const val ALL_TIME_MIN_VOTES = 10_000

    /** A single year: at least this many IMDb votes. */
    const val YEAR_MIN_VOTES = 1_000

    /** This year and last year: titles are newer and have fewer votes. */
    const val RECENT_YEAR_MIN_VOTES = 250

    const val OLDEST_YEAR = 1950

    /** All languages first, then the owner's seven. */
    val languages = listOf(
        LanguageChoice(null, "All languages"),
        LanguageChoice("en", "English"),
        LanguageChoice("te", "Telugu"),
        LanguageChoice("hi", "Hindi"),
        LanguageChoice("ml", "Malayalam"),
        LanguageChoice("ta", "Tamil"),
        LanguageChoice("kn", "Kannada"),
        LanguageChoice("es", "Spanish"),
    )

    /**
     * IMDb vote minimums by language: all time, a single year, this year and last
     * year. One language has far fewer IMDb voters than all of them together, so
     * 10,000 would leave a Kannada or Telugu list nearly empty.
     */
    private val votesByLanguage = mapOf(
        "en" to Triple(ALL_TIME_MIN_VOTES, YEAR_MIN_VOTES, RECENT_YEAR_MIN_VOTES),
        "hi" to Triple(5_000, 500, 150),
        "es" to Triple(5_000, 500, 150),
        "te" to Triple(2_500, 250, 100),
        "ta" to Triple(2_500, 250, 100),
        "ml" to Triple(2_500, 250, 100),
        "kn" to Triple(1_000, 100, 50),
    )

    fun minVotes(choice: YearChoice, currentYear: Int, language: String? = null): Int {
        val (all, year, recent) = language?.let { votesByLanguage[it] } ?: Triple(ALL_TIME_MIN_VOTES, YEAR_MIN_VOTES, RECENT_YEAR_MIN_VOTES)
        return when (choice) {
            YearChoice.AllTime -> all
            YearChoice.Last12 -> 0
            is YearChoice.Year -> if (choice.year >= currentYear - 1) recent else year
        }
    }

    /** By year's list: the last 12 months, then each year, newest first. */
    fun yearTabChoices(currentYear: Int): List<YearChoice> =
        listOf(YearChoice.Last12) + (currentYear downTo OLDEST_YEAR).map { YearChoice.Year(it) }

    /** All time first, then the last 12 months, then each year, newest first. */
    fun years(currentYear: Int): List<YearChoice> =
        listOf(YearChoice.AllTime, YearChoice.Last12) + (currentYear downTo OLDEST_YEAR).map { YearChoice.Year(it) }

    /** IMDb's spelling of a genre name. */
    fun imdbWord(g: GenreEntry): String = when (g.name) {
        "Sci-fi" -> "Sci-Fi"
        else -> g.name
    }

    /** TMDB genres that hold most of IMDb's titles in a genre TMDB lacks for series. */
    private val seriesStandIns = mapOf(
        "Thriller" to listOf(80, 9648, 18),
        "Horror" to listOf(9648, 10765, 18),
        "History" to listOf(18, 10768, 99),
        "Music" to listOf(99, 18, 35),
        "Romance" to listOf(18, 35),
    )

    /** TMDB series genres that cover two genres at once (for example "Action & Adventure"). */
    private val sharedSeriesGenres = setOf(10759, 10765, 10768)

    /** Null when neither TMDB nor IMDb has this genre for this kind (Kids and Reality movies). */
    fun source(g: GenreEntry, kind: Kind): GenreSource? = if (g == GenreBrowse.ALL) GenreSource(emptyList(), null, borrowed = false) else when (kind) {
        Kind.Movie -> g.movieId?.let { GenreSource(listOf(it), null, borrowed = false) }
        Kind.Series -> when {
            g.seriesId != null && g.seriesId in sharedSeriesGenres -> GenreSource(listOf(g.seriesId), imdbWord(g), borrowed = false)
            g.seriesId != null -> GenreSource(listOf(g.seriesId), null, borrowed = false)
            else -> seriesStandIns[g.name]?.let { GenreSource(it, imdbWord(g), borrowed = true) }
        }
    }

    /**
     * Does IMDb list this title under the genre? For a borrowed genre the title
     * must be listed; for a shared TMDB genre it's left in when IMDb's genres
     * aren't known yet.
     */
    fun matchesGenre(t: Title, source: GenreSource): Boolean {
        val word = source.imdbWord ?: return true
        if (t.imdbGenres.isEmpty()) return !source.borrowed
        return t.imdbGenres.any { it.equals(word, ignoreCase = true) }
    }

    /** TMDB calls for candidates. More pages for a borrowed genre, since many are dropped. */
    fun plan(choice: YearChoice, kind: Kind, borrowed: Boolean, language: String? = null): List<CandidateQuery> {
        val movie = kind == Kind.Movie
        if (language != null) {
            // One language: three pages of its best-rated titles (four for a borrowed genre).
            val pages = if (borrowed) 4 else 3
            val floor = when (choice) {
                YearChoice.AllTime -> if (movie) 50 else 15
                else -> 3
            }
            return (1..pages).map { CandidateQuery(language, floor, it, 20) }
        }
        val anyPages = when (choice) {
            YearChoice.AllTime -> if (borrowed) 4 else 2
            else -> if (borrowed) 3 else 2
        }
        val anyFloor = when (choice) {
            YearChoice.AllTime -> if (movie) 1_000 else 300
            else -> if (movie) 30 else 10
        }
        val langFloor = when (choice) {
            YearChoice.AllTime -> if (movie) 100 else 30
            else -> 3
        }
        val langTake = when {
            borrowed -> 10
            choice == YearChoice.AllTime -> if (movie) 8 else 6
            else -> 6
        }
        return (1..anyPages).map { CandidateQuery(null, anyFloor, it, 20) } +
            CatalogUrls.languages.map { CandidateQuery(it, langFloor, 1, langTake) }
    }

    /**
     * The list to show. All time and single years: only titles with a real IMDb
     * score and enough votes, best first (ties: more votes first), at most 50.
     * Last 12 months: every title, best score first, ones without a score last.
     */
    /** [alsoKeys]: titles with an audio track in [language] (from the saved audio list), kept though made in another language. */
    fun select(titles: List<Title>, choice: YearChoice, currentYear: Int, source: GenreSource, language: String? = null, alsoKeys: Set<String> = emptySet()): List<Title> {
        val inGenre = titles.distinctBy { it.key }
            .filter { matchesGenre(it, source) }
            .filter { language == null || it.language == language || it.key in alsoKeys }
        if (choice == YearChoice.Last12) return GenreBrowse.sort(inGenre).take(MAX)
        val floor = minVotes(choice, currentYear, language)
        return inGenre
            .filter { it.scores?.imdb != null && it.imdbVotes >= floor }
            .sortedWith(compareByDescending<Title> { it.scores?.imdb }.thenByDescending { it.imdbVotes })
            .take(MAX)
    }

    // ---- score lookups ----

    private const val DAY = 24L * 60 * 60 * 1000

    /** How long to wait before asking OMDb again about a title with no score. */
    fun retryAfterMs(outcome: ScoreOutcome): Long = when (outcome) {
        ScoreOutcome.Scored -> 3 * DAY
        ScoreOutcome.NotRatedYet -> DAY
        ScoreOutcome.NotOnImdb -> 3 * DAY
        ScoreOutcome.LookupFailed -> 15L * 60 * 1000
        ScoreOutcome.DailyLimit -> 0L
    }

    /** Scores of older titles barely move, so they're kept longer (and shared by every list). */
    fun scoreTtlMs(year: Int?, currentYear: Int): Long =
        if (year != null && year <= currentYear - 2) 30 * DAY else 3 * DAY

    /** The longest a score is kept, for clearing out old entries. */
    const val MAX_SCORE_TTL_MS = 30 * DAY

    /** Said in the strip when a title has no IMDb score. */
    fun scoreNote(outcome: ScoreOutcome?): String = when (outcome) {
        ScoreOutcome.NotRatedYet -> "No IMDb score yet: not enough votes on IMDb"
        ScoreOutcome.NotOnImdb -> "Not found on IMDb"
        ScoreOutcome.LookupFailed -> "IMDb score didn't load; trying again soon"
        ScoreOutcome.DailyLimit -> Wording.USED_UP
        else -> "No IMDb score yet"
    }

    fun votesText(votes: Int): String? =
        if (votes <= 0) null else NumberFormat.getIntegerInstance(Locale.US).format(votes) + if (votes == 1) " vote" else " votes"

    // ---- words on screen ----

    /** What's missing or borrowed for this genre and kind, or null. Short: it shares a line. */
    fun sourceNote(g: GenreEntry, kind: ListKind, source: GenreSource?): String? = when {
        source == null -> "${g.name} is only a ${if (kind == ListKind.Movies) "series" else "movie"} genre."
        source.borrowed -> "Uses IMDb's ${source.imdbWord} genre (TMDB has none for ${kind.plural})."
        else -> null
    }

    /** The line above the grid. */
    fun header(
        g: GenreEntry,
        kind: ListKind,
        choice: YearChoice,
        loading: Boolean,
        done: Int,
        total: Int,
        count: Int,
        hasKeys: Boolean,
        limitHit: Boolean,
        currentYear: Int,
        language: LanguageChoice? = null,
        online: Boolean = true,
    ): String {
        val what = listOfNotNull(language?.takeIf { it.code != null }?.label, g.name.takeIf { g != GenreBrowse.ALL }, kind.plural).joinToString(" ")
        val floor = NumberFormat.getIntegerInstance(Locale.US).format(minVotes(choice, currentYear, language?.code))
        val span = when (choice) {
            YearChoice.AllTime -> "all time"
            YearChoice.Last12 -> "last 12 months"
            is YearChoice.Year -> choice.year.toString()
        }
        val more = if (limitHit) " More tomorrow." else ""
        return when {
            loading && total == 0 -> "Finding $what, $span"
            loading -> "Getting IMDb scores, $done of $total"
            !hasKeys -> "Sample titles. Add your TMDB and OMDb keys for real ones."
            count == 0 && !online -> Wording.NO_INTERNET
            count == 0 && limitHit -> Wording.USED_UP
            choice == YearChoice.Last12 && count == 0 -> "No $what in the last 12 months yet.$more"
            choice == YearChoice.Last12 -> "$what, $span, best IMDb score first$more"
            count == 0 -> "No $what, $span, with $floor+ IMDb votes yet.$more"
            count >= MAX -> "Top $MAX $what, $span, by IMDb score"
            else -> "Only $count $what, $span, with $floor+ IMDb votes.$more"
        }
    }
}

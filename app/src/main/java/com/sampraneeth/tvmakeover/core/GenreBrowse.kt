package com.sampraneeth.tvmakeover.core

import java.time.LocalDate

/** One genre in the list, with TMDB's movie and series genre ids (either may be missing). */
data class GenreEntry(val name: String, val movieId: Int?, val seriesId: Int?)

/**
 * Browse by genre: the latest titles (released in the last 12 months, up to
 * today) sorted by their IMDb score. TMDB has separate movie and series genre
 * lists that don't match one to one, so they're merged here.
 */
object GenreBrowse {
    val all = listOf(
        GenreEntry("Action", 28, 10759),          // series: "Action & Adventure"
        GenreEntry("Adventure", 12, 10759),
        GenreEntry("Animation", 16, 16),
        GenreEntry("Comedy", 35, 35),
        GenreEntry("Crime", 80, 80),
        GenreEntry("Documentary", 99, 99),
        GenreEntry("Drama", 18, 18),
        GenreEntry("Family", 10751, 10751),
        GenreEntry("Fantasy", 14, 10765),         // series: "Sci-Fi & Fantasy"
        GenreEntry("History", 36, null),           // no series genre on TMDB
        GenreEntry("Horror", 27, null),            // no series genre on TMDB
        GenreEntry("Kids", null, 10762),           // series only
        GenreEntry("Music", 10402, null),          // no series genre on TMDB
        GenreEntry("Mystery", 9648, 9648),
        GenreEntry("Reality", null, 10764),        // series only
        GenreEntry("Romance", 10749, null),        // no series genre on TMDB
        GenreEntry("Sci-fi", 878, 10765),
        GenreEntry("Thriller", 53, null),          // no series genre on TMDB
        GenreEntry("War", 10752, 10768),           // series: "War & Politics"
        GenreEntry("Western", 37, 37),
    )

    fun byName(name: String) = all.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: ALL.takeIf { it.name.equals(name, true) }

    /** Every genre at once: top titles by IMDb score with no genre filter. */
    val ALL = GenreEntry("All genres", null, null)

    /** The genre list as shown: All genres first. */
    val listed = listOf(ALL) + all

    /** From one year before [today] to [today], so nothing unreleased shows. */
    /** What TMDB can't give for this genre, said plainly; null when it has both. */
    fun note(g: GenreEntry): String? = when {
        g.movieId == null -> "Series only: TMDB has no ${g.name} genre for movies."
        g.seriesId == null -> "Movies only: TMDB has no ${g.name} genre for series."
        else -> null
    }

    /** The line above the grid. Movie-only and series-only genres say so here. */
    fun header(g: GenreEntry, loading: Boolean, done: Int, total: Int, count: Int, hasKeys: Boolean): String {
        val name = when {
            g.movieId == null -> "${g.name} (series only)"
            g.seriesId == null -> "${g.name} (movies only)"
            else -> g.name
        }
        return when {
            loading && total == 0 -> "Finding ${g.name} titles from the last 12 months"
            loading -> "Getting IMDb scores, $done of $total"
            !hasKeys -> "Sample ${g.name} titles. Add your free TMDB and OMDb keys for real ones."
            count == 0 -> "No ${g.name} titles out in the last 12 months yet"
            else -> "$name: $count titles from the last 12 months, best IMDb score first"
        }
    }

    /**
     * Which grid row to show at the top when [focusedRow] has focus, so two full
     * rows always show: scroll up when focus goes above, down when it goes
     * below the second row.
     */
    fun topRow(focusedRow: Int, currentTop: Int): Int = when {
        focusedRow < currentTop -> focusedRow
        focusedRow > currentTop + 1 -> focusedRow - 1
        else -> currentTop
    }

    fun window(today: LocalDate): Pair<String, String> = today.minusYears(1).toString() to today.toString()

    /** Highest IMDb score first; titles without one go last, in the order they came. */
    fun sort(titles: List<Title>): List<Title> {
        val (scored, unscored) = titles.partition { it.scores?.imdb != null }
        return scored.sortedByDescending { it.scores?.imdb } + unscored
    }

    /**
     * The owner's languages first (a few from each, so English doesn't crowd
     * the rest out), then a few popular ones in any language. No duplicates.
     */
    fun mix(perLanguage: Map<String, List<Title>>, anyLanguage: List<Title>, perLanguageMax: Int, anyMax: Int): List<Title> {
        val seen = HashSet<String>()
        val out = ArrayList<Title>()
        fun addFrom(list: List<Title>, max: Int) {
            var added = 0
            for (t in list) {
                if (added == max) break
                if (seen.add(t.key)) { out += t; added++ }
            }
        }
        perLanguage.values.forEach { addFrom(it, perLanguageMax) }
        addFrom(anyLanguage, anyMax)
        return out
    }
}

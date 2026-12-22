package com.sampraneeth.tvmakeover.core

import java.net.URLEncoder

/**
 * Builds TMDB and OMDb addresses. Keys are the owner's own and come from the
 * build (local.properties), never from the repo. Never log these addresses.
 */
class CatalogUrls(private val tmdbKey: String, private val omdbKey: String) {
    fun discover(kind: Kind, language: String, page: Int): String {
        val path = if (kind == Kind.Movie) "movie" else "tv"
        val genres = (if (kind == Kind.Movie) Genres.movieIds else Genres.seriesIds).joinToString("|")
        return tmdb(
            "discover/$path",
            "with_genres" to genres,
            "with_original_language" to language,
            "vote_average.gte" to Ratings.MIN_IMDB.toString(),
            "vote_count.gte" to Ratings.MIN_VOTES.toString(),
            "sort_by" to "popularity.desc",
            "include_adult" to "false",
            "page" to page.coerceIn(1, 500).toString(),
        )
    }

    /** Titles in one genre released between [from] and [to] (yyyy-mm-dd), most popular first. No rating floor. */
    fun discoverRecent(kind: Kind, genreId: Int, language: String?, from: String, to: String): String =
        discoverRecent(kind, listOf(genreId), language, from, to)

    fun discoverRecent(kind: Kind, genreIds: List<Int>, language: String?, from: String, to: String): String {
        val path = if (kind == Kind.Movie) "movie" else "tv"
        val date = if (kind == Kind.Movie) "primary_release_date" else "first_air_date"
        val params = buildList {
            if (genreIds.isNotEmpty()) add("with_genres" to genreIds.joinToString("|"))
            if (language != null) add("with_original_language" to language)
            add("$date.gte" to from)
            add("$date.lte" to to)
            add("sort_by" to "popularity.desc")
            add("vote_count.gte" to "5")
            add("include_adult" to "false")
        }
        return tmdb("discover/$path", *params.toTypedArray())
    }

    /**
     * Candidates for a top list: highest TMDB rating first, with a TMDB vote
     * floor so one-vote 10s don't crowd the list. [year] null means all time.
     * Nothing released after [today].
     */
    fun discoverTop(kind: Kind, genreIds: List<Int>, language: String?, year: Int?, minVotes: Int, page: Int, today: String): String {
        val path = if (kind == Kind.Movie) "movie" else "tv"
        val date = if (kind == Kind.Movie) "primary_release_date" else "first_air_date"
        val yearKey = if (kind == Kind.Movie) "primary_release_year" else "first_air_date_year"
        val params = buildList {
            if (genreIds.isNotEmpty()) add("with_genres" to genreIds.joinToString("|"))
            if (language != null) add("with_original_language" to language)
            if (year != null) add(yearKey to year.toString())
            add("$date.lte" to today)
            add("sort_by" to "vote_average.desc")
            add("vote_count.gte" to minVotes.toString())
            add("include_adult" to "false")
            add("page" to page.coerceIn(1, 500).toString())
        }
        return tmdb("discover/$path", *params.toTypedArray())
    }

    /** OMDb lookup by name and year, for titles TMDB has no IMDb id for. */
    fun omdbByTitle(name: String, year: Int?, kind: Kind): String? {
        if (name.isBlank() || year == null) return null
        val type = if (kind == Kind.Movie) "movie" else "series"
        return "https://www.omdbapi.com/?t=${enc(name)}&y=$year&type=$type&apikey=${enc(omdbKey)}"
    }

    fun trending(): String = tmdb("trending/all/week")

    fun search(query: String): String = tmdb("search/multi", "query" to query, "include_adult" to "false")

    fun details(kind: Kind, id: Long): String =
        tmdb("${if (kind == Kind.Movie) "movie" else "tv"}/$id", "append_to_response" to "external_ids,watch/providers")

    fun omdb(imdbId: String): String? =
        if (isImdbId(imdbId)) "https://www.omdbapi.com/?i=$imdbId&apikey=${enc(omdbKey)}" else null

    private fun tmdb(path: String, vararg params: Pair<String, String>): String {
        val q = (listOf("api_key" to tmdbKey) + params).joinToString("&") { (k, v) -> "$k=${enc(v)}" }
        return "https://api.themoviedb.org/3/$path?$q"
    }

    companion object {
        /** Languages from the build plan, by TMDB's original-language code. */
        val languages = listOf("en", "te", "hi", "ml", "ta", "kn", "es")

        private val imdbPattern = Regex("^tt\\d{7,10}$")
        private val keyPattern = Regex("^[A-Za-z0-9._-]{6,400}$")

        fun isImdbId(id: String) = imdbPattern.matches(id)

        fun hasKeys(tmdb: String, omdb: String) = keyPattern.matches(tmdb) && keyPattern.matches(omdb)

        fun image(path: String?, width: Int): String? =
            if (path != null && path.startsWith("/") && !path.contains("..") && !path.contains("//")) "https://image.tmdb.org/t/p/w$width$path" else null

        fun imdbPage(imdbId: String?): String? = imdbId?.takeIf { isImdbId(it) }?.let { "https://www.imdb.com/title/$it/" }

        private fun enc(v: String) = URLEncoder.encode(v, "UTF-8")
    }
}

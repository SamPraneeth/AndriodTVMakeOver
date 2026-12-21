package com.sampraneeth.tvmakeover.core

import java.util.Locale

enum class Site(val label: String) { IMDb("IMDb"), RottenTomatoes("Rotten Tomatoes"), Metacritic("Metacritic") }

/** Critic scores. Null means the site has no score, and its badge is left out. */
data class Scores(val imdb: Double?, val rottenTomatoes: Int?, val metacritic: Int?)

enum class Place { Hero, Poster, PosterFocused, Row }

data class Badge(val site: Site, val value: String, val fraction: Float)

object Ratings {
    const val MIN_IMDB = 7.5
    const val MIN_VOTES = 200

    /** Scores sparingly: posters show IMDb, and Rotten Tomatoes joins only while focused. */
    fun badges(scores: Scores, place: Place): List<Badge> {
        val all = buildList {
            scores.imdb?.let { add(Badge(Site.IMDb, String.format(Locale.US, "%.1f", it), (it / 10).toFloat())) }
            scores.rottenTomatoes?.let { add(Badge(Site.RottenTomatoes, "$it%", it / 100f)) }
            scores.metacritic?.let { add(Badge(Site.Metacritic, "$it", it / 100f)) }
        }
        val allowed = when (place) {
            Place.Hero -> Site.entries.toSet()
            Place.PosterFocused -> setOf(Site.IMDb, Site.RottenTomatoes)
            Place.Poster, Place.Row -> setOf(Site.IMDb)
        }
        return all.filter { it.site in allowed }
    }

    /** The build plan's bar for a pick: IMDb 7.5 or higher with at least 200 votes. */
    fun qualifies(imdb: Double?, votes: Int): Boolean = imdb != null && imdb >= MIN_IMDB && votes >= MIN_VOTES
}

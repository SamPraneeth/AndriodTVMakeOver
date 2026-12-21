package com.sampraneeth.tvmakeover.core

import org.junit.Assert.assertEquals
import org.junit.Test

class RatingsTest {
    private val full = Scores(imdb = 8.4, rottenTomatoes = 94, metacritic = 82)

    @Test
    fun heroShowsEveryScoreThatExists() {
        assertEquals(listOf(Site.IMDb, Site.RottenTomatoes, Site.Metacritic), Ratings.badges(full, Place.Hero).map { it.site })
    }

    @Test
    fun posterShowsOnlyImdbUntilFocused() {
        assertEquals(listOf(Site.IMDb), Ratings.badges(full, Place.Poster).map { it.site })
        assertEquals(listOf(Site.IMDb, Site.RottenTomatoes), Ratings.badges(full, Place.PosterFocused).map { it.site })
    }

    @Test
    fun missingScoresAreLeftOut() {
        val noRt = Scores(imdb = 7.6, rottenTomatoes = null, metacritic = null)
        assertEquals(listOf(Site.IMDb), Ratings.badges(noRt, Place.Hero).map { it.site })
        assertEquals(listOf(Site.IMDb), Ratings.badges(noRt, Place.PosterFocused).map { it.site })
    }

    @Test
    fun formatsEachSiteItsOwnWay() {
        val b = Ratings.badges(full, Place.Hero).associate { it.site to it.value }
        assertEquals("8.4", b[Site.IMDb])
        assertEquals("94%", b[Site.RottenTomatoes])
        assertEquals("82", b[Site.Metacritic])
    }

    @Test
    fun picksNeedAtLeast7Point5And200Votes() {
        assertEquals(true, Ratings.qualifies(imdb = 7.5, votes = 200))
        assertEquals(false, Ratings.qualifies(imdb = 7.4, votes = 5000))
        assertEquals(false, Ratings.qualifies(imdb = 9.1, votes = 199))
        assertEquals(false, Ratings.qualifies(imdb = null, votes = 1000))
    }
}

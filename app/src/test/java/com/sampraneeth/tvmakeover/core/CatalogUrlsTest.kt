package com.sampraneeth.tvmakeover.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogUrlsTest {
    private val urls = CatalogUrls(tmdbKey = "TKEY", omdbKey = "OKEY")

    @Test
    fun discoverFollowsTheBuildPlanRules() {
        val u = urls.discover(Kind.Movie, language = "te", page = 2)
        assertTrue(u.startsWith("https://api.themoviedb.org/3/discover/movie?"))
        assertTrue(u.contains("api_key=TKEY"))
        assertTrue(u.contains("with_original_language=te"))
        assertTrue(u.contains("vote_average.gte=7.5"))
        assertTrue(u.contains("vote_count.gte=200"))
        assertTrue(u.contains("with_genres=53%7C9648%7C878%7C18%7C35%7C16"))
        assertTrue(u.contains("page=2"))
    }

    @Test
    fun seriesUseTheirOwnGenreIds() {
        val u = urls.discover(Kind.Series, language = "en", page = 1)
        assertTrue(u.startsWith("https://api.themoviedb.org/3/discover/tv?"))
        assertTrue(u.contains("with_genres=9648%7C10765%7C18%7C35%7C16%7C80"))
    }

    @Test
    fun searchEncodesTheQuery() {
        val u = urls.search("long tide & co")
        assertTrue(u.contains("/3/search/multi?"))
        assertTrue(u.contains("query=long+tide+%26+co"))
        assertTrue(u.contains("include_adult=false"))
    }

    @Test
    fun omdbLooksUpByImdbId() {
        assertEquals("https://www.omdbapi.com/?i=tt1234567&apikey=OKEY", urls.omdb("tt1234567"))
        assertNull(urls.omdb("tt12; drop"))
    }

    @Test
    fun imagesAndImdbPages() {
        assertEquals("https://image.tmdb.org/t/p/w342/p1.jpg", CatalogUrls.image("/p1.jpg", 342))
        assertNull(CatalogUrls.image(null, 342))
        assertNull(CatalogUrls.image("http://evil/x.jpg", 342))
        assertEquals("https://www.imdb.com/title/tt1234567/", CatalogUrls.imdbPage("tt1234567"))
        assertNull(CatalogUrls.imdbPage("nm123"))
    }

    @Test
    fun keysMustBothBeThere() {
        assertTrue(CatalogUrls.hasKeys("abc123", "def456"))
        assertFalse(CatalogUrls.hasKeys("", "def456"))
        assertFalse(CatalogUrls.hasKeys("abc 123", "def456"))
    }
}

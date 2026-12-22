package com.sampraneeth.tvmakeover.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class GenreBrowseTest {
    @Test
    fun mergedGenresCoverMoviesAndSeries() {
        val mystery = GenreBrowse.byName("Mystery")!!
        assertEquals(9648, mystery.movieId)
        assertEquals(9648, mystery.seriesId)
        val scifi = GenreBrowse.byName("Sci-fi")!!
        assertEquals(878, scifi.movieId)
        assertEquals(10765, scifi.seriesId) // TMDB's "Sci-Fi & Fantasy" for series
        assertNull("TMDB has no thriller genre for series", GenreBrowse.byName("Thriller")!!.seriesId)
        assertNull("Kids is series only", GenreBrowse.byName("Kids")!!.movieId)
        assertEquals(GenreBrowse.all.size, GenreBrowse.all.map { it.name }.toSet().size)
        assertTrue(GenreBrowse.all.all { it.movieId != null || it.seriesId != null })
    }

    @Test
    fun lastTwelveMonthsUpToToday() {
        val w = GenreBrowse.window(LocalDate.of(2026, 12, 22))
        assertEquals("2025-12-22", w.first)
        assertEquals("2026-12-22", w.second)
    }

    @Test
    fun recentDiscoverUsesReleaseDatesAndNoRatingFloor() {
        val urls = CatalogUrls("T", "O")
        val m = urls.discoverRecent(Kind.Movie, 9648, "te", "2025-12-22", "2026-12-22")
        assertTrue(m.contains("/discover/movie?"))
        assertTrue(m.contains("with_genres=9648"))
        assertTrue(m.contains("with_original_language=te"))
        assertTrue(m.contains("primary_release_date.gte=2025-12-22"))
        assertTrue(m.contains("primary_release_date.lte=2026-12-22"))
        assertTrue(!m.contains("vote_average.gte"))
        val s = urls.discoverRecent(Kind.Series, 9648, null, "2025-12-22", "2026-12-22")
        assertTrue(s.contains("/discover/tv?"))
        assertTrue(s.contains("first_air_date.gte=2025-12-22"))
        assertTrue(!s.contains("with_original_language"))
    }

    private fun t(id: Long, lang: String, imdb: Double?, kind: Kind = Kind.Movie) =
        Title(id, kind, "T$id", 2026, emptyList(), "", lang, null, null, scores = imdb?.let { Scores(it, null, null) })

    @Test
    fun sortedByImdbWithUnscoredLastInTheirOrder() {
        val out = GenreBrowse.sort(listOf(t(1, "en", null), t(2, "te", 6.1), t(3, "hi", 8.4), t(4, "en", null), t(5, "es", 7.0)))
        assertEquals(listOf(3L, 5L, 2L, 1L, 4L), out.map { it.id })
    }

    @Test
    fun ownLanguagesFirstThenOthersWithoutDuplicates() {
        val perLanguage = mapOf(
            "en" to (1L..10L).map { t(it, "en", null) },
            "te" to listOf(t(20, "te", null), t(21, "te", null)),
            "kn" to emptyList(),
        )
        val anyLanguage = listOf(t(1, "en", null), t(30, "ko", null), t(31, "ja", null))
        val picked = GenreBrowse.mix(perLanguage, anyLanguage, perLanguageMax = 3, anyMax = 2)
        assertEquals(listOf(1L, 2L, 3L, 20L, 21L, 30L, 31L), picked.map { it.id })
    }

    @Test
    fun aTitleLeftOutOfOneListCanStillComeFromAnother() {
        val perLanguage = mapOf("en" to (1L..5L).map { t(it, "en", null) })
        val picked = GenreBrowse.mix(perLanguage, listOf(t(5, "en", null)), perLanguageMax = 2, anyMax = 2)
        assertEquals(listOf(1L, 2L, 5L), picked.map { it.id })
    }

    @Test
    fun notesSayWhichSideTmdbLacks() {
        assertEquals("Movies only: TMDB has no Thriller genre for series.", GenreBrowse.note(GenreBrowse.byName("Thriller")!!))
        assertEquals("Series only: TMDB has no Kids genre for movies.", GenreBrowse.note(GenreBrowse.byName("Kids")!!))
        assertEquals(null, GenreBrowse.note(GenreBrowse.byName("Mystery")!!))
    }

    @Test
    fun headerLineForEachState() {
        val m = GenreBrowse.byName("Mystery")!!
        val th = GenreBrowse.byName("Thriller")!!
        assertEquals("Finding Mystery titles from the last 12 months", GenreBrowse.header(m, true, 0, 0, 0, true))
        assertEquals("Getting IMDb scores, 12 of 57", GenreBrowse.header(m, true, 12, 57, 0, true))
        assertEquals("Mystery: 57 titles from the last 12 months, best IMDb score first", GenreBrowse.header(m, false, 57, 57, 57, true))
        assertEquals("Thriller (movies only): 40 titles from the last 12 months, best IMDb score first", GenreBrowse.header(th, false, 40, 40, 40, true))
        assertEquals("No Mystery titles out in the last 12 months yet", GenreBrowse.header(m, false, 0, 0, 0, true))
    }
}

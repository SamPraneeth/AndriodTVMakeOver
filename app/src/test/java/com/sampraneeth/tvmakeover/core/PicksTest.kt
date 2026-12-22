package com.sampraneeth.tvmakeover.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PicksTest {
    private fun t(id: Long, lang: String, imdb: Double?, votes: Int, kind: Kind = Kind.Movie) = Title(
        id = id, kind = kind, name = "T$id", year = 2020, genres = listOf("Drama"), overview = "", language = lang,
        posterPath = null, backdropPath = null, imdbId = "tt000000$id", scores = Scores(imdb, null, null), imdbVotes = votes,
    )

    @Test
    fun keepsOnlyImdb7Point5WithEnoughVotesSortedTopFirst() {
        val out = Picks.choose(listOf(t(1, "en", 7.6, 500), t(2, "te", 8.9, 199), t(3, "hi", 8.2, 300), t(4, "es", 7.4, 9000), t(5, "ml", null, 900)), max = 10, seed = 1)
        assertEquals(listOf(3L, 1L), out.map { it.id })
    }

    @Test
    fun mixesLanguagesBeforeFillingUpWithOne() {
        val english = (1L..10L).map { t(it, "en", 9.0, 1000) }
        val others = listOf(t(20, "te", 7.8, 400), t(21, "ta", 7.7, 400), t(22, "kn", 7.6, 400))
        val out = Picks.choose(english + others, max = 6, seed = 3)
        assertEquals(6, out.size)
        assertTrue(out.map { it.language }.containsAll(listOf("te", "ta", "kn")))
        assertEquals(out.sortedByDescending { it.scores?.imdb }, out)
    }

    @Test
    fun dropsDuplicates() {
        val out = Picks.choose(listOf(t(1, "en", 8.0, 500), t(1, "en", 8.0, 500), t(2, "en", 8.1, 500, Kind.Series)), max = 10, seed = 1)
        assertEquals(2, out.size)
    }

    @Test
    fun sameDaySameChoice() {
        val pool = (1L..30L).map { t(it, listOf("en", "te", "hi").random(kotlin.random.Random(it)), 8.0 + it / 100.0, 900) }
        assertEquals(Picks.choose(pool, 8, seed = 42).map { it.id }, Picks.choose(pool, 8, seed = 42).map { it.id })
    }

    @Test
    fun refreshLeavesOutWhatIsShowingWhenThePoolHasEnough() {
        val pool = (1L..30L).map { t(it, "en", 8.0 + it / 100.0, 900) }
        val showing = Picks.choose(pool, 13, seed = 1).map { it.key }.toSet()
        val next = Picks.choose(pool, 13, seed = 2, exclude = showing)
        assertEquals(13, next.size)
        assertTrue(next.none { it.key in showing })
    }

    @Test
    fun refreshFillsFromWhatIsShowingOnlyWhenThePoolIsSmall() {
        val pool = (1L..15L).map { t(it, "en", 8.0 + it / 100.0, 900) }
        val showing = Picks.choose(pool, 13, seed = 1).map { it.key }.toSet()
        val next = Picks.choose(pool, 13, seed = 2, exclude = showing)
        assertEquals(13, next.size)
        assertTrue("new titles come first", next.first().key !in showing)
        assertEquals(2, next.count { it.key !in showing })
    }
}

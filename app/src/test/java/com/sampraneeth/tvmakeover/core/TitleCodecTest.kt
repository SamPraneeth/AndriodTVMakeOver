package com.sampraneeth.tvmakeover.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TitleCodecTest {
    @Test
    fun savesAndReadsBackEveryField() {
        val t = Title(
            id = 5, kind = Kind.Series, name = "Show", year = 2022, genres = listOf("Drama", "Mystery"), overview = "Plot.",
            language = "ml", posterPath = "/p.jpg", backdropPath = null, imdbId = "tt1234567", scores = Scores(8.2, null, 71),
            imdbVotes = 1234, runtime = "2 seasons",
            offers = mapOf("IN" to listOf(WatchOffer(122, "Hotstar", Offer.Included)), "US" to emptyList()),
        )
        assertEquals(listOf(t), TitleCodec.decode(TitleCodec.encode(listOf(t))))
    }

    @Test
    fun titleWithoutScoresStaysWithoutScores() {
        val t = Title(1, Kind.Movie, "M", null, emptyList(), "", "en", null, null)
        assertEquals(listOf(t), TitleCodec.decode(TitleCodec.encode(listOf(t))))
    }

    @Test
    fun garbageGivesNothing() {
        assertTrue(TitleCodec.decode("{oops").isEmpty())
    }
}

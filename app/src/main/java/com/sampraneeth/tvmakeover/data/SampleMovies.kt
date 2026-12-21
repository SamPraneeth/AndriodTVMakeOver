package com.sampraneeth.tvmakeover.data

import androidx.compose.ui.graphics.Color
import com.sampraneeth.tvmakeover.core.Kind
import com.sampraneeth.tvmakeover.core.Offer
import com.sampraneeth.tvmakeover.core.Scores
import com.sampraneeth.tvmakeover.core.Title
import com.sampraneeth.tvmakeover.core.WatchOffer

enum class ArtShape { Diamond, City, Leaf, Sun, Planet, Hills }

data class PosterArt(val top: Color, val bottom: Color, val shape: ArtShape, val accent: Color)

/**
 * Made-up titles, shown only until the owner adds the TMDB and OMDb keys (or if
 * TMDB can't be reached and nothing is saved). Ids are negative so they never
 * mix with real ones.
 */
object SampleMovies {
    private val netflix = WatchOffer(8, "Netflix", Offer.Included)
    private val prime = WatchOffer(9, "Prime Video", Offer.Rent)
    private val youtube = WatchOffer(192, "YouTube", Offer.Free)

    private fun t(id: Long, name: String, year: Int, genre: String, runtime: String, s: Scores, offer: WatchOffer, kind: Kind = Kind.Movie) = Title(
        id = -id, kind = kind, name = name, year = year, genres = listOf(genre), overview = "A sample title. Add your keys to see real movies and series.",
        language = "en", posterPath = null, backdropPath = null, scores = s, imdbVotes = 5000, runtime = runtime,
        offers = mapOf("US" to listOf(offer), "GB" to listOf(offer)),
    )

    val tonight = t(1, "The Long Tide", 2024, "Drama", "2h 11m", Scores(8.4, 94, 82), netflix)
    val forYou = listOf(
        t(2, "Paper Kites", 2023, "Drama", "1h 52m", Scores(7.9, 88, 74), netflix),
        t(3, "Night Shift", 2022, "Thriller", "1h 48m", Scores(8.1, 91, 79), prime),
        t(4, "Glasshouse", 2024, "Sci-fi", "3 seasons", Scores(7.6, null, 68), youtube, Kind.Series),
        t(5, "Salt & Ember", 2021, "Drama", "1h 57m", Scores(7.7, 83, 71), netflix),
        t(6, "Quiet Orbit", 2023, "Sci-fi", "2h 14m", Scores(8.0, 90, 77), prime),
        t(7, "Harbor Lights", 2024, "Drama", "2h 01m", Scores(8.3, 93, 80), netflix),
    ).sortedByDescending { it.scores?.imdb }
    val trending = listOf(
        t(8, "The Fifth Bell", 2023, "Mystery", "1h 49m", Scores(7.8, 86, 72), prime),
        t(9, "Low Season", 2022, "Comedy", "2 seasons", Scores(8.0, 89, 75), youtube, Kind.Series),
        t(10, "Northbound", 2021, "Thriller", "1h 55m", Scores(7.9, 85, 70), netflix),
    )
    val all = listOf(tonight) + forYou + trending

    private val arts = listOf(
        PosterArt(Color(0xFF223A5E), Color(0xFF0E1726), ArtShape.Sun, Color(0xFFF2D2A9)),
        PosterArt(Color(0xFFFF8A8A), Color(0xFFE0506E), ArtShape.Diamond, Color(0xFFFFE1D6)),
        PosterArt(Color(0xFF4B3C8C), Color(0xFF1A1533), ArtShape.City, Color(0xFFF7E3A1)),
        PosterArt(Color(0xFF7FD8BE), Color(0xFF1E7A62), ArtShape.Leaf, Color(0xFF1A6B55)),
        PosterArt(Color(0xFFFFB36B), Color(0xFF7A1E4A), ArtShape.Sun, Color(0xFFFFE6A0)),
        PosterArt(Color(0xFF8FB4FF), Color(0xFF3A4FB0), ArtShape.Planet, Color(0xFFF2F5FF)),
        PosterArt(Color(0xFF4A2C6B), Color(0xFF8A2E5E), ArtShape.Hills, Color(0xFFFFC2A8)),
    )

    /** Drawn art for a sample, or a placeholder for a real title with no poster. */
    fun art(title: Title): PosterArt = arts[((title.id % arts.size + arts.size) % arts.size).toInt()]
}

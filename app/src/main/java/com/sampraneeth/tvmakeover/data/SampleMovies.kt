package com.sampraneeth.tvmakeover.data

import androidx.compose.ui.graphics.Color
import com.sampraneeth.tvmakeover.core.Scores

/** Where a sample movie can be watched. Letters are placeholders, not the services' logos. */
enum class Service(val letter: String, val packageName: String, val chip: Color) {
    Netflix("N", "com.netflix.ninja", Color(0xFFF6D6E0)),
    Prime("P", "com.amazon.amazonvideo.livingroom", Color(0xFFD9E6FF)),
    YouTube("Y", "com.google.android.youtube.tv", Color(0xFFFFE0DC)),
}

enum class ArtShape { Diamond, City, Leaf, Sun, Planet, Hills }

data class PosterArt(val top: Color, val bottom: Color, val shape: ArtShape, val accent: Color)

data class Offer(val service: Service, val label: String)

data class SampleMovie(
    val title: String,
    val year: Int,
    val genre: String,
    val runtime: String,
    val scores: Scores,
    val votes: Int,
    val service: Service,
    val art: PosterArt,
)

/**
 * Sample movies until the OMDb and TMDB phase. Titles, scores and art are made up.
 * Numbers match the Glass design boards.
 */
object SampleMovies {
    val tonightsPick = SampleMovie(
        "The Long Tide", 2024, "Drama", "2h 11m", Scores(8.4, 94, 82), 41_200, Service.Netflix,
        PosterArt(Color(0xFF223A5E), Color(0xFF0E1726), ArtShape.Sun, Color(0xFFF2D2A9)),
    )
    val tonightsOffers = listOf(Offer(Service.Netflix, "Included"), Offer(Service.Prime, "Rent"))

    val forYou = listOf(
        SampleMovie("Paper Kites", 2023, "Drama", "1h 52m", Scores(7.9, 88, 74), 12_400, Service.Netflix,
            PosterArt(Color(0xFFFF8A8A), Color(0xFFE0506E), ArtShape.Diamond, Color(0xFFFFE1D6))),
        SampleMovie("Night Shift", 2022, "Thriller", "1h 48m", Scores(8.1, 91, 79), 30_900, Service.Prime,
            PosterArt(Color(0xFF4B3C8C), Color(0xFF1A1533), ArtShape.City, Color(0xFFF7E3A1))),
        SampleMovie("Glasshouse", 2024, "Sci-fi", "2h 03m", Scores(7.6, null, 68), 2_310, Service.YouTube,
            PosterArt(Color(0xFF7FD8BE), Color(0xFF1E7A62), ArtShape.Leaf, Color(0xFF1A6B55))),
        SampleMovie("Salt & Ember", 2021, "Drama", "1h 57m", Scores(7.7, 83, 71), 8_050, Service.Netflix,
            PosterArt(Color(0xFFFFB36B), Color(0xFF7A1E4A), ArtShape.Sun, Color(0xFFFFE6A0))),
        SampleMovie("Quiet Orbit", 2023, "Sci-fi", "2h 14m", Scores(8.0, 90, 77), 19_700, Service.Prime,
            PosterArt(Color(0xFF8FB4FF), Color(0xFF3A4FB0), ArtShape.Planet, Color(0xFFF2F5FF))),
        SampleMovie("Harbor Lights", 2024, "Drama", "2h 01m", Scores(8.3, 93, 80), 26_300, Service.Netflix,
            PosterArt(Color(0xFF4A2C6B), Color(0xFF8A2E5E), ArtShape.Hills, Color(0xFFFFC2A8))),
    )

    val trending = listOf(
        SampleMovie("Harbor Lights", 2024, "Drama", "2h 01m", Scores(8.3, 93, 80), 26_300, Service.Netflix,
            PosterArt(Color(0xFF8A4FA0), Color(0xFF5A2E6E), ArtShape.Hills, Color.White)),
        SampleMovie("The Fifth Bell", 2023, "Mystery", "1h 49m", Scores(7.8, 86, 72), 9_900, Service.Prime,
            PosterArt(Color(0xFF7FD8BE), Color(0xFF3A8F7C), ArtShape.Hills, Color.White)),
        SampleMovie("Low Season", 2022, "Comedy", "1h 41m", Scores(8.0, 89, 75), 14_100, Service.YouTube,
            PosterArt(Color(0xFFFFB08A), Color(0xFFFF8F7A), ArtShape.Hills, Color.White)),
    )
}

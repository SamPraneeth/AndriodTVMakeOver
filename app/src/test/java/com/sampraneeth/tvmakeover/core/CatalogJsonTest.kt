package com.sampraneeth.tvmakeover.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogJsonTest {
    private val discover = """
        {"page":1,"results":[
          {"id":11,"title":"Movie One","release_date":"2019-05-02","genre_ids":[18,53],"original_language":"te",
           "overview":"A story.","poster_path":"/p1.jpg","backdrop_path":"/b1.jpg","vote_average":8.1,"vote_count":900},
          {"id":12,"name":"Show Two","first_air_date":"2021-01-10","genre_ids":[35],"original_language":"en",
           "overview":"","poster_path":null,"vote_average":7.9,"vote_count":300,"media_type":"tv"},
          {"id":13,"name":"A Person","media_type":"person"}
        ]}
    """.trimIndent()

    @Test
    fun readsMoviesAndSeriesAndSkipsPeople() {
        val list = TmdbJson.results(discover, defaultKind = Kind.Movie)
        assertEquals(2, list.size)
        val m = list[0]
        assertEquals(Kind.Movie, m.kind)
        assertEquals("Movie One", m.name)
        assertEquals(2019, m.year)
        assertEquals(listOf("Drama", "Thriller"), m.genres)
        assertEquals("te", m.language)
        assertEquals("/p1.jpg", m.posterPath)
        val s = list[1]
        assertEquals(Kind.Series, s.kind)
        assertEquals(2021, s.year)
        assertEquals(listOf("Comedy"), s.genres)
        assertNull(s.posterPath)
    }

    @Test
    fun brokenJsonGivesAnEmptyList() {
        assertTrue(TmdbJson.results("not json", Kind.Movie).isEmpty())
    }

    @Test
    fun detailsAddRuntimeImdbIdAndWhereToWatch() {
        val json = """
            {"id":11,"runtime":131,"imdb_id":"tt1234567","genres":[{"id":18,"name":"Drama"}],
             "external_ids":{"imdb_id":"tt1234567"},
             "watch/providers":{"results":{
                "US":{"flatrate":[{"provider_id":8,"provider_name":"Netflix"}],
                      "rent":[{"provider_id":10,"provider_name":"Amazon Video"}],
                      "buy":[{"provider_id":10,"provider_name":"Amazon Video"}]},
                "IN":{"flatrate":[{"provider_id":122,"provider_name":"Hotstar"}]},
                "FR":{"flatrate":[{"provider_id":8,"provider_name":"Netflix"}]}}}}
        """.trimIndent()
        val d = TmdbJson.details(json, Kind.Movie)
        assertEquals("2h 11m", d.runtime)
        assertEquals("tt1234567", d.imdbId)
        val us = d.offers.getValue("US")
        assertEquals(listOf(8 to Offer.Included, 10 to Offer.Rent), us.map { it.providerId to it.offer })
        assertEquals("Netflix", us[0].providerName)
        assertEquals(listOf("Hotstar"), d.offers.getValue("IN").map { it.providerName })
        assertEquals("other countries are kept for the TV's own region", setOf("US", "IN", "FR"), d.offers.keys)
    }

    @Test
    fun whereToWatchListsTheFiveCountriesAndHidesEmptyOnes() {
        val offers = mapOf(
            "US" to listOf(WatchOffer(8, "Netflix", Offer.Included)),
            "GB" to emptyList(),
        )
        val rows = Regions.rows(offers)
        assertEquals(listOf("US"), rows.map { it.code })
        assertEquals("United States", rows[0].name)
        assertEquals(listOf("IN", "US", "GB", "AU", "NZ"), Regions.shown)
    }

    @Test
    fun seriesDetailsShowSeasonsAndUseExternalIds() {
        val json = """{"id":12,"number_of_seasons":3,"external_ids":{"imdb_id":"tt7654321"}}"""
        val d = TmdbJson.details(json, Kind.Series)
        assertEquals("3 seasons", d.runtime)
        assertEquals("tt7654321", d.imdbId)
        assertTrue(d.offers.isEmpty())
    }

    @Test
    fun omdbScoresAndVotes() {
        val json = """
            {"Response":"True","imdbRating":"8.4","imdbVotes":"41,200","Metascore":"82",
             "Ratings":[{"Source":"Internet Movie Database","Value":"8.4/10"},{"Source":"Rotten Tomatoes","Value":"94%"}]}
        """.trimIndent()
        val o = OmdbJson.parse(json)!!
        assertEquals(Scores(8.4, 94, 82), o.scores)
        assertEquals(41_200, o.imdbVotes)
    }

    @Test
    fun omdbMissingScoresAreNull() {
        val o = OmdbJson.parse("""{"Response":"True","imdbRating":"N/A","imdbVotes":"N/A","Metascore":"N/A","Ratings":[]}""")!!
        assertEquals(Scores(null, null, null), o.scores)
        assertEquals(0, o.imdbVotes)
    }

    @Test
    fun omdbErrorIsNull() {
        assertNull(OmdbJson.parse("""{"Response":"False","Error":"Invalid API key!"}"""))
        assertNull(OmdbJson.parse("<html>"))
    }
}

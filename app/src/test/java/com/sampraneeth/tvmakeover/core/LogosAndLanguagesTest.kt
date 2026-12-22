package com.sampraneeth.tvmakeover.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LogosAndLanguagesTest {
    private val json = """
        {"id":238,"runtime":175,"imdb_id":"tt0068646","original_language":"en",
         "spoken_languages":[{"iso_639_1":"en","english_name":"English","name":"English"},
                             {"iso_639_1":"it","english_name":"Italian","name":"Italiano"},
                             {"iso_639_1":"la","english_name":"Latin","name":"Latin"}],
         "watch/providers":{"results":{"US":{"flatrate":[{"provider_id":1899,"provider_name":"Max","logo_path":"/max.jpg"}],
                                              "rent":[{"provider_id":2,"provider_name":"Apple TV","logo_path":null}]}}}}
    """.trimIndent()

    @Test
    fun providerLogosComeFromTmdb() {
        val us = TmdbJson.details(json, Kind.Movie).offers.getValue("US")
        assertEquals("/max.jpg", us[0].logoPath)
        assertNull(us[1].logoPath)
    }

    @Test
    fun spokenLanguagesInEnglish() {
        assertEquals(listOf("English", "Italian", "Latin"), TmdbJson.details(json, Kind.Movie).spokenLanguages)
    }

    @Test
    fun languageNamesFromCodes() {
        assertEquals("Telugu", Languages.name("te"))
        assertEquals("Hindi", Languages.name("hi"))
        assertEquals("Spanish", Languages.name("es"))
        assertNull(Languages.name(""))
        assertNull(Languages.name("xx"))
    }

    @Test
    fun languageLineIsHonest() {
        val t = Title(1, Kind.Movie, "M", 1972, emptyList(), "", "en", null, null, spokenLanguages = listOf("English", "Italian", "Latin"))
        assertEquals("Original language: English", Languages.originalLine(t))
        assertEquals("Spoken in it: English, Italian, Latin", Languages.spokenLine(t))
        val bare = t.copy(language = "", spokenLanguages = emptyList())
        assertNull(Languages.originalLine(bare))
        assertNull(Languages.spokenLine(bare))
    }

    @Test
    fun logosAndLanguagesSurviveTheCache() {
        val t = Title(
            1, Kind.Movie, "M", 1972, emptyList(), "", "en", null, null,
            spokenLanguages = listOf("English", "Italian"),
            offers = mapOf("US" to listOf(WatchOffer(1899, "Max", Offer.Included, "/max.jpg"))),
        )
        assertEquals(listOf(t), TitleCodec.decode(TitleCodec.encode(listOf(t))))
    }

    @Test
    fun flagsForTheFiveCountries() {
        assertEquals(listOf("IN", "US", "GB", "AU", "NZ"), Regions.shown)
        assertEquals("United Kingdom", Regions.rows(mapOf("GB" to listOf(WatchOffer(8, "Netflix", Offer.Included)))).single().name)
    }
}

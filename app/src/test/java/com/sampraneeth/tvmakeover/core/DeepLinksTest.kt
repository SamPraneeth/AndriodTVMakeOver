package com.sampraneeth.tvmakeover.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeepLinksTest {
    private val json = """
        {"title":"The Godfather","tmdbId":"movie/238","streamingOptions":{
          "us":[{"service":{"id":"netflix","name":"Netflix"},"type":"subscription",
                 "link":"https://www.netflix.com/title/60011152/","videoLink":"https://www.netflix.com/watch/60011152",
                 "audios":[{"language":"eng"},{"language":"ita"}],
                 "subtitles":[{"closedCaptions":true,"locale":{"language":"eng"}},{"closedCaptions":false,"locale":{"language":"spa","region":"MEX"}}]},
                {"service":{"id":"prime","name":"Prime Video"},"type":"rent","link":"https://www.amazon.com/gp/video/detail/B0XYZ"}],
          "in":[{"service":{"id":"hotstar","name":"JioHotstar"},"type":"subscription","link":"https://www.hotstar.com/in/movies/x/123","audios":[{"language":"hin"},{"language":"tel"}]}],
          "gb":[{"service":{"id":"netflix","name":"Netflix"},"type":"subscription","link":"javascript:alert(1)"}]
        }}
    """.trimIndent()

    @Test
    fun readsLinksByCountry() {
        val links = StreamJson.parse(json)
        assertEquals(setOf("US", "IN"), links.keys) // the UK link isn't https, so it's dropped
        val nf = links.getValue("US")[0]
        assertEquals("netflix", nf.serviceId)
        assertEquals("https://www.netflix.com/title/60011152/", nf.link)
        assertEquals(listOf("English", "Italian"), nf.audios)
        assertEquals(listOf("English", "Spanish"), nf.subtitles)
    }

    @Test
    fun savedCopyReadsBackTheSame() {
        val links = StreamJson.parse(json)
        assertEquals(links, StreamJson.parse(StreamJson.encode(links)))
    }

    @Test
    fun brokenAnswerGivesNothing() {
        assertTrue(StreamJson.parse("nope").isEmpty())
        assertTrue(StreamJson.parse("""{"message":"Unauthorized"}""").isEmpty())
    }

    @Test
    fun findsTheLinkForTheServicePressed() {
        val links = StreamJson.parse(json)
        assertEquals("https://www.netflix.com/title/60011152/", DeepLinks.find(links, "US", WatchOffer(8, "Netflix", Offer.Included))?.link)
        assertEquals("https://www.amazon.com/gp/video/detail/B0XYZ", DeepLinks.find(links, "US", WatchOffer(10, "Amazon Video", Offer.Rent))?.link)
        assertEquals("https://www.hotstar.com/in/movies/x/123", DeepLinks.find(links, "IN", WatchOffer(2336, "JioHotstar", Offer.Included))?.link)
        assertNull(DeepLinks.find(links, "US", WatchOffer(337, "Disney Plus", Offer.Included)))
        assertNull(DeepLinks.find(links, "GB", WatchOffer(8, "Netflix", Offer.Included)))
    }

    @Test
    fun matchesByNameWhenTheIdIsUnknown() {
        val links = StreamJson.parse(json)
        assertEquals("prime", DeepLinks.find(links, "US", WatchOffer(99_999, "Prime Video", Offer.Rent))?.serviceId)
    }

    @Test
    fun languagesFromThreeLetterCodes() {
        assertEquals("Hindi", LanguageCodes.name("hin"))
        assertEquals("Telugu", LanguageCodes.name("tel"))
        assertEquals("French", LanguageCodes.name("fre"))
        assertEquals("German", LanguageCodes.name("ger"))
        assertEquals("English", LanguageCodes.name("en"))
        assertNull(LanguageCodes.name("zzz"))
    }

    @Test
    fun audioAndSubtitleLine() {
        val nf = StreamJson.parse(json).getValue("US")[0]
        assertEquals("Audio on Netflix: English, Italian   ·   Subtitles: English, Spanish", DeepLinks.languageLine(nf))
        val bare = nf.copy(audios = emptyList(), subtitles = emptyList())
        assertNull(DeepLinks.languageLine(bare))
    }

    @Test
    fun monthlyCap() {
        assertEquals(MonthlyBudget.Result(true, 1), MonthlyBudget.take(storedMonth = "202611", used = 899, month = "202612", cap = 900))
        assertEquals(MonthlyBudget.Result(true, 900), MonthlyBudget.take("202612", 899, "202612", 900))
        assertEquals(MonthlyBudget.Result(false, 900), MonthlyBudget.take("202612", 900, "202612", 900))
    }

    @Test
    fun showUrlUsesTheTmdbId() {
        assertEquals("https://api.movieofthenight.com/v4/shows/movie/238?series_granularity=show&output_language=en", StreamJson.showUrl(Kind.Movie, 238))
        assertEquals("https://api.movieofthenight.com/v4/shows/tv/1396?series_granularity=show&output_language=en", StreamJson.showUrl(Kind.Series, 1396))
        assertFalse(StreamJson.showUrl(Kind.Movie, 1).contains("key"))
    }
}

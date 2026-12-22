package com.sampraneeth.tvmakeover.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The saved audio list. Every API answer here is made up, in the shape the
 * Streaming Availability API documents (no key, so no live answers were seen).
 */
class AudioIndexTest {
    private fun option(service: String, name: String, link: String, vararg audios: String) =
        """{"service":{"id":"$service","name":"$name"},"type":"subscription","link":"$link","audios":[${audios.joinToString(",") { "{\"language\":\"$it\"}" }}],"subtitles":[{"locale":{"language":"eng"}}]}"""

    private fun show(tmdb: String, title: String, year: Int, genres: String, country: String, vararg options: String) =
        """{"itemType":"show","showType":"movie","id":"x","imdbId":"tt0","tmdbId":"$tmdb","title":"$title","releaseYear":$year,
           "genres":[$genres],"streamingOptions":{"$country":[${options.joinToString(",")}]}}"""

    // Made-up: Aavesham in the US with two Prime Video entries, the original and a Telugu dub.
    private val aavesham = show("movie/9001", "Aavesham", 2024, """{"id":"action","name":"Action"},{"id":"comedy","name":"Comedy"}""", "us",
        option("prime", "Prime Video", "https://www.primevideo.com/detail/AAV-MAL", "mal"),
        option("prime", "Prime Video", "https://www.primevideo.com/detail/AAV-TEL", "tel"))

    // Made-up: K.G.F: Chapter 2 with one Prime entry per language.
    private val kgf2 = show("movie/9002", "K.G.F: Chapter 2", 2022, """{"id":"action","name":"Action"}""", "us",
        option("prime", "Prime Video", "https://www.primevideo.com/detail/KGF-KAN", "kan"),
        option("prime", "Prime Video", "https://www.primevideo.com/detail/KGF-HIN", "hin"),
        option("prime", "Prime Video", "https://www.primevideo.com/detail/KGF-TEL", "tel"),
        option("prime", "Prime Video", "https://www.primevideo.com/detail/KGF-TAM", "tam"))

    private val noAudio = """{"tmdbId":"movie/9003","title":"Quiet","releaseYear":2020,"streamingOptions":{"us":[{"service":{"id":"netflix","name":"Netflix"},"type":"subscription","link":"https://www.netflix.com/title/1"}]}}"""

    private fun page(vararg shows: String, more: Boolean = true) = """{"shows":[${shows.joinToString(",")}],"hasMore":$more,"nextCursor":"${if (more) "c2" else ""}"}"""

    private val usMl = AudioSlot("us", "ml", Kind.Movie)

    @Test fun usMalayalamAndTamilMoviesComeFirst() {
        var s = AudioIndex.empty("202612")
        val order = (1..4).map {
            val slot = AudioIndex.next(s)!!
            s = AudioIndex.merge(s, slot, AudioPage(emptyList(), true, "c"), 0)
            "${slot.country}-${slot.language}-${slot.kind}"
        }
        assertEquals(listOf("us-ml-Movie", "us-ta-Movie", "us-ml-Movie", "us-ta-Movie"), order)
        assertEquals(16, AudioIndex.freshSlots().size)
        assertEquals(240, AudioIndex.totalPages)
        assertTrue(AudioIndex.searchUrl(usMl).contains("country=us&show_type=movie"))
        assertTrue(AudioIndex.searchUrl(usMl).contains("show_original_language=ml"))
    }

    @Test fun twoPrimeEntriesInOneCountryAreCombined() {
        val p = AudioIndex.parsePage(page(aavesham, noAudio), usMl, "202612")!!
        assertEquals(1, p.entries.size) // the title with no audio listed is skipped
        val e = p.entries.single()
        assertEquals(listOf(AudioService("Prime Video", "US", listOf("Malayalam", "Telugu"))), e.services)
        assertEquals(listOf("action", "comedy"), e.genres)
        val s = AudioIndex.merge(AudioIndex.empty("202612"), usMl, p, 5)
        assertEquals(listOf("Aavesham"), AudioIndex.withAudio(s, "Telugu", Kind.Movie).map { it.title })
        assertEquals("Telugu audio: Prime Video (US, no VPN)", AudioIndex.mark(e, "Telugu", "US") { it })
        assertNull(AudioIndex.mark(e, "Hindi", "US") { it })
        assertEquals("c2", s.slots.first { it.same(usMl) }.cursor)
    }

    @Test fun kgfHasEveryLanguageFromItsSeparateEntries() {
        val e = AudioIndex.parsePage(page(kgf2), AudioSlot("us", "kn", Kind.Movie), "202612")!!.entries.single()
        assertEquals(listOf("Kannada", "Hindi", "Telugu", "Tamil"), e.services.single().audios)
    }

    @Test fun pressingPrimeOpensTheTeluguEntry() {
        val links = StreamJson.parse(aavesham)
        val offer = WatchOffer(9, "Amazon Prime Video", Offer.Included)
        assertEquals("https://www.primevideo.com/detail/AAV-TEL", DeepLinks.find(links, "US", offer, "Telugu")!!.link)
        assertEquals("https://www.primevideo.com/detail/AAV-MAL", DeepLinks.find(links, "US", offer, "Hindi")!!.link)
        assertEquals("https://www.primevideo.com/detail/AAV-MAL", DeepLinks.find(links, "US", offer)!!.link)
        val log = DeepLinks.logLine(links)
        assertTrue(log, log.contains("US prime[subscription] audios=Malayalam") && log.contains("US prime[subscription] audios=Telugu"))
        assertEquals("Telugu audio: Prime Video (US)", DeepLinks.audioLines(links, "Telugu", listOf("US")) { it }.first())
    }

    @Test fun searchOfferOnlyWhenNoServiceHasTheLanguage() {
        val one = StreamJson.parse(show("movie/1", "X", 2024, "", "us", option("prime", "Prime Video", "https://www.primevideo.com/detail/A", "mal")))
        assertTrue(DeepLinks.needsSearch(one, "Telugu", "Malayalam"))
        assertFalse(DeepLinks.needsSearch(StreamJson.parse(aavesham), "Telugu", "Malayalam"))
        assertFalse(DeepLinks.needsSearch(one, "Telugu", "Telugu"))
        assertTrue(DeepLinks.needsSearch(emptyMap(), "Telugu", "Malayalam"))
    }

    @Test fun usAndIndiaAnswersForOneTitleAreKept() {
        val inPage = AudioIndex.parsePage(page(aavesham.replace("\"us\":", "\"in\":")), AudioSlot("in", "ml", Kind.Movie), "202612")!!
        var s = AudioIndex.merge(AudioIndex.empty("202612"), usMl, AudioIndex.parsePage(page(aavesham), usMl, "202612")!!, 1)
        s = AudioIndex.merge(s, AudioSlot("in", "ml", Kind.Movie), inPage, 2)
        assertEquals(setOf("US", "IN"), s.entries.values.single().services.map { it.country }.toSet())
        assertEquals("Telugu audio: Prime Video (US, no VPN), Prime Video (India)",
            AudioIndex.mark(s.entries.values.single(), "Telugu", "US") { if (it == "IN") "India" else it })
    }

    @Test fun lastPageEndsTheSlot() {
        val p = AudioIndex.parsePage(page(kgf2, more = false), usMl, "202612")!!
        val s = AudioIndex.merge(AudioIndex.empty("202612"), usMl, p, 1)
        assertFalse(s.slots.first { it.same(usMl) }.hasMore)
        assertEquals(AudioIndex.PAGES_PER_SLOT, AudioIndex.pagesDone(s))
        assertTrue(AudioIndex.next(s)!!.let { !it.same(usMl) })
    }

    @Test fun thirdRefusalPausesTheMonthAndANewMonthStartsAgain() {
        var s = AudioIndex.empty("202612")
        s = AudioIndex.refused(AudioIndex.refused(s))
        assertNull(s.pausedMonth)
        s = AudioIndex.refused(s)
        assertEquals("202612", s.pausedMonth)
        assertTrue(AudioIndex.progress(s, "Telugu") { "t" }.contains("Paused until next month"))
        val withEntry = AudioIndex.merge(s, usMl, AudioIndex.parsePage(page(aavesham), usMl, "202612")!!, 3)
        val jan = AudioIndex.forMonth(withEntry, "202701", "202612")
        assertNull(jan.pausedMonth)
        assertEquals(0, jan.refusals)
        assertEquals(0, AudioIndex.pagesDone(jan))
        assertEquals(1, jan.entries.size) // kept from last month
        assertEquals(0, AudioIndex.forMonth(jan, "202703", "202702").entries.size) // not seen for two months
    }

    @Test fun savedCopyReadsBack() {
        val s = AudioIndex.merge(AudioIndex.empty("202612"), usMl, AudioIndex.parsePage(page(aavesham), usMl, "202612")!!, 42)
        val back = AudioIndex.decode(AudioIndex.encode(s), "202612")
        assertEquals(s.entries, back.entries)
        assertEquals(s.slots, back.slots)
        assertEquals(42L, back.updatedAt)
        assertEquals(AudioIndex.empty("202612"), AudioIndex.decode("not json", "202612"))
        assertEquals(AudioIndex.empty("202612"), AudioIndex.decode(null, "202612"))
    }

    @Test fun genreAndYearFilters() {
        val e = AudioIndex.parsePage(page(aavesham), usMl, "202612")!!.entries.single()
        assertTrue(AudioIndex.inGenre(e, GenreBrowse.byName("Comedy")!!))
        assertFalse(AudioIndex.inGenre(e, GenreBrowse.byName("Sci-fi")!!))
        assertTrue(AudioIndex.inGenre(e, GenreBrowse.ALL))
        assertTrue(AudioIndex.inGenre(e.copy(genres = listOf("scifi")), GenreBrowse.byName("Sci-fi")!!))
        assertTrue(AudioIndex.inYears(e, YearChoice.Last12, 2025))
        assertFalse(AudioIndex.inYears(e, YearChoice.Last12, 2026))
        assertTrue(AudioIndex.inYears(e, YearChoice.Year(2024), 2026))
        assertTrue(AudioIndex.inYears(e, YearChoice.AllTime, 2026))
    }

    @Test fun selectKeepsDubbedTitlesWithALanguageChosen() {
        val made = Title(1, Kind.Movie, "Made in Telugu", 2024, listOf("Action"), "", "te", null, null)
        val dub = Title(9001, Kind.Movie, "Aavesham", 2024, listOf("Action"), "", "ml", null, null)
        val other = Title(5, Kind.Movie, "Other", 2024, listOf("Action"), "", "ml", null, null)
        val src = TopList.source(GenreBrowse.ALL, Kind.Movie)!!
        val kept = TopList.select(listOf(made, dub, other), YearChoice.Last12, 2025, src, "te", setOf(dub.key)).map { it.name }
        assertEquals(setOf("Made in Telugu", "Aavesham"), kept.toSet())
    }
}

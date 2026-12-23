package com.sampraneeth.tvmakeover.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Round9Test {
    private val installed = (1..15).map { "app$it" }

    @Test
    fun homeAppsStartAsBeforeAndKeepTheEditedOrder() {
        assertEquals(installed.take(12), HomeApps.shown(installed, null))
        val saved = listOf("app3", "app1", "gone")
        assertEquals(listOf("app3", "app1"), HomeApps.shown(installed, saved))
        val edit = HomeApps.editList(installed, saved)
        assertEquals("app3" to true, edit[0])
        assertEquals("app2" to false, edit[2])
        assertEquals(installed.size, edit.size)
    }

    @Test
    fun homeAppsToggleAndMove() {
        var saved = HomeApps.toggle(installed, null, "app14")
        assertEquals(13, saved.size)
        assertEquals("app14", saved.last())
        saved = HomeApps.toggle(installed, saved, "app1")
        assertFalse("app1" in saved)
        saved = HomeApps.move(installed, saved, "app14", -1)
        assertEquals("app14", saved[saved.size - 2])
        assertEquals(saved, HomeApps.move(installed, saved, "app15", 1))
        assertEquals(listOf("a", "b"), HomeApps.decode(HomeApps.encode(listOf("a", "b"))))
        assertNull(HomeApps.decode(null))
    }

    @Test
    fun watchNextNewestFirstOncePerTitle() {
        val items = listOf(
            WatchNextItem("Show A", "com.netflix.ninja", null, null, 100),
            WatchNextItem("show a", "com.netflix.ninja", null, null, 300),
            WatchNextItem("Film B", "com.amazon.amazonvideo.livingroom", "https://x/b.jpg", null, 200, 30, 60),
            WatchNextItem(" ", "x", null, null, 999),
        )
        val out = WatchNextRows.order(items, now = 1_000)
        assertEquals(listOf("show a", "Film B"), out.map { it.title })
        assertEquals(0.5f, out[1].progress)
        assertNull(out[0].progress)
        assertEquals(WatchNextRows.PictureSource.Https, WatchNextRows.pictureSource("https://x/b.jpg"))
        assertEquals(WatchNextRows.PictureSource.Content, WatchNextRows.pictureSource("content://tv/1"))
    }

    @Test
    fun vpnLine() {
        assertEquals("IN", VpnCountry.parse("""{"ip":"1.2.3.4","country":"IN"}"""))
        assertNull(VpnCountry.parse("""{"country":"India"}"""))
        assertNull(VpnCountry.parse("oops"))
        assertNull(VpnCountry.parse(null))
        assertEquals("VPN off", VpnCountry.line(false, "IN"))
        assertEquals("VPN on", VpnCountry.line(true, null))
        assertEquals("VPN on, India", VpnCountry.line(true, "IN"))
        assertEquals("VPN on, UK", VpnCountry.line(true, "GB"))
        assertTrue(VpnCountry.URL.startsWith("https://"))
    }

    @Test
    fun theVpnCountryComesFirstInWhereToWatch() {
        val o = WatchOffer(8, "Netflix", Offer.Included)
        val offers = mapOf("IN" to listOf(o), "US" to listOf(o), "GB" to listOf(o))
        assertEquals(listOf("GB", "IN", "US"), Regions.rows(offers, first = "GB").map { it.code })
        assertEquals(listOf("IN", "US", "GB"), Regions.rows(offers, first = "FR").map { it.code })
    }

    @Test
    fun voteMinimumsByLanguage() {
        assertEquals(10_000, TopList.minVotes(YearChoice.AllTime, 2026, null))
        assertEquals(10_000, TopList.minVotes(YearChoice.AllTime, 2026, "en"))
        assertEquals(5_000, TopList.minVotes(YearChoice.AllTime, 2026, "hi"))
        assertEquals(2_500, TopList.minVotes(YearChoice.AllTime, 2026, "te"))
        assertEquals(1_000, TopList.minVotes(YearChoice.AllTime, 2026, "kn"))
        assertEquals(250, TopList.minVotes(YearChoice.Year(2019), 2026, "te"))
        assertEquals(100, TopList.minVotes(YearChoice.Year(2026), 2026, "te"))
        assertEquals(0, TopList.minVotes(YearChoice.Last12, 2026, "te"))
    }

    @Test
    fun aLanguageListKeepsOnlyThatLanguageWithItsOwnMinimum() {
        fun t(id: Long, lang: String, imdb: Double, votes: Int) =
            Title(id, Kind.Movie, "T$id", 2010, emptyList(), "", lang, null, null, scores = Scores(imdb, null, null), imdbVotes = votes)
        val src = TopList.source(GenreBrowse.ALL, Kind.Movie)!!
        val out = TopList.select(listOf(t(1, "te", 8.5, 3_000), t(2, "te", 9.0, 2_000), t(3, "ml", 9.5, 90_000)), YearChoice.AllTime, 2026, src, "te")
        assertEquals(listOf(1L), out.map { it.id })
    }

    @Test
    fun allGenresAndLanguagePlans() {
        val src = TopList.source(GenreBrowse.ALL, Kind.Series)!!
        assertTrue(src.tmdbIds.isEmpty())
        assertEquals(GenreBrowse.ALL, GenreBrowse.listed.first())
        val plan = TopList.plan(YearChoice.AllTime, Kind.Movie, borrowed = false, language = "te")
        assertEquals(3, plan.size)
        assertTrue(plan.all { it.language == "te" && it.minTmdbVotes == 50 })
        val urls = CatalogUrls("T", "O")
        val u = urls.discoverTop(Kind.Movie, emptyList(), "te", null, 50, 1, "2026-12-22")
        assertFalse(u.contains("with_genres"))
        assertTrue(u.contains("with_original_language=te"))
        assertFalse(urls.discoverRecent(Kind.Movie, emptyList(), null, "2025-12-22", "2026-12-22").contains("with_genres"))
    }

    @Test
    fun headerNamesTheLanguage() {
        val te = TopList.languages.first { it.code == "te" }
        assertEquals("Top 50 Telugu movies, all time, by IMDb score", TopList.header(GenreBrowse.ALL, ListKind.Movies, YearChoice.AllTime, false, 0, 0, 50, true, false, 2026, te))
        assertEquals("Only 12 Telugu Mystery series, 2019, with 250+ IMDb votes.", TopList.header(GenreBrowse.byName("Mystery")!!, ListKind.Series, YearChoice.Year(2019), false, 0, 0, 12, true, false, 2026, te))
        assertEquals("Top 50 movies, all time, by IMDb score", TopList.header(GenreBrowse.ALL, ListKind.Movies, YearChoice.AllTime, false, 0, 0, 50, true, false, 2026, TopList.languages.first()))
        assertEquals(YearChoice.Last12, TopList.yearTabChoices(2026).first())
        assertEquals(YearChoice.Year(2026), TopList.yearTabChoices(2026)[1])
    }

    @Test
    fun spokenWordsBecomeSearchText() {
        assertEquals("the night agent", SearchText.fromSpeech("  The Night   Agent. "))
        assertEquals(SearchText.MAX, SearchText.fromSpeech("a".repeat(100)).length)
    }

    @Test
    fun audioFromEveryCountryWithMyLanguageFirst() {
        fun l(service: String, audios: List<String>) = StreamLink(service.lowercase(), service, "subscription", "https://x", null, audios, listOf("English"))
        val links = mapOf(
            "US" to listOf(l("Prime Video", listOf("Malayalam"))),
            "IN" to listOf(l("Prime Video", listOf("Malayalam", "Telugu", "Tamil")), l("JioHotstar", listOf("Telugu"))),
        )
        val lines = DeepLinks.audioLines(links, "Telugu", listOf("IN", "US", "GB", "AU", "NZ")) { mapOf("IN" to "India", "US" to "US")[it] ?: it }
        assertEquals("Telugu audio: Prime Video (India), JioHotstar (India)", lines[0])
        assertEquals("Audio: Telugu, Malayalam, Tamil", lines[1])
        assertEquals("Subtitles: English", lines[2])
        val none = DeepLinks.audioLines(mapOf("US" to listOf(l("Prime Video", listOf("Malayalam")))), "Telugu", listOf("IN", "US")) { it }
        assertEquals("Audio: Malayalam", none[0])
    }
}

package com.sampraneeth.tvmakeover.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TopListTest {
    private fun t(
        id: Long,
        imdb: Double?,
        votes: Int = 50_000,
        kind: Kind = Kind.Movie,
        year: Int = 2010,
        imdbGenres: List<String> = emptyList(),
    ) = Title(
        id, kind, "T$id", year, emptyList(), "", "en", null, null,
        scores = imdb?.let { Scores(it, null, null) }, imdbVotes = votes, imdbGenres = imdbGenres,
    )

    private val mystery = GenreBrowse.byName("Mystery")!!
    private val thriller = GenreBrowse.byName("Thriller")!!
    private val action = GenreBrowse.byName("Action")!!
    private val kids = GenreBrowse.byName("Kids")!!

    @Test
    fun voteMinimums() {
        assertEquals(10_000, TopList.minVotes(YearChoice.AllTime, 2026))
        assertEquals(1_000, TopList.minVotes(YearChoice.Year(2019), 2026))
        assertEquals(250, TopList.minVotes(YearChoice.Year(2025), 2026))
        assertEquals(250, TopList.minVotes(YearChoice.Year(2026), 2026))
        assertEquals(0, TopList.minVotes(YearChoice.Last12, 2026))
    }

    @Test
    fun yearChoicesStartWithAllTimeThenNewestFirst() {
        val years = TopList.years(2026)
        assertEquals(YearChoice.AllTime, years[0])
        assertEquals(YearChoice.Last12, years[1])
        assertEquals(YearChoice.Year(2026), years[2])
        assertEquals(YearChoice.Year(2025), years[3])
        assertEquals(YearChoice.Year(TopList.OLDEST_YEAR), years.last())
    }

    @Test
    fun allTimeTopFiftyNeedsARealScoreAndEnoughVotes() {
        val titles = (1L..80L).map { t(it, 5.0 + it / 20.0) } +
            listOf(t(100, 9.9, votes = 9_999), t(101, null), t(102, 9.5, votes = 2_000_000))
        val top = TopList.select(titles, YearChoice.AllTime, 2026, TopList.source(mystery, Kind.Movie)!!)
        assertEquals(50, top.size)
        assertEquals(102L, top.first().id)
        assertTrue(top.none { it.id == 100L || it.id == 101L })
        assertTrue(top.zipWithNext().all { (a, b) -> a.scores!!.imdb!! >= b.scores!!.imdb!! })
    }

    @Test
    fun tiesGoToTheTitleWithMoreVotes() {
        val top = TopList.select(listOf(t(1, 8.0, votes = 20_000), t(2, 8.0, votes = 90_000)), YearChoice.AllTime, 2026, TopList.source(mystery, Kind.Movie)!!)
        assertEquals(listOf(2L, 1L), top.map { it.id })
    }

    @Test
    fun aSingleYearUsesItsOwnMinimum() {
        val titles = listOf(t(1, 8.0, votes = 900), t(2, 7.0, votes = 1_200))
        val src = TopList.source(mystery, Kind.Movie)!!
        assertEquals(listOf(2L), TopList.select(titles, YearChoice.Year(2018), 2026, src).map { it.id })
        assertEquals(listOf(1L, 2L), TopList.select(titles, YearChoice.Year(2026), 2026, src).map { it.id })
    }

    @Test
    fun lastTwelveMonthsKeepsTitlesWithoutAScoreAtTheEnd() {
        val out = TopList.select(listOf(t(1, null), t(2, 6.0, votes = 10), t(3, 8.0, votes = 0)), YearChoice.Last12, 2026, TopList.source(mystery, Kind.Movie)!!)
        assertEquals(listOf(3L, 2L, 1L), out.map { it.id })
    }

    @Test
    fun genresTmdbLacksForSeriesUseImdbsGenre() {
        val src = TopList.source(thriller, Kind.Series)!!
        assertTrue(src.borrowed)
        assertEquals("Thriller", src.imdbWord)
        val list = listOf(
            t(1, 8.5, kind = Kind.Series, imdbGenres = listOf("Crime", "Drama", "Thriller")),
            t(2, 9.0, kind = Kind.Series, imdbGenres = listOf("Crime", "Drama")),
            t(3, 9.1, kind = Kind.Series), // IMDb's genres unknown: left out of a borrowed genre
        )
        assertEquals(listOf(1L), TopList.select(list, YearChoice.AllTime, 2026, src).map { it.id })
    }

    @Test
    fun sharedTmdbSeriesGenresAreSplitByImdbsGenre() {
        val src = TopList.source(action, Kind.Series)!!
        assertFalse(src.borrowed)
        val list = listOf(
            t(1, 8.0, kind = Kind.Series, imdbGenres = listOf("Action", "Drama")),
            t(2, 8.5, kind = Kind.Series, imdbGenres = listOf("Adventure", "Comedy")),
            t(3, 8.2, kind = Kind.Series), // unknown: kept
        )
        assertEquals(listOf(3L, 1L), TopList.select(list, YearChoice.AllTime, 2026, src).map { it.id })
        assertEquals("Sci-Fi", TopList.source(GenreBrowse.byName("Sci-fi")!!, Kind.Series)!!.imdbWord)
    }

    @Test
    fun movieGenresComeStraightFromTmdbAndSomeKindsHaveNoList() {
        val m = TopList.source(mystery, Kind.Movie)!!
        assertEquals(listOf(9648), m.tmdbIds)
        assertNull(m.imdbWord)
        assertNull(TopList.source(kids, Kind.Movie))
        assertEquals("Kids is only a series genre.", TopList.sourceNote(kids, ListKind.Movies, null))
        assertNotNull(TopList.source(kids, Kind.Series))
    }

    @Test
    fun candidatePlanCoversEveryLanguageAndMorePagesForBorrowedGenres() {
        val plan = TopList.plan(YearChoice.AllTime, Kind.Movie, borrowed = false)
        assertEquals(2, plan.count { it.language == null })
        assertEquals(CatalogUrls.languages.toSet(), plan.mapNotNull { it.language }.toSet())
        assertEquals(4, TopList.plan(YearChoice.AllTime, Kind.Series, borrowed = true).count { it.language == null })
        val most = TopList.plan(YearChoice.AllTime, Kind.Series, borrowed = true).sumOf { it.take }
        assertTrue("worst case $most lookups per list", most <= 160)
    }

    @Test
    fun scoreCachingAndRetries() {
        val day = 24L * 60 * 60 * 1000
        assertEquals(30 * day, TopList.scoreTtlMs(2010, 2026))
        assertEquals(3 * day, TopList.scoreTtlMs(2025, 2026))
        assertEquals(3 * day, TopList.scoreTtlMs(null, 2026))
        assertEquals(15L * 60 * 1000, TopList.retryAfterMs(ScoreOutcome.LookupFailed))
        assertEquals(day, TopList.retryAfterMs(ScoreOutcome.NotRatedYet))
    }

    @Test
    fun voteCountText() {
        assertEquals("12,345 votes", TopList.votesText(12_345))
        assertEquals("1 vote", TopList.votesText(1))
        assertNull(TopList.votesText(0))
    }

    @Test
    fun headerLines() {
        fun h(count: Int, choice: YearChoice = YearChoice.AllTime, limit: Boolean = false, loading: Boolean = false, done: Int = 0, total: Int = 0) =
            TopList.header(mystery, ListKind.Movies, choice, loading, done, total, count, true, limit, 2026)
        assertEquals("Top 50 Mystery movies, all time, by IMDb score", h(50))
        assertEquals("Only 34 Mystery movies, all time, with 10,000+ IMDb votes. More tomorrow.", h(34, limit = true))
        assertEquals("Top 50 Mystery movies, 2019, by IMDb score", h(50, YearChoice.Year(2019)))
        assertEquals("Getting IMDb scores, 12 of 57", h(0, loading = true, done = 12, total = 57))
        assertEquals("Finding Mystery movies, all time", h(0, loading = true))
    }

    @Test
    fun omdbRepliesSayWhyThereIsNoScore() {
        assertEquals(ScoreOutcome.DailyLimit, OmdbJson.reply("""{"Response":"False","Error":"Request limit reached!"}""").outcome)
        assertEquals(ScoreOutcome.NotOnImdb, OmdbJson.reply("""{"Response":"False","Error":"Movie not found!"}""").outcome)
        assertEquals(ScoreOutcome.LookupFailed, OmdbJson.reply("""{"Response":"False","Error":"Error getting data."}""").outcome)
        assertEquals(ScoreOutcome.LookupFailed, OmdbJson.reply(null).outcome)
        assertEquals(ScoreOutcome.LookupFailed, OmdbJson.reply("<html>busy</html>").outcome)
        val notRated = OmdbJson.reply("""{"Response":"True","Title":"New Show","Year":"2026–","imdbRating":"N/A","imdbVotes":"N/A","Genre":"Drama","imdbID":"tt1234567"}""")
        assertEquals(ScoreOutcome.NotRatedYet, notRated.outcome)
        assertEquals(listOf("Drama"), notRated.result!!.genres)
    }

    @Test
    fun imdbScoreNeverComesFromAnotherSite() {
        val r = OmdbJson.reply("""{"Response":"True","imdbRating":"N/A","Ratings":[{"Source":"Rotten Tomatoes","Value":"91%"},{"Source":"Metacritic","Value":"80/100"}],"Metascore":"80"}""")
        assertEquals(ScoreOutcome.NotRatedYet, r.outcome)
        assertNull(r.result!!.scores.imdb)
        assertEquals(91, r.result!!.scores.rottenTomatoes)
    }

    @Test
    fun nameSearchMustMatchNameAndYear() {
        val r = OmdbJson.reply("""{"Response":"True","Title":"The Night Agent","Year":"2023–","imdbRating":"7.5","imdbVotes":"120,000","imdbID":"tt13918776"}""")
        assertTrue(OmdbJson.sameTitle(r, "Night Agent", 2023))
        assertTrue(OmdbJson.sameTitle(r, "the night agent!", 2023))
        assertFalse(OmdbJson.sameTitle(r, "The Night Agent", 2022))
        assertFalse(OmdbJson.sameTitle(r, "The Day Agent", 2023))
        assertFalse(OmdbJson.sameTitle(r, "The Night Agent", null))
    }

    @Test
    fun urlsForTopListsAndNameSearch() {
        val urls = CatalogUrls("T", "O")
        val u = urls.discoverTop(Kind.Series, listOf(80, 9648), "te", null, 30, 2, "2026-12-22")
        assertTrue(u.contains("/discover/tv?"))
        assertTrue(u.contains("with_genres=80%7C9648"))
        assertTrue(u.contains("sort_by=vote_average.desc"))
        assertTrue(u.contains("vote_count.gte=30"))
        assertTrue(u.contains("first_air_date.lte=2026-12-22"))
        assertTrue(u.contains("with_original_language=te"))
        assertTrue(u.contains("page=2"))
        assertFalse(u.contains("first_air_date_year"))
        val y = urls.discoverTop(Kind.Movie, listOf(9648), null, 2019, 30, 1, "2026-12-22")
        assertTrue(y.contains("primary_release_year=2019"))
        val byName = urls.omdbByTitle("Salt & Ember", 2026, Kind.Movie)!!
        assertTrue(byName.contains("t=Salt+%26+Ember"))
        assertTrue(byName.contains("y=2026"))
        assertTrue(byName.contains("type=movie"))
        assertNull(urls.omdbByTitle("Salt & Ember", null, Kind.Movie))
    }

    @Test
    fun gridScrollsByWholeRows() {
        assertEquals(0, GenreBrowse.topRow(0, 0))
        assertEquals(0, GenreBrowse.topRow(1, 0))
        assertEquals(1, GenreBrowse.topRow(2, 0))
        assertEquals(4, GenreBrowse.topRow(5, 3))
        assertEquals(2, GenreBrowse.topRow(2, 3))
        assertEquals(3, GenreBrowse.topRow(4, 3))
    }

    @Test
    fun australiaAndNewZealandAreShown() {
        val o = WatchOffer(8, "Netflix", Offer.Included)
        val rows = Regions.rows(mapOf("NZ" to listOf(o), "AU" to listOf(o), "IN" to listOf(o), "FR" to listOf(o)))
        assertEquals(listOf("IN", "AU", "NZ"), rows.map { it.code })
        assertEquals("New Zealand", rows.last().name)
    }

    @Test
    fun imdbGenresAreSaved() {
        val back = TitleCodec.decode(TitleCodec.encode(listOf(t(1, 8.0, imdbGenres = listOf("Crime", "Thriller"))))).single()
        assertEquals(listOf("Crime", "Thriller"), back.imdbGenres)
        val old = TitleCodec.decode(TitleCodec.encode(listOf(t(2, 8.0)))).single()
        assertTrue(old.imdbGenres.isEmpty())
    }
}

package com.sampraneeth.tvmakeover.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Round 10: the remote's paths, the watch button, wording, Continue watching pictures and Refresh. */
class Round10Test {
    private fun offer(id: Int, name: String) = WatchOffer(id, name, Offer.Included)
    private val prime = offer(9, "Amazon Prime Video")
    private val netflix = offer(8, "Netflix")
    private val hotstar = offer(122, "Hotstar")

    // ---- 4. the main watch button ----

    @Test fun vpnCountryComesFirstWhenKnown() {
        assertEquals(listOf("IN", "US", "GB", "AU", "NZ"), WatchPick.countryOrder("US", vpnOn = true, vpnCountry = "IN"))
        assertEquals("US", WatchPick.countryOrder("US", vpnOn = true, vpnCountry = null).first()) // VPN on, country unknown
        assertEquals("US", WatchPick.countryOrder("US", vpnOn = false, vpnCountry = "IN").first()) // VPN off
        assertEquals("GB", WatchPick.countryOrder("US", vpnOn = true, vpnCountry = "UK").first())
    }

    @Test fun serviceWithMyLanguageWinsAndIndiaOnlyStillGetsAButton() {
        val offers = mapOf("US" to listOf(netflix, prime), "IN" to listOf(hotstar))
        val order = WatchPick.countryOrder("US", false, null)
        val telugu = WatchPick.choose(offers, order, { true }) { c, o -> c == "US" && o == prime }
        assertEquals(WatchPick.Choice(prime, "US"), telugu)
        assertEquals(WatchPick.Choice(netflix, "US"), WatchPick.choose(offers, order, { true }) { _, _ -> false })
        val indiaOnly = mapOf("IN" to listOf(hotstar))
        assertEquals(WatchPick.Choice(hotstar, "IN"), WatchPick.choose(indiaOnly, order, { true }) { _, _ -> false })
        // Not on any service in the VPN's country: the next country in the order.
        assertEquals(WatchPick.Choice(netflix, "US"), WatchPick.choose(mapOf("US" to listOf(netflix)), WatchPick.countryOrder("US", true, "IN"), { true }) { _, _ -> false })
        assertNull(WatchPick.choose(offers, order, { false }) { _, _ -> true }) // no app known
        assertEquals(listOf(prime, netflix), WatchPick.chips(offers, order, { true }, { _, o -> o == prime }).map { it.offer })
    }

    // ---- 3. the Home button switch ----

    @Test fun oneStrayOkCantPauseTheHomeButton() {
        var s = ConfirmToggle.State(on = true)
        s = ConfirmToggle.press(s, 1_000)
        assertTrue(s.on) // first OK only asks
        assertTrue(s.armed(1_500))
        s = ConfirmToggle.press(s, 2_000)
        assertFalse(s.on) // second OK within 4 s pauses
        s = ConfirmToggle.press(s, 3_000)
        assertTrue(s.on) // turning on is one OK
        s = ConfirmToggle.press(s, 10_000)
        s = ConfirmToggle.press(s, 10_000 + ConfirmToggle.WINDOW_MS + 1)
        assertTrue(s.on) // too late: asks again instead
    }

    // ---- 2. editing apps ----

    @Test fun editKeepsPlacesAndActsOncePerPress() {
        val installed = listOf("a", "b", "c", "d")
        var e = EditSession.start(installed, listOf("a", "b", "c"))
        assertEquals(listOf("a", "b", "c", "d"), e.order)
        e = e.toggle("b")
        assertEquals(listOf("a", "b", "c", "d"), e.order) // hidden app keeps its place
        assertEquals(listOf("a", "c"), e.saved)
        e = e.toggle("b")
        assertEquals(listOf("a", "b", "c"), e.saved) // and comes back in the same place
        e = e.move("a", 1)
        assertEquals(listOf("b", "a", "c", "d"), e.order)
        e = e.move("a", 1)
        assertEquals(listOf("b", "c", "a", "d"), e.order) // a second Right moves the same app on, not back
        assertEquals(e, e.move("d", 1)) // already last
        assertEquals(listOf("b", "c", "a"), e.saved)
    }

    // ---- 7. grid edges, 3. row memory ----

    @Test fun gridStopsAtItsEdges() {
        assertTrue(GridEdges.rightBlocked(5, 12, 6))
        assertTrue(GridEdges.rightBlocked(2, 3, 6)) // last poster of a short row
        assertFalse(GridEdges.rightBlocked(1, 3, 6))
        assertTrue(GridEdges.downBlocked(7, 9, 6))
        assertFalse(GridEdges.downBlocked(2, 9, 6))
        assertTrue(GridEdges.downBlocked(0, 1, 6))
        assertTrue(GridEdges.leftBlocked(6, 6))
    }

    @Test fun rowsRememberTheLastSpot() {
        assertEquals("c", RowMemory.target("c", listOf("a", "b", "c")))
        assertEquals("a", RowMemory.target("gone", listOf("a", "b")))
        assertEquals("a", RowMemory.target(null, listOf("a")))
        assertNull(RowMemory.target("a", emptyList()))
    }

    // ---- 8. wording ----

    @Test fun plainWordsWhenThereIsNothing() {
        assertEquals("No internet", Wording.search(true, false, true, 0, online = false))
        assertEquals("Nothing found", Wording.search(true, false, true, 0, online = true))
        assertEquals("No internet, so these are samples.", Wording.samples(false))
        val g = GenreBrowse.byName("Action")!!
        assertEquals("No internet", TopList.header(g, ListKind.Movies, YearChoice.AllTime, false, 0, 0, 0, true, false, 2026, online = false))
        assertEquals("Today's lookups are used up. More tomorrow.", TopList.header(g, ListKind.Movies, YearChoice.AllTime, false, 0, 0, 0, true, true, 2026))
        assertEquals("Today's lookups are used up. More tomorrow.", TopList.scoreNote(ScoreOutcome.DailyLimit))
    }

    // ---- 10. Continue watching pictures ----

    @Test fun onlyTheAppsOwnHttpsOrContentPictures() {
        assertEquals(WatchNextRows.PictureSource.Https, WatchNextRows.pictureSource("https://art.example.com/p/1.jpg"))
        assertEquals(WatchNextRows.PictureSource.Content, WatchNextRows.pictureSource("content://com.example.provider/art/1"))
        assertNull(WatchNextRows.pictureSource("http://art.example.com/1.jpg"))
        assertNull(WatchNextRows.pictureSource("file:///sdcard/1.jpg"))
        assertNull(WatchNextRows.pictureSource("android.resource://x/1"))
        assertNull(WatchNextRows.pictureSource("https:///nohost"))
        assertNull(WatchNextRows.pictureSource(null))
        assertEquals("https://art.example.com", WatchNextRows.logLabel("https://art.example.com/titles/Some%20Show.jpg?token=abc"))
        assertEquals("content://com.example.provider", WatchNextRows.logLabel("content://com.example.provider/art/9"))
        assertEquals("none", WatchNextRows.logLabel(null))
    }

    @Test fun continueWatchingSaysWhichProblemItIs() {
        assertEquals(WatchNextStatus.NoPermission, WatchNextRows.status(false, false, 0))
        assertEquals(WatchNextStatus.Blocked, WatchNextRows.status(true, true, 0))
        assertEquals(WatchNextStatus.NoneShared, WatchNextRows.status(true, false, 0))
        assertEquals(WatchNextStatus.Showing, WatchNextRows.status(true, false, 3))
        assertTrue(WatchNextRows.statusLine(WatchNextStatus.Showing, 1).contains("1 title "))
    }

    // ---- 11. Refresh ----

    private fun title(i: Int, lang: String, imdb: Double? = 8.0, votes: Int = 5_000) =
        Title(i.toLong(), Kind.Movie, "T$i", 2020, emptyList(), "", lang, null, null, imdbId = "tt$i", scores = imdb?.let { Scores(it, null, null) }, imdbVotes = votes)

    private val langs = listOf("en", "te", "hi", "ml", "ta", "kn", "es")

    private fun presses(pool: List<Title>, n: Int): List<List<String>> {
        var shown = emptyMap<String, Long>()
        var onScreen = emptySet<String>()
        return (1..n).map { press ->
            val r = PickRotation.choose(pool, shown, onScreen, seed = press)
            shown = PickRotation.record(shown, r.picks, press.toLong(), pool.map { it.key }.toSet())
            onScreen = r.picks.map { it.key }.toSet()
            r.picks.map { it.key }
        }
    }

    @Test fun twentyPressesOnAPoolOf300NeverRepeat() {
        val pool = (1..300).map { title(it, langs[it % langs.size]) }
        val rows = presses(pool, 20)
        assertTrue(rows.all { it.size == PickRotation.ROW })
        val all = rows.flatten()
        assertEquals(all.size, all.toSet().size) // 260 titles, none twice
        // Every press mixes languages.
        assertTrue(rows.all { r -> r.map { k -> pool.first { it.key == k }.language }.toSet().size == langs.size })
    }

    @Test fun smallPoolsStillGiveAFullRowAndRotate() {
        val pool14 = (1..14).map { title(it, langs[it % langs.size]) }
        val rows = presses(pool14, 5)
        assertTrue(rows.all { it.size == PickRotation.ROW })
        assertTrue(rows.zipWithNext().all { (a, b) -> a.first() != b.first() || a.toSet() != b.toSet() })
        // The one left out of press 1 comes first in press 2 (new before least recently shown).
        val missing = pool14.map { it.key } - rows[0].toSet()
        assertTrue(rows[1].containsAll(missing))

        val pool2 = listOf(title(1, "te"), title(2, "en"), title(3, "hi", imdb = 6.5), title(4, "ml", imdb = null))
        val r = PickRotation.choose(pool2, emptyMap(), emptySet(), 1)
        assertEquals(4, r.picks.size) // all it has
        assertEquals(2, r.usable)
        assertEquals(2, r.filledBelowRule)
        assertEquals(listOf("Movie:1", "Movie:2").toSet(), r.picks.take(2).map { it.key }.toSet()) // 7.5+ first
    }

    @Test fun scoresFromImdbsFileAloneAreEnough() {
        // OMDb's daily limit used up: no Rotten Tomatoes or Metacritic, only IMDb's file. The row still fills.
        val pool = (1..40).map { title(it, langs[it % langs.size]).let { t -> t.copy(scores = Scores(t.scores!!.imdb, null, null)) } }
        val r = PickRotation.choose(pool, emptyMap(), emptySet(), 7)
        assertEquals(PickRotation.ROW, r.picks.size)
        assertEquals(0, r.filledBelowRule)
        assertEquals(40, r.usable)
    }

    @Test fun shownListReadsBack() {
        val m = mapOf("Movie:1" to 5L, "Series:22" to 9L)
        assertEquals(m, PickRotation.decode(PickRotation.encode(m)))
        assertEquals(emptyMap<String, Long>(), PickRotation.decode(null))
        assertTrue(PickRotation.summary(listOf(title(1, "te"), title(2, "te", imdb = 7.0))).startsWith("pool 2, usable 1 (te 1)"))
    }

    // ---- 12. VPN country ----

    private fun runTries(answers: List<Pair<Int, String?>>, wanted: (Int) -> Boolean = { true }): Pair<String?, List<String>> {
        var n = 0
        val log = ArrayList<String>()
        val slept = ArrayList<Long>()
        val c = VpnRetry.run(VpnRetry.GAPS_MS, fetch = { answers.getOrElse(n++) { 0 to null } }, wanted = { wanted(n) }, sleep = { slept += it }, onTry = { log += it })
        return c to log
    }

    @Test fun firstTryFailsSecondWorks() {
        val (country, log) = runTries(listOf(0 to null, 200 to """{"ip":"x","country":"IN"}"""))
        assertEquals("IN", country)
        assertEquals(listOf("no answer", "found IN"), log)
    }

    @Test fun givesUpAfterFiveTriesAndSaysWhy() {
        val (country, log) = runTries(listOf(429 to null, 200 to "{}", 0 to null, 503 to null, 0 to null, 200 to """{"country":"IN"}"""))
        assertNull(country)
        assertEquals(listOf("HTTP 429", "answer not understood", "no answer", "HTTP 503", "no answer"), log) // the sixth is never asked
        assertEquals(listOf(0L, 3_000L, 10_000L, 30_000L, 60_000L), VpnRetry.GAPS_MS)
    }

    @Test fun vpnOffDuringARetryStops() {
        val (country, log) = runTries(listOf(0 to null, 200 to """{"country":"IN"}"""), wanted = { n -> n < 1 })
        assertNull(country)
        assertEquals(listOf("no answer"), log)
    }

    @Test fun checksDontCancelARunningLookupButANewServerDoes() {
        assertEquals(VpnRetry.Action.Keep, VpnRetry.onCheck(vpnOn = true, lookupOn = true, changedNetwork = false, running = true, known = false))
        assertEquals(VpnRetry.Action.Start, VpnRetry.onCheck(true, true, changedNetwork = true, running = true, known = true)) // server change
        assertEquals(VpnRetry.Action.Cancel, VpnRetry.onCheck(false, true, false, true, false)) // VPN off
        assertEquals(VpnRetry.Action.Cancel, VpnRetry.onCheck(true, false, false, true, false)) // switch off
        assertEquals(VpnRetry.Action.Nothing, VpnRetry.onCheck(true, true, false, false, true))
        assertTrue(VpnRetry.tryOnResume(true, true, known = false, running = false, lastTryAt = 0, now = 60_000))
        assertFalse(VpnRetry.tryOnResume(true, true, known = false, running = false, lastTryAt = 30_000, now = 60_000)) // under a minute
        assertFalse(VpnRetry.tryOnResume(true, true, known = true, running = false, lastTryAt = 0, now = 99_000))
        assertEquals("VPN on, finding country", VpnCountry.line(true, null, finding = true))
        assertEquals("VPN on, country unknown", VpnCountry.line(true, null, unknown = true))
        assertEquals("VPN on, India", VpnCountry.line(true, "IN", finding = true))
    }

    // ---- 13. tab info ----

    @Test fun everyTabHasOneShortLine() {
        listOf("Home", "Search", "Inputs", "Apps", "Settings").forEach { assertTrue(it, TabInfo.side[it].orEmpty().length in 10..60) }
        listOf(TabInfo.BY_NAME, TabInfo.BY_GENRE, TabInfo.BY_YEAR, TabInfo.LANGUAGE).forEach { assertTrue(it, it.length <= 60) }
    }

    // ---- 13. hover info ----

    @Test fun hoverLineForALongTitleAndOneWithNothing() {
        val long = Title(1, Kind.Movie, "A Very Long Title That Would Never Fit Under A Poster: The Extended Director's Cut", 2024,
            emptyList(), "Two friends cross the country to find a lost record. ".repeat(10), "ml", null, null, scores = Scores(8.1, null, null))
        val text = HoverText.title(long)
        assertTrue(text.startsWith("A Very Long Title That Would Never Fit Under A Poster: The Extended Director's Cut (2024) · IMDb 8.1 · Malayalam · Two friends"))
        val bare = Title(2, Kind.Series, "Quiet", null, emptyList(), "  ", "xx", null, null)
        assertEquals("Quiet" + (Languages.name("xx")?.let { " · $it" } ?: ""), HoverText.title(bare))
        assertEquals("Prime Video, US: included, Telugu audio", HoverText.chip("Prime Video", "US", Offer.Included, "Telugu", true))
        assertEquals("Netflix, India: rent", HoverText.chip("Netflix", "IN", Offer.Rent, "Telugu", false))
        assertEquals("Show A · in Netflix · 50% watched", HoverText.watchNext("Show A", "Netflix", 0.5f))
    }

    // ---- 16. Continue watching from every app ----

    private val day = 24L * 60 * 60 * 1000
    private val now = 400 * day

    @Test fun twentyFreshNetflixRowsStillLeaveRoomForPrime() {
        val netflix = (1..20).map { WatchNextItem("Show $it", "netflix", null, null, now - it * 60_000L) }
        val prime = listOf(WatchNextItem("Aavesham", "prime", null, null, now - 5 * day), WatchNextItem("KGF 2", "prime", null, null, now - 6 * day))
        val r = WatchNextRows.arrange(netflix + prime, now)
        assertEquals(WatchNextRows.MAX, r.items.size)
        assertEquals("Show 1", r.items.first().title) // newest overall first
        assertTrue(r.items.map { it.title }.containsAll(listOf("Aavesham", "KGF 2")))
        assertEquals(listOf(20 to 10, 2 to 2), r.counts.map { it.shared to it.kept })
        assertEquals("Netflix: 20 shared, 10 shown · Prime Video: 2 shared, 2 shown · YouTube: 0 shared",
            WatchNextRows.countsLine(r.counts + WatchNextRows.AppCount("yt", 0, 0, emptyMap())) { mapOf("netflix" to "Netflix", "prime" to "Prime Video", "yt" to "YouTube").getValue(it) })
    }

    @Test fun finishedOldAndPromotionsAreHiddenButUndatedRowsStay() {
        val rows = listOf(
            WatchNextItem("Done", "a", null, null, now - day, positionMs = 96, durationMs = 100),
            WatchNextItem("Old", "a", null, null, now - 91 * day),
            WatchNextItem("Promo", "a", null, null, now - day, watchNextType = WatchNextRows.TYPE_NEW),
            WatchNextItem("Later", "a", null, null, now - day, watchNextType = WatchNextRows.TYPE_WATCHLIST),
            WatchNextItem("Hidden", "a", null, null, now - day, browsable = false),
            WatchNextItem("Next ep", "a", null, null, now - 2 * day, watchNextType = 1),
            WatchNextItem("No time", "a", null, null, 0L, positionMs = 0, durationMs = 0),
            WatchNextItem("Recent", "a", null, null, now - day, positionMs = 50, durationMs = 100),
        )
        val r = WatchNextRows.arrange(rows, now)
        assertEquals(listOf("Recent", "Next ep", "No time"), r.items.map { it.title }) // undated last
        assertEquals(mapOf("finished" to 1, "older than 90 days" to 1, "promotion" to 2, "not browsable" to 1), r.counts.single().dropped)
    }

    @Test fun blankTitlesUseTheEpisodeThenTheAppName() {
        val rows = listOf(
            WatchNextItem(" ", "prime", null, null, now - day, episodeTitle = "Episode 3"),
            WatchNextItem("", "yt", null, null, now - 2 * day),
            WatchNextItem("", "unknown", null, null, now - 3 * day),
        )
        val r = WatchNextRows.arrange(rows, now) { if (it == "yt") "YouTube" else null }
        assertEquals(listOf("Episode 3", "YouTube"), r.items.map { it.title })
        assertEquals(mapOf("no name" to 1), r.counts.first { it.packageName == "unknown" }.dropped)
    }

    @Test fun oneAppOnly() {
        val rows = (1..15).map { WatchNextItem("Show $it", "netflix", null, null, now - it * 1000L) }
        val r = WatchNextRows.arrange(rows, now)
        assertEquals((1..12).map { "Show $it" }, r.items.map { it.title })
    }
}

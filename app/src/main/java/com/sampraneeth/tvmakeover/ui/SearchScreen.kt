package com.sampraneeth.tvmakeover.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.zIndex
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import com.sampraneeth.tvmakeover.core.TabInfo
import com.sampraneeth.tvmakeover.core.HoverText
import androidx.compose.ui.focus.FocusProperties
import com.sampraneeth.tvmakeover.core.GridEdges
import com.sampraneeth.tvmakeover.core.Wording
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sampraneeth.tvmakeover.core.CatalogUrls
import com.sampraneeth.tvmakeover.core.GenreBrowse
import com.sampraneeth.tvmakeover.core.GenreEntry
import com.sampraneeth.tvmakeover.core.GenreSource
import com.sampraneeth.tvmakeover.core.ListKind
import com.sampraneeth.tvmakeover.core.TopList
import com.sampraneeth.tvmakeover.core.YearChoice
import com.sampraneeth.tvmakeover.core.Languages
import com.sampraneeth.tvmakeover.core.Place
import com.sampraneeth.tvmakeover.core.Ratings
import com.sampraneeth.tvmakeover.core.SearchText
import com.sampraneeth.tvmakeover.core.Title
import com.sampraneeth.tvmakeover.data.CatalogRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** What's typed and found, kept while Details is open so Back returns to it. */
@Stable
class SearchState {
    var query by mutableStateOf(SearchText.empty)
    var results by mutableStateOf<List<Title>>(emptyList())
    var selected by mutableStateOf<Title?>(null)
    var searching by mutableStateOf(false)
    var digits by mutableStateOf(false)
    /** The query the results belong to, so coming back from Details doesn't search again. */
    var searchedFor by mutableStateOf("")
    val list = LazyListState()
    val firstKey = FocusRequester()
    val rows = HashMap<String, FocusRequester>()
    fun rowFocus(key: String) = rows.getOrPut(key) { FocusRequester() }

    // Browse by genre
    var mode by mutableStateOf(SearchMode.Name)
    var genre by mutableStateOf<GenreEntry?>(null)
    var genreTitles by mutableStateOf<List<Title>>(emptyList())
    /** Movies or series; opens on Movies and stays when the genre or year changes. */
    var listKind by mutableStateOf(ListKind.Movies)
    /** The year chosen in By year. By genre always uses All time. */
    var yearPick by mutableStateOf<YearChoice>(YearChoice.Last12) // never an empty new year on January 1
    /** Original language or audio language; All languages to start. */
    var language by mutableStateOf(TopList.languages.first())
    /** True while the left list shows languages instead of genres or years. */
    var pickingLanguage by mutableStateOf(false)
    var genreLimitHit by mutableStateOf(false)
    var genreSource by mutableStateOf<GenreSource?>(null)
    /** Which genre, kind and year [genreTitles] belongs to, so coming back from Details doesn't load again. */
    var genreFor by mutableStateOf("")
    /** The grid row shown at the top, so it scrolls by whole rows (two full rows always show). */
    var genreTopRow by mutableIntStateOf(0)
    val yearTab = FocusRequester()
    val languagePill = FocusRequester()
    val searchBar = FocusRequester()
    private val yearRows = HashMap<String, FocusRequester>()
    fun yearFocus(label: String) = yearRows.getOrPut(label) { FocusRequester() }
    private val languageRows = HashMap<String, FocusRequester>()
    fun languageFocus(label: String) = languageRows.getOrPut(label) { FocusRequester() }

    /** The years a list covers: All time in By genre, the picked year in By year. */
    val year: YearChoice get() = if (mode == SearchMode.Year) yearPick else YearChoice.AllTime
    var genreLoading by mutableStateOf(false)
    var genreDone by mutableStateOf(0)
    var genreTotal by mutableStateOf(0)
    /** The poster with focus, for the strip under the grid. */
    var genreAt by mutableIntStateOf(0)
    val genreList = LazyListState()
    val genreGrid = LazyGridState()
    val nameTab = FocusRequester()
    val genreTab = FocusRequester()
    private val genreRows = HashMap<String, FocusRequester>()
    fun genreFocus(name: String) = genreRows.getOrPut(name) { FocusRequester() }
}

enum class SearchMode { Name, Genre, Year }

private val letters = listOf("a", "b", "c", "d", "e", "f", "g", "h", "i", "j", "k", "l", "m", "n", "o", "p", "q", "r", "s", "t", "u", "v", "w", "x", "y", "z", "-", "'")
private val numbers = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0", "&", ".", ":", "!")

/** Search movies and series with the on-screen keyboard. Results show the three scores and an IMDb QR code. */
@Composable
fun SearchScreen(state: SearchState, repo: CatalogRepository, focusKeys: Boolean, returnKey: String?, onFocusDone: () -> Unit, onOpen: (Title) -> Unit) {
    val scope = rememberCoroutineScope()
    // The microphone: Google's speech input types the words into the search box.
    val voice = rememberVoiceSearch { words ->
        state.mode = SearchMode.Name
        state.query = SearchText.fromSpeech(words)
    }
    LaunchedEffect(state.query) {
        val q = SearchText.normalized(state.query)
        if (!SearchText.ready(q)) {
            state.results = emptyList()
            state.selected = null
            state.searching = false
            state.searchedFor = ""
            return@LaunchedEffect
        }
        if (q == state.searchedFor && state.results.isNotEmpty()) return@LaunchedEffect
        delay(450) // wait for typing to pause
        state.searching = true
        val found = repo.search(q)
        state.results = found
        state.searchedFor = q
        if (state.selected?.key !in found.map { it.key }) state.selected = null
        state.searching = false
        // Look up scores for the first few, so the list shows IMDb ratings.
        val top = coroutineScope { found.take(6).map { async { repo.enrich(it) } }.awaitAll() }
        state.results = top + found.drop(6)
    }
    // A new copy of IMDb's file re-sorts the list with its scores.
    val imdbVersion by repo.imdbVersion.collectAsState()
    LaunchedEffect(state.mode, state.genre, state.listKind, state.yearPick, state.language, imdbVersion) {
        if (state.mode == SearchMode.Name) return@LaunchedEffect
        // By year: every genre. By genre: the chosen genre, all time.
        val g = if (state.mode == SearchMode.Year) GenreBrowse.ALL else state.genre ?: return@LaunchedEffect
        val id = "${g.name}|${state.listKind}|${state.year.label}|${state.language.code}|$imdbVersion"
        if (state.genreFor == id && !state.genreLoading) return@LaunchedEffect
        state.genreTitles = emptyList()
        state.genreDone = 0
        state.genreTotal = 0
        state.genreLoading = true
        // The list appears once, already sorted, so nothing moves under the focus.
        val list = repo.genreList(g, state.listKind, state.year, state.language.code) { done, total ->
            state.genreDone = done
            state.genreTotal = total
        }
        state.genreAt = 0
        state.genreTopRow = 0
        state.genreTitles = list.titles
        state.genreLimitHit = list.limitHit
        state.genreSource = list.source
        state.genreFor = id
        state.genreLoading = false
        state.genreGrid.scrollToItem(0)
    }
    LaunchedEffect(focusKeys) {
        if (!focusKeys) return@LaunchedEffect
        // Back from Details: focus what was opened. Coming from the side panel:
        // the first key, or in genre mode the chosen genre.
        val target = if (state.mode != SearchMode.Name) {
            val i = returnKey?.let { k -> state.genreTitles.indexOfFirst { it.key == k } } ?: -1
            if (i >= 0) {
                state.genreGrid.scrollToItem(state.genreTopRow * GRID_COLUMNS)
                state.rowFocus(returnKey!!)
            } else if (state.mode == SearchMode.Year) {
                state.genreList.scrollToItem(TopList.yearTabChoices(java.time.LocalDate.now().year).indexOf(state.yearPick).coerceAtLeast(0))
                state.yearFocus(state.yearPick.label)
            } else {
                val g = state.genre ?: GenreBrowse.listed.first()
                state.genreList.scrollToItem(GenreBrowse.listed.indexOf(g).coerceAtLeast(0))
                state.genreFocus(g.name)
            }
        } else {
            returnKey?.takeIf { k -> state.results.any { it.key == k } }?.let { state.rowFocus(it) } ?: state.firstKey
        }
        repeat(3) {
            withFrameNanos { }
            runCatching { target.requestFocus() }
        }
        onFocusDone()
    }

    // The focused tab's info line, under the tabs, after a moment (no flicker passing over them).
    var tabFocused by remember { mutableStateOf<String?>(null) }
    var tabInfo by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(tabFocused) {
        tabInfo = null
        val t = tabFocused ?: return@LaunchedEffect
        delay(TabInfo.DELAY_MS)
        tabInfo = t
    }
    fun tabFocus(focused: Boolean, info: String) {
        if (focused) tabFocused = info else if (tabFocused == info) tabFocused = null
    }
    Column(Modifier.fillMaxSize().padding(start = Tokens.ContentStart, end = Tokens.ContentEnd, top = Tokens.ContentTop, bottom = Tokens.ContentBottom)) {
        Box(Modifier.fillMaxWidth().padding(end = 140.dp).zIndex(5f)) {
        // Drawn over the gap under the tabs, taking no space, so nothing on the page moves.
        tabInfo?.let { info ->
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(y = 46.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xF00B1020))
                    .padding(horizontal = 10.dp, vertical = 3.dp)
                    .semantics { contentDescription = info },
            ) { T(info, 14.sp, color = Tokens.TextSecondary, maxLines = 1) }
        }
        Row(
            Modifier.fillMaxWidth().height(44.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Tokens.TileGap),
        ) {
            // The big bar can always be reached and pressed: it goes to By name and the keyboard.
            Row(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .tvFocus(22.dp, lift = LIFT_ROW, focusRequester = state.searchBar) {
                        state.mode = SearchMode.Name
                        state.pickingLanguage = false
                        scope.launch {
                            repeat(3) {
                                withFrameNanos { }
                                runCatching { state.firstKey.requestFocus() }
                            }
                        }
                    }
                    .glass(22.dp)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Glyph.Search, 17.dp)
                Box(Modifier.weight(1f)) {
                    when {
                        state.mode == SearchMode.Genre -> T("Type a name, or browse a genre below", 16.sp, color = Tokens.TextSecondary)
                        state.mode == SearchMode.Year -> T("Type a name, or browse a year below", 16.sp, color = Tokens.TextSecondary)
                        state.query.isEmpty() -> T("Movies and series, typed or spoken", 16.sp, color = Tokens.TextSecondary)
                        else -> T(state.query + "|", 19.sp, weight = FontWeight.SemiBold)
                    }
                }
            }
            if (voice.available) {
                MicButton { voice.listen() }
            }
            PillButton("By name", null, white = state.mode == SearchMode.Name, focusRequester = state.nameTab, onFocus = { tabFocus(it, TabInfo.BY_NAME) }) {
                state.mode = SearchMode.Name
                state.pickingLanguage = false
            }
            PillButton("By genre", null, white = state.mode == SearchMode.Genre, focusRequester = state.genreTab, onFocus = { tabFocus(it, TabInfo.BY_GENRE) }) {
                state.mode = SearchMode.Genre
                state.pickingLanguage = false
            }
            PillButton("By year", null, white = state.mode == SearchMode.Year, focusRequester = state.yearTab, onFocus = { tabFocus(it, TabInfo.BY_YEAR) }) {
                state.mode = SearchMode.Year
                state.pickingLanguage = false
            }
        }
        }
        Gap(14.dp)
        if (state.mode != SearchMode.Name) {
            GenreBrowser(state, repo, Modifier.fillMaxWidth().weight(1f), onOpen, onLanguageFocus = { tabFocus(it, TabInfo.LANGUAGE) })
            return@Column
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(Tokens.TileGap)) {
            Column(Modifier.weight(0.48f).fillMaxHeight().glass(22.dp).padding(16.dp)) {
                Keyboard(state)
                Gap(12.dp)
                T(
                    Wording.search(repo.hasKeys, state.searching, SearchText.ready(state.query), state.results.size, online = state.searching || repo.online()),
                    14.sp, color = Tokens.TextSecondary,
                )
                LazyColumn(
                    Modifier.weight(1f),
                    state = state.list,
                    contentPadding = PaddingValues(vertical = 8.dp, horizontal = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.results, key = { it.key }) { t ->
                        ResultRow(t, state.rowFocus(t.key), onFocus = { state.selected = t }) { onOpen(t) }
                    }
                }
            }
            Box(Modifier.weight(0.52f).fillMaxHeight().glass(22.dp).padding(16.dp)) {
                val sel = state.selected
                if (sel == null) {
                    T("Pick a result to see its IMDb, Rotten Tomatoes and Metacritic scores, and where to watch.", 15.sp, color = Tokens.TextSecondary, maxLines = 3)
                } else {
                    Preview(sel, repo, onOpen)
                }
            }
        }
    }
}

@Composable
private fun Keyboard(state: SearchState) {
    val keys = if (state.digits) numbers else letters
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        keys.chunked(7).forEachIndexed { r, rowKeys ->
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                rowKeys.forEachIndexed { c, k ->
                    Key(k, Modifier.weight(1f), if (r == 0 && c == 0) state.firstKey else null) { state.query = SearchText.type(state.query, k) }
                }
                repeat(7 - rowKeys.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Key("Space", Modifier.weight(2f)) { state.query = SearchText.space(state.query) }
            Key("Delete", Modifier.weight(1.6f)) { state.query = SearchText.backspace(state.query) }
            Key("Clear", Modifier.weight(1.6f)) { state.query = SearchText.clear(state.query) }
            Key(if (state.digits) "abc" else "123", Modifier.weight(1.3f)) { state.digits = !state.digits }
        }
    }
}

@Composable
private fun Key(label: String, modifier: Modifier, focusRequester: FocusRequester? = null, onClick: () -> Unit) {
    Box(
        modifier.height(30.dp).tvFocus(9.dp, lift = 1.04f, grow = 1.dp, focusRequester = focusRequester, onClick = onClick).glass(9.dp, light = true),
        contentAlignment = Alignment.Center,
    ) { T(label, 15.sp, weight = FontWeight.SemiBold) }
}

@Composable
private fun ResultRow(t: Title, focusRequester: FocusRequester, onFocus: () -> Unit, onClick: () -> Unit) {
    val imdb = t.scores?.let { Ratings.badges(it, Place.Row).firstOrNull()?.value }
    Row(
        Modifier
            .fillMaxWidth()
            .hoverInfo(HoverText.title(t))
            .tvFocus(12.dp, lift = LIFT_ROW, focusRequester = focusRequester, onFocus = { if (it) onFocus() }, onClick = onClick)
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Poster(t, Modifier.size(24.dp, 36.dp).clip(RoundedCornerShape(4.dp)), width = 92)
        Column(Modifier.weight(1f)) {
            T(t.name, 15.sp, weight = FontWeight.Bold)
            T(listOfNotNull(t.kindLabel, t.year?.toString(), imdb?.let { "IMDb $it" }).joinToString(", "), 13.sp, color = Tokens.TextSecondary)
        }
    }
}

@Composable
private fun Preview(start: Title, repo: CatalogRepository, onOpen: (Title) -> Unit) {
    val t by produceState(start, start.key) {
        value = start
        delay(250) // only look up what stays selected
        value = repo.enrich(start)
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Poster(t, Modifier.size(84.dp, 126.dp).clip(RoundedCornerShape(10.dp)))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                T(t.name, 22.sp, weight = FontWeight.Bold, maxLines = 2)
                T(metaLine(t).joinToString("   "), 14.sp, color = Tokens.TextSecondary)
                LanguageLines(t, size = 12)
                // Wraps instead of cutting a badge, as on Details.
                ScoreBadges(t)
            }
        }
        T(t.overview, 14.sp, maxLines = 3)
        WhereToWatchLine(t)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Tokens.TileGap)) {
            PillButton("Details", null) { onOpen(t) }
            CatalogUrls.imdbPage(t.imdbId)?.let { page ->
                Box(Modifier.size(46.dp).clip(RoundedCornerShape(6.dp)).background(Color.White).padding(3.dp)) { QrCode(page, Modifier.fillMaxSize()) }
                T("IMDb page on your phone", 13.sp, color = Tokens.TextSecondary)
            }
        }
    }
}

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun GenreBrowser(state: SearchState, repo: CatalogRepository, modifier: Modifier, onOpen: (Title) -> Unit, onLanguageFocus: (Boolean) -> Unit = {}) {
    val currentYear = remember { java.time.LocalDate.now().year }
    val byYear = state.mode == SearchMode.Year
    // Back while choosing a language closes the language list instead of leaving Search.
    BackHandler(enabled = state.pickingLanguage) { state.pickingLanguage = false }
    var languageListOpened by remember { mutableStateOf(false) }
    LaunchedEffect(state.pickingLanguage) {
        // The language list and the genre or year list share one scroll position: put it back each time.
        val target = if (state.pickingLanguage) {
            languageListOpened = true
            state.genreList.scrollToItem(TopList.languages.indexOf(state.language).coerceAtLeast(0))
            state.languageFocus(state.language.label)
        } else {
            if (!languageListOpened) return@LaunchedEffect
            languageListOpened = false
            state.genreList.scrollToItem(
                if (byYear) TopList.yearTabChoices(currentYear).indexOf(state.yearPick).coerceAtLeast(0)
                else GenreBrowse.listed.indexOfFirst { it.name == state.genre?.name }.coerceAtLeast(0),
            )
            state.languagePill
        }
        repeat(3) {
            withFrameNanos { }
            runCatching { target.requestFocus() }
        }
    }
    // Scroll by whole rows: the focused poster's row and the one next to it show in full.
    LaunchedEffect(state.genreAt, state.genreTitles) {
        if (state.genreTitles.isEmpty()) return@LaunchedEffect
        val row = state.genreAt / GRID_COLUMNS
        val top = GenreBrowse.topRow(row, state.genreTopRow)
        state.genreTopRow = top
        state.genreGrid.scrollToItem(top * GRID_COLUMNS)
    }
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Tokens.TileGap)) {
        LazyColumn(
            Modifier.width(168.dp).fillMaxHeight().glass(22.dp),
            state = state.genreList,
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when {
                state.pickingLanguage -> items(TopList.languages, key = { "lang-" + it.label }) { l ->
                    GenreRow(l.label, chosen = state.language == l, state.languageFocus(l.label)) {
                        state.language = l
                        state.pickingLanguage = false
                    }
                }
                byYear -> items(TopList.yearTabChoices(currentYear), key = { "year-" + it.label }) { y ->
                    GenreRow(y.label, chosen = state.yearPick == y, state.yearFocus(y.label)) { state.yearPick = y }
                }
                else -> items(GenreBrowse.listed, key = { it.name }) { g ->
                    GenreRow(g.name, chosen = state.genre?.name == g.name, state.genreFocus(g.name)) { state.genre = g }
                }
            }
        }
        // Text sits 16 dp in; the grid sits 6 dp in with 10 dp of its own padding,
        // so posters line up at 16 dp and the focus ring on the outer ones isn't cut off.
        Column(Modifier.weight(1f).fillMaxHeight().glass(22.dp).padding(vertical = 16.dp, horizontal = 6.dp)) {
            val g = if (byYear) GenreBrowse.ALL else state.genre
            val list = state.genreTitles
            val loading = state.genreLoading
            Row(
                Modifier.fillMaxWidth().height(HEADER_H).padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val text = if (g == null) {
                    "Pick a genre, or All genres, for the top titles by IMDb score."
                } else {
                    val head = TopList.header(g, state.listKind, state.year, loading, state.genreDone, state.genreTotal, list.size, repo.hasKeys, state.genreLimitHit, currentYear, state.language, online = loading || list.isNotEmpty() || repo.online())
                    val note = if (loading) null else TopList.sourceNote(g, state.listKind, state.genreSource ?: TopList.source(g, state.listKind.kind))
                    listOfNotNull(head, note).joinToString(" ")
                }
                val long = text.length > HEADER_ONE_LINE
                T(text, if (long) 12.sp else 15.sp, weight = FontWeight.SemiBold, maxLines = if (long) 2 else 1, modifier = Modifier.weight(1f))
                // With no posters below, Down stays here instead of jumping to the side menu.
                val stopDown: FocusProperties.() -> Unit = { if (list.isEmpty()) down = FocusRequester.Cancel }
                ListKind.entries.forEach { k ->
                    SmallPill(k.label, selected = state.listKind == k, properties = stopDown) { state.listKind = k }
                }
                SmallPill(state.language.label, selected = false, focusRequester = state.languagePill, properties = stopDown, onFocus = onLanguageFocus) { state.pickingLanguage = !state.pickingLanguage }
            }
            Gap(4.dp)
            if (loading) {
                ProgressBar(if (state.genreTotal == 0) 0f else state.genreDone / state.genreTotal.toFloat(), Modifier.padding(horizontal = 10.dp))
            } else {
                Spacer(Modifier.height(PROGRESS_H))
            }
            Box(Modifier.fillMaxWidth().height(GRID_H)) {
                when {
                    g == null -> Unit
                    loading -> EmptyGrid()
                    list.isNotEmpty() -> LazyVerticalGrid(
                        columns = SixPosters,
                        state = state.genreGrid,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(GRID_PAD),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalArrangement = Arrangement.spacedBy(ROW_GAP),
                    ) {
                        gridItemsIndexed(list, key = { _, t -> t.key }) { i, t ->
                            // Stop at the list's edge: not Right to the mic from a row's last poster, not Down past the last row.
                            val edges: FocusProperties.() -> Unit = {
                                if (GridEdges.rightBlocked(i, list.size, GRID_COLUMNS)) right = FocusRequester.Cancel
                                if (GridEdges.downBlocked(i, list.size, GRID_COLUMNS)) down = FocusRequester.Cancel
                            }
                            GenrePoster(t, repo.region, state.rowFocus(t.key), properties = edges, onFocus = { state.genreAt = i }) { onOpen(t) }
                        }
                    }
                }
            }
            Box(Modifier.padding(horizontal = 10.dp)) {
                when {
                    loading -> StripPlaceholder()
                    list.isNotEmpty() -> {
                        val i = state.genreAt.coerceIn(0, list.lastIndex)
                        val mark = state.language.code?.let { repo.audioMark(list[i], state.language.label) }
                        FocusStrip(list[i], i, list.size, repo, mark)
                    }
                }
            }
        }
    }
}

/** A small pill for the Movies / Series switch and the language. */
@Composable
private fun SmallPill(label: String, selected: Boolean, focusRequester: FocusRequester? = null, properties: (FocusProperties.() -> Unit)? = null, onFocus: (Boolean) -> Unit = {}, onClick: () -> Unit) {
    val base = Modifier.tvFocus(14.dp, lift = LIFT_ROW, focusRequester = focusRequester, properties = properties, onFocus = onFocus, onClick = onClick)
    val styled = if (selected) base.clip(RoundedCornerShape(14.dp)).background(Color.White) else base.glass(14.dp, light = true)
    Box(styled.padding(horizontal = 11.dp, vertical = 5.dp), contentAlignment = Alignment.Center) {
        T(label, 13.sp, weight = FontWeight.SemiBold, color = if (selected) Tokens.Dark else Tokens.Text)
    }
}

private const val GRID_COLUMNS = 6
private val HEADER_H = 30.dp
/** About this many characters fit on one 15 sp line beside the pills. */
private const val HEADER_ONE_LINE = 40

private val POSTER_W = 78.dp
private val POSTER_H = 117.dp
private val ROW_GAP = 17.dp
/** Room for the focus ring: 2 dp gap + 4 dp ring, scaled 1.06, about 8.7 dp outside the poster. */
private val GRID_PAD = 10.dp
private val PROGRESS_H = 4.dp
/** Two full rows of posters, so 12 show at once. */
private val GRID_H = POSTER_H * 2 + ROW_GAP + GRID_PAD * 2
private val STRIP_H = 75.dp

/** Six fixed-size columns; the grid spreads them edge to edge (space between). */
private object SixPosters : GridCells {
    override fun Density.calculateCrossAxisCellSizes(availableSize: Int, spacing: Int): List<Int> {
        val w = POSTER_W.roundToPx().coerceAtMost(availableSize / 6)
        return List(6) { w }
    }
}

@Composable
private fun GenrePoster(t: Title, region: String, focusRequester: FocusRequester, properties: (FocusProperties.() -> Unit)? = null, onFocus: () -> Unit, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        Modifier
            .size(POSTER_W, POSTER_H)
            .tvFocus(10.dp, lift = LIFT_CARD, grow = 3.dp, ring = 4.dp, focusRequester = focusRequester, properties = properties, onFocus = {
                focused = it
                if (it) onFocus()
            }, onClick = onClick)
            .clip(RoundedCornerShape(10.dp)),
    ) {
        Poster(t, Modifier.fillMaxSize(), width = 185, nameWhenNoArt = true)
        PosterMarks(t, region, focused)
    }
}

/** The focused title, from what's already loaded: no lookups here. */
@Composable
private fun FocusStrip(t: Title, index: Int, count: Int, repo: CatalogRepository, audioMark: String? = null) {
    Column(Modifier.fillMaxWidth().height(STRIP_H)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.14f)))
        Gap(9.dp)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            // A long name gets "..." and the year, kind and language stay visible.
            Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                // A long name gets a smaller size before it's cut.
                T(t.name, if (t.name.length > 34) 17.sp else 21.sp, weight = FontWeight.Bold, modifier = Modifier.weight(1f, fill = false))
                T(listOfNotNull(t.year?.toString(), t.kindLabel, Languages.name(t.language), audioMark).joinToString("   "), 14.sp, color = if (audioMark != null) Tokens.Text else Tokens.TextSecondary)
            }
            T("${index + 1} of $count", 14.sp, color = Tokens.TextSecondary)
        }
        Gap(8.dp)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val badges = t.scores?.let { Ratings.badges(it, Place.Hero) }.orEmpty()
            badges.forEach { RatingBadge(it) }
            if (t.scores?.imdb != null) TopList.votesText(t.imdbVotes)?.let { T(it, 13.sp, color = Tokens.TextSecondary) }
            // No scores at all: say why, instead of an empty line.
            if (badges.isEmpty()) T(repo.scoreNote(t), 13.sp, color = Tokens.TextSecondary)
            // The start of the story, in the room left (the strip is this list's hover info).
            if (t.overview.isNotBlank()) T(t.overview, 14.sp, color = Tokens.TextSecondary, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun ProgressBar(fraction: Float, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(PROGRESS_H).clip(RoundedCornerShape(2.dp)).background(Color.White.copy(alpha = 0.12f))) {
        Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight().background(Tokens.Ring))
    }
}

@Composable
private fun EmptyGrid() {
    Column(Modifier.fillMaxSize().padding(GRID_PAD), verticalArrangement = Arrangement.spacedBy(ROW_GAP)) {
        repeat(2) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                repeat(6) { Box(Modifier.size(POSTER_W, POSTER_H).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.06f))) }
            }
        }
    }
}

@Composable
private fun StripPlaceholder() {
    val bar = Color.White.copy(alpha = 0.07f)
    Column(Modifier.fillMaxWidth().height(STRIP_H)) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.14f)))
        Gap(13.dp)
        Box(Modifier.size(210.dp, 17.dp).clip(RoundedCornerShape(9.dp)).background(bar))
        Gap(12.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(100.dp, 180.dp, 125.dp).forEach { w -> Box(Modifier.size(w, 28.dp).clip(RoundedCornerShape(14.dp)).background(bar)) }
        }
    }
}

@Composable
private fun GenreRow(label: String, chosen: Boolean, focusRequester: FocusRequester, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .tvFocus(12.dp, lift = LIFT_ROW, focusRequester = focusRequester, onClick = onClick)
            .clip(RoundedCornerShape(12.dp))
            .background(if (chosen) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        T(label, 15.sp, weight = if (chosen) FontWeight.Bold else FontWeight.Medium)
    }
}

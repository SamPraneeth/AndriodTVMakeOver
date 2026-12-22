package com.sampraneeth.tvmakeover.ui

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
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sampraneeth.tvmakeover.core.CatalogUrls
import com.sampraneeth.tvmakeover.core.GenreBrowse
import com.sampraneeth.tvmakeover.core.GenreEntry
import com.sampraneeth.tvmakeover.core.Place
import com.sampraneeth.tvmakeover.core.Ratings
import com.sampraneeth.tvmakeover.core.SearchText
import com.sampraneeth.tvmakeover.core.Title
import com.sampraneeth.tvmakeover.data.CatalogRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay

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
    /** Which genre [genreTitles] belongs to, so coming back from Details doesn't load again. */
    var genreFor by mutableStateOf("")
    var genreLoading by mutableStateOf(false)
    var genreDone by mutableStateOf(0)
    var genreTotal by mutableStateOf(0)
    val genreList = LazyListState()
    val genreGrid = LazyGridState()
    val nameTab = FocusRequester()
    val genreTab = FocusRequester()
    private val genreRows = HashMap<String, FocusRequester>()
    fun genreFocus(name: String) = genreRows.getOrPut(name) { FocusRequester() }
}

enum class SearchMode { Name, Genre }

private val letters = listOf("a", "b", "c", "d", "e", "f", "g", "h", "i", "j", "k", "l", "m", "n", "o", "p", "q", "r", "s", "t", "u", "v", "w", "x", "y", "z", "-", "'")
private val numbers = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0", "&", ".", ":", "!")

/** Search movies and series with the on-screen keyboard. Results show the three scores and an IMDb QR code. */
@Composable
fun SearchScreen(state: SearchState, repo: CatalogRepository, focusKeys: Boolean, returnKey: String?, onFocusDone: () -> Unit, onOpen: (Title) -> Unit) {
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
    LaunchedEffect(state.genre) {
        val g = state.genre ?: return@LaunchedEffect
        if (state.genreFor == g.name && state.genreTitles.isNotEmpty()) return@LaunchedEffect
        state.genreTitles = emptyList()
        state.genreDone = 0
        state.genreTotal = 0
        state.genreLoading = true
        // The list appears once, already sorted, so nothing moves under the focus.
        val list = repo.genreTitles(g) { done, total ->
            state.genreDone = done
            state.genreTotal = total
        }
        state.genreTitles = list
        state.genreFor = g.name
        state.genreLoading = false
        state.genreGrid.scrollToItem(0)
    }
    LaunchedEffect(focusKeys) {
        if (!focusKeys) return@LaunchedEffect
        // Back from Details: focus what was opened. Coming from the side panel:
        // the first key, or in genre mode the chosen genre.
        val target = if (state.mode == SearchMode.Genre) {
            val i = returnKey?.let { k -> state.genreTitles.indexOfFirst { it.key == k } } ?: -1
            if (i >= 0) {
                state.genreGrid.scrollToItem(i)
                state.rowFocus(returnKey!!)
            } else {
                val g = state.genre ?: GenreBrowse.all.first()
                state.genreList.scrollToItem(GenreBrowse.all.indexOf(g).coerceAtLeast(0))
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

    Column(Modifier.fillMaxSize().padding(start = Tokens.ContentStart, end = Tokens.ContentEnd, top = Tokens.ContentTop, bottom = Tokens.ContentBottom)) {
        Row(
            Modifier.fillMaxWidth().padding(end = 140.dp).height(44.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Tokens.TileGap),
        ) {
            Row(
                Modifier.weight(1f).fillMaxHeight().glass(22.dp).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Glyph.Search, 17.dp)
                when {
                    state.mode == SearchMode.Genre -> T("Newest titles in a genre, best IMDb score first", 16.sp, color = Tokens.TextSecondary)
                    state.query.isEmpty() -> T("Movies and series, typed with the keys below", 16.sp, color = Tokens.TextSecondary)
                    else -> T(state.query + "|", 19.sp, weight = FontWeight.SemiBold)
                }
            }
            PillButton("By name", null, white = state.mode == SearchMode.Name, focusRequester = state.nameTab) { state.mode = SearchMode.Name }
            PillButton("By genre", null, white = state.mode == SearchMode.Genre, focusRequester = state.genreTab) { state.mode = SearchMode.Genre }
        }
        Gap(14.dp)
        if (state.mode == SearchMode.Genre) {
            GenreBrowser(state, repo, Modifier.fillMaxWidth().weight(1f), onOpen)
            return@Column
        }
        Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(Tokens.TileGap)) {
            Column(Modifier.weight(0.48f).fillMaxHeight().glass(22.dp).padding(16.dp)) {
                Keyboard(state)
                Gap(12.dp)
                T(
                    when {
                        !repo.hasKeys -> "Searching sample titles. Add your free TMDB and OMDb keys for real ones."
                        state.searching -> "Searching"
                        SearchText.ready(state.query) && state.results.isEmpty() -> "Nothing found"
                        state.results.isNotEmpty() -> "Results"
                        else -> "Type two letters or more"
                    },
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
                val scores = t.scores
                if (scores != null) {
                    val badges = Ratings.badges(scores, Place.Hero)
                    badges.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { pair.forEach { RatingBadge(it) } }
                    }
                }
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

@Composable
private fun GenreBrowser(state: SearchState, repo: CatalogRepository, modifier: Modifier, onOpen: (Title) -> Unit) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Tokens.TileGap)) {
        LazyColumn(
            Modifier.width(168.dp).fillMaxHeight().glass(22.dp),
            state = state.genreList,
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(GenreBrowse.all, key = { it.name }) { g ->
                GenreRow(g, chosen = state.genre?.name == g.name, state.genreFocus(g.name)) { state.genre = g }
            }
        }
        Column(Modifier.weight(1f).fillMaxHeight().glass(22.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val g = state.genre
            if (g == null) {
                T("Pick a genre. You'll get movies and series released in the last 12 months, highest IMDb score first, with titles in your languages included.", 15.sp, color = Tokens.TextSecondary, maxLines = 3)
                return@Column
            }
            val count = state.genreTitles.size
            T(
                when {
                    state.genreLoading && state.genreTotal == 0 -> "Finding ${g.name} titles from the last 12 months"
                    state.genreLoading -> "Getting IMDb scores, ${state.genreDone} of ${state.genreTotal}"
                    count == 0 -> "No ${g.name} titles out in the last 12 months yet"
                    else -> "${g.name}: $count titles from the last 12 months, best IMDb score first"
                },
                15.sp, weight = FontWeight.SemiBold,
            )
            val note = listOfNotNull(
                if (!repo.hasKeys) "Sample titles. Add your free TMDB and OMDb keys for real ones." else null,
                GenreBrowse.note(g),
            ).joinToString(" ")
            if (note.isNotEmpty()) T(note, 13.sp, color = Tokens.TextSecondary, maxLines = 2)
            if (!state.genreLoading && count > 0) {
                LazyVerticalGrid(
                    columns = GridCells.FixedSize(84.dp),
                    state = state.genreGrid,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 8.dp, horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(Tokens.TileGap),
                    verticalArrangement = Arrangement.spacedBy(Tokens.TileGap),
                ) {
                    gridItems(state.genreTitles, key = { it.key }) { t ->
                        PosterCard(t, repo.region, state.rowFocus(t.key)) { onOpen(t) }
                    }
                }
            }
        }
    }
}

@Composable
private fun GenreRow(g: GenreEntry, chosen: Boolean, focusRequester: FocusRequester, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .tvFocus(12.dp, lift = LIFT_ROW, focusRequester = focusRequester, onClick = onClick)
            .clip(RoundedCornerShape(12.dp))
            .background(if (chosen) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.05f))
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        T(g.name, 15.sp, weight = if (chosen) FontWeight.Bold else FontWeight.Medium)
    }
}

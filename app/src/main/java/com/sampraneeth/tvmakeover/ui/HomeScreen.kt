package com.sampraneeth.tvmakeover.ui

import androidx.compose.foundation.focusGroup
import androidx.activity.compose.BackHandler
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.sampraneeth.tvmakeover.core.EditSession
import com.sampraneeth.tvmakeover.core.HoverText
import com.sampraneeth.tvmakeover.core.RowMemory
import com.sampraneeth.tvmakeover.core.WatchPick
import com.sampraneeth.tvmakeover.core.Wording
import com.sampraneeth.tvmakeover.system.MyLanguage
import com.sampraneeth.tvmakeover.system.WatchNextReader
import com.sampraneeth.tvmakeover.system.VpnState
import com.sampraneeth.tvmakeover.core.WatchNextItem
import com.sampraneeth.tvmakeover.core.HomeApps
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusProperties
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sampraneeth.tvmakeover.core.Greeting
import com.sampraneeth.tvmakeover.core.Place
import com.sampraneeth.tvmakeover.core.Providers
import com.sampraneeth.tvmakeover.core.Ratings
import com.sampraneeth.tvmakeover.core.Title
import com.sampraneeth.tvmakeover.data.HomePicks
import com.sampraneeth.tvmakeover.data.LauncherApp
import com.sampraneeth.tvmakeover.data.Source
import com.sampraneeth.tvmakeover.data.TvInputItem
import com.sampraneeth.tvmakeover.system.SystemActions
import java.util.Calendar
import kotlin.math.roundToInt

/** Where focus should land next on Home. */
enum class HomeTarget { Hero, FirstPoster, Apps, Inputs, Opened }

/**
 * Home is two stops: the top (Tonight's pick and one row) and one press down
 * (your apps, inputs and Trending). [progress] slides between them.
 */
@Composable
fun HomeScreen(
    picks: HomePicks?,
    trending: List<Title>,
    apps: List<LauncherApp>,
    inputs: List<TvInputItem>,
    inputsLoaded: Boolean,
    region: String,
    progress: () -> Float,
    pending: HomeTarget?,
    /** The title whose Details just closed, so focus goes back to its card. */
    openedKey: String?,
    /** True once the remote was used since [pending] was set; then focus isn't moved. */
    userMoved: () -> Boolean,
    onPendingDone: () -> Unit,
    onLowerFocused: (Boolean) -> Unit,
    onOpen: (Title) -> Unit,
    /** New Tonight's pick, row and background from the saved pool. */
    onRefresh: () -> Unit = {},
    /** Opens the Apps page with every app. */
    onAllApps: () -> Unit = {},
    vpn: VpnState = VpnState(on = false, country = null),
    /** Android's Watch Next list (empty until the owner allows it). */
    watchNext: List<WatchNextItem> = emptyList(),
) {
    val context = LocalContext.current
    val openOffer = rememberOfferOpener()
    val hero = remember { FocusRequester() }
    val firstApp = remember { FocusRequester() }
    val allAppsTile = remember { FocusRequester() }
    val editDone = remember { FocusRequester() }
    val editTile = remember { FocusRequester() }
    val prefs = remember { context.getSharedPreferences("launcher", android.content.Context.MODE_PRIVATE) }
    // Your apps row: which apps and in what order (saved on the TV once edited).
    var savedApps by remember { mutableStateOf(HomeApps.decode(prefs.getString(KEY_HOME_APPS, null))) }
    var editingApps by remember { mutableStateOf(false) }
    // While editing, apps keep their place (see EditSession); Done lands back on Edit.
    var editSession by remember { mutableStateOf<EditSession?>(null) }
    var focusEditTile by remember { mutableStateOf(false) }
    // Each row remembers the last item the remote was on.
    var lastPick by remember { mutableStateOf<String?>(null) }
    var lastApp by remember { mutableStateOf<String?>(null) }
    val catalog = LocalCatalog.current
    val myLanguage = remember { MyLanguage.get(context) }
    var playNote by remember { mutableStateOf<String?>(null) }
    val byPackage = remember(apps) { apps.associateBy { it.entry.packageName } }
    val installed = remember(apps) { apps.map { it.entry.packageName } }
    val homeApps = remember(apps, savedApps) { HomeApps.shown(installed, savedApps).mapNotNull { byPackage[it] } }
    val appFocus = remember(homeApps) { homeApps.associate { it.entry.packageName to FocusRequester() } }
    val appTarget = RowMemory.target(lastApp, homeApps.map { it.entry.packageName })?.let { appFocus[it] } ?: firstApp
    fun finishEditing() {
        editingApps = false
        editSession = null
        focusEditTile = true
    }
    BackHandler(enabled = editingApps) { finishEditing() }
    fun saveApps(list: List<String>) {
        savedApps = list
        prefs.edit().putString(KEY_HOME_APPS, HomeApps.encode(list)).apply()
    }
    val firstInput = remember { FocusRequester() }

    val tonight = picks?.tonight
    val row = picks?.row.orEmpty()
    val posterFocus = remember(row) { row.associate { it.key to FocusRequester() } }
    val trendingFocus = remember(trending) { trending.associate { it.key to FocusRequester() } }
    val spare = remember { FocusRequester() } // only used while a row is empty, and never focused then
    val firstPoster = row.firstOrNull()?.let { posterFocus.getValue(it.key) } ?: spare
    // Coming back to the picks lands on the last one the remote was on.
    val pickTarget = RowMemory.target(lastPick, row.map { it.key })?.let { posterFocus[it] } ?: firstPoster
    val firstTrending = trending.firstOrNull()?.let { trendingFocus.getValue(it.key) } ?: spare

    // Focus links only ever point at something on screen: a link to an empty
    // row would crash on the remote press, so it falls back to normal movement.
    val lowerEntry = when {
        editingApps -> editDone
        homeApps.isNotEmpty() -> appTarget
        apps.isNotEmpty() -> allAppsTile
        else -> lowerEntryOf(apps, inputs, trending.isNotEmpty(), firstApp, firstInput, firstTrending)
    }
    // Down from the top (Refresh, Watch on, Details) goes to the first pick, not past it.
    val downToPicks: FocusProperties.() -> Unit = { down = if (row.isNotEmpty()) pickTarget else lowerEntry }
    val upToPoster: FocusProperties.() -> Unit = { up = if (row.isNotEmpty()) pickTarget else FocusRequester.Default }
    val downToLower: FocusProperties.() -> Unit = { down = lowerEntry }
    // A pick: Up goes to Tonight's pick (not the side menu), Down to the lower half.
    val pickMoves: FocusProperties.() -> Unit = {
        down = lowerEntry
        up = if (tonight != null) hero else FocusRequester.Default
    }

    LaunchedEffect(pending, apps.isNotEmpty(), inputsLoaded, tonight?.key) {
        val target = pending ?: return@LaunchedEffect
        if (target == HomeTarget.Inputs && !inputsLoaded) return@LaunchedEffect
        if (target == HomeTarget.Hero && tonight == null) return@LaunchedEffect
        if (userMoved()) {
            // The remote was already used while titles loaded: leave focus where it is.
            onPendingDone()
            return@LaunchedEffect
        }
        val requester = when (target) {
            HomeTarget.Hero -> hero
            HomeTarget.FirstPoster -> if (row.isNotEmpty()) firstPoster else hero
            HomeTarget.Apps -> lowerEntry
            HomeTarget.Inputs -> if (inputs.isNotEmpty()) firstInput else lowerEntry
            HomeTarget.Opened -> openedKey?.let { posterFocus[it] ?: trendingFocus[it] } ?: hero
        }
        // requestFocus can quietly do nothing before the first layout, so try for a few frames.
        repeat(FOCUS_TRIES) {
            withFrameNanos { }
            runCatching { requester.requestFocus() }
        }
        onPendingDone()
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screen = constraints.maxHeight
        // Top stop
        Column(
            Modifier
                .fillMaxSize()
                .offset { IntOffset(0, (-progress() * screen).roundToInt()) }
                .onFocusChanged { if (it.hasFocus) onLowerFocused(false) }
                .padding(start = Tokens.ContentStart, end = Tokens.ContentEnd, top = Tokens.ContentTop, bottom = Tokens.ContentBottom),
        ) {
            val hour = remember(tonight?.key) { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
            T(Greeting.forHour(hour), 22.sp, weight = FontWeight.Bold)
            Gap(14.dp)
            if (tonight == null) {
                T("Finding tonight's pick", 15.sp, color = Tokens.TextSecondary)
            } else {
                T(if (picks.source == Source.Real) "Tonight's pick, top-rated" else "Tonight's pick (sample)", 14.sp, color = Tokens.TextSecondary)
                Gap(6.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    // The pick's own poster, beside its title.
                    Poster(tonight, Modifier.size(96.dp, 144.dp).clip(RoundedCornerShape(10.dp)))
                    Column(Modifier.weight(1f)) {
                        // Refresh sits beside the title: a new pick, row and background.
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            T(tonight.name, 34.sp, weight = FontWeight.ExtraBold, modifier = Modifier.weight(1f, fill = false))
                            IconPill(Glyph.Refresh, "Refresh", properties = downToPicks, info = "A new Tonight's pick, a new row of picks and a new background", onClick = onRefresh)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            metaLine(tonight).forEach { T(it, 15.sp, color = Tokens.TextSecondary) }
                        }
                        LanguageLines(tonight)
                        Gap(8.dp)
                        if (tonight.scores != null) {
                            // Wraps to a second line rather than cutting a badge (a Metacritic 100 too).
                            ScoreBadges(tonight)
                            Gap(10.dp)
                        }
                        // Two services: the VPN's country first when it's known, then this TV's,
                        // and a service with my language first (from the saved audio list, no lookups).
                        val countries = WatchPick.countryOrder(region, vpn.on, vpn.country)
                        val offers = remember(tonight.key, countries, myLanguage) {
                            WatchPick.chips(
                                tonight.offers, countries,
                                canOpen = { Providers.forId(it.providerId)?.packageName != null },
                                hasLanguage = { c, o -> catalog?.indexHasAudio(tonight, c, o, myLanguage) == true },
                            )
                        }
                        // The row is a focus group, so focusing it lands on its first button
                        // whatever buttons this title has.
                        Row(
                            Modifier.focusRequester(hero).focusGroup(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (offers.isNotEmpty()) T("Watch on", 15.sp, color = Tokens.TextSecondary)
                            offers.forEach { choice ->
                                WatchChip(
                                    choice.offer,
                                    properties = downToPicks,
                                    info = HoverText.chip(
                                        Providers.app(choice.offer).name, choice.country, choice.offer.offer, myLanguage,
                                        catalog?.indexHasAudio(tonight, choice.country, choice.offer, myLanguage) == true,
                                    ),
                                ) { openOffer(tonight, choice.offer, choice.country) }
                            }
                            PillButton("Details", null, properties = downToPicks) { onOpen(tonight) }
                        }
                    }
                    // Home's right side: one line per country (flag, hyphen, logos).
                    Column(Modifier.width(232.dp).padding(top = 4.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        VpnLine(vpn)
                        WhereToWatchList(tonight, first = vpn.country.takeIf { vpn.on })
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SectionTitle("Picks for you", "New each start or Refresh. IMDb 7.5+, top rated first")
                    sourceNote(picks?.source, catalog?.online() != false)?.let { T(it, 12.sp, color = Tokens.Amber, maxLines = 1) }
                }
                PillButton("Your apps, inputs and Trending", Glyph.ChevronDown, properties = downToLower) {
                    runCatching { lowerEntry.requestFocus() }
                }
            }
            ScrollRow(spacing = 22.dp, vertical = 16.dp) {
                row.forEach { t ->
                    PosterCard(t, region, focusRequester = posterFocus[t.key], properties = pickMoves, onFocus = { if (it) lastPick = t.key }) { onOpen(t) }
                }
            }
        }

        // One press down (scrolls when Continue watching or editing makes it taller than the screen)
        Column(
            Modifier
                .fillMaxSize()
                .offset { IntOffset(0, ((1f - progress()) * screen).roundToInt()) }
                .onFocusChanged { if (it.hasFocus) onLowerFocused(true) }
                .verticalScroll(rememberScrollState())
                .padding(start = Tokens.ContentStart, end = Tokens.ContentEnd, top = Tokens.ContentTop, bottom = Tokens.ContentBottom),
        ) {
            PageTitle("Home", "Your apps, inputs and what's trending")
            Gap(14.dp)
            SectionTitle("Your apps")
            if (apps.isEmpty()) {
                Gap(8.dp)
                T("Loading your apps", 14.sp, color = Tokens.TextSecondary)
                Gap(8.dp)
            } else if (editingApps) {
                val session = editSession ?: EditSession.start(installed, savedApps).also { editSession = it }
                EditAppsRow(
                    session = session,
                    byPackage = byPackage,
                    done = editDone,
                    upTo = upToPoster,
                    onChange = {
                        editSession = it
                        saveApps(it.saved)
                    },
                    onDone = ::finishEditing,
                )
                LaunchedEffect(Unit) {
                    repeat(FOCUS_TRIES) {
                        withFrameNanos { }
                        runCatching { editDone.requestFocus() }
                    }
                }
            } else {
                if (focusEditTile) {
                    // The Edit tile exists only now, after Done: focus it once it's laid out.
                    LaunchedEffect(Unit) {
                        repeat(FOCUS_TRIES) {
                            withFrameNanos { }
                            runCatching { editTile.requestFocus() }
                        }
                        focusEditTile = false
                    }
                }
                ScrollRow(spacing = Tokens.TileGap, vertical = 14.dp) {
                    homeApps.forEachIndexed { i, app ->
                        val pkg = app.entry.packageName
                        AppTile(
                            app,
                            Modifier.size(116.dp, 72.dp).then(if (i == 0) Modifier.focusRequester(firstApp) else Modifier),
                            focusRequester = appFocus[pkg],
                            properties = upToPoster,
                            onFocus = { if (it) lastApp = pkg },
                        ) { SystemActions.launchApp(context, pkg) }
                    }
                    IconTile(Glyph.Apps, "All apps", Modifier.size(116.dp, 72.dp), focusRequester = allAppsTile, properties = upToPoster, info = "Every app on this TV, extras and the Play Store", onClick = onAllApps)
                    PlayStoreTile(byPackage[HomeApps.PLAY_STORE], Modifier.size(116.dp, 72.dp), properties = upToPoster) {
                        playNote = if (SystemActions.launchApp(context, HomeApps.PLAY_STORE, quiet = true)) null else "The Play Store didn't open on this TV."
                    }
                    IconTile(Glyph.Edit, "Edit", Modifier.size(116.dp, 72.dp), focusRequester = editTile, properties = upToPoster, info = "Choose and order the apps on Home") {
                        editSession = EditSession.start(installed, savedApps)
                        editingApps = true
                    }
                }
                playNote?.let { T(it, 12.sp, color = Tokens.Amber) }
            }
            if (watchNext.isNotEmpty()) {
                SectionTitle("Continue watching", "From apps that share it with Android TV")
                ScrollRow(spacing = Tokens.TileGap, vertical = 14.dp) {
                    watchNext.forEach { item ->
                        val app = byPackage[item.packageName]
                        WatchNextCard(item, app?.entry?.label, app?.icon) { WatchNextReader.open(context, item) }
                    }
                }
            }
            SectionTitle("Inputs")
            if (inputs.isEmpty()) {
                Gap(8.dp)
                T(if (inputsLoaded) "This TV didn't list any inputs to the launcher." else "Loading inputs", 14.sp, color = Tokens.TextSecondary)
                Gap(8.dp)
            } else {
                ScrollRow(spacing = Tokens.TileGap, vertical = 14.dp) {
                    inputs.forEachIndexed { i, input ->
                        InputTile(
                            input,
                            Modifier.width(186.dp),
                            focusRequester = if (i == 0) firstInput else null,
                            properties = if (apps.isEmpty()) upToPoster else null,
                        ) { SystemActions.switchInput(context, input.id) }
                    }
                }
            }
            SectionTitle("Trending this week", "From TMDB. Same for everyone, not personal")
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(Tokens.TileGap),
            ) {
                trending.forEach { t ->
                    TrendingCard(
                        t,
                        Modifier.weight(1f),
                        focusRequester = trendingFocus[t.key],
                        properties = if (apps.isEmpty() && inputs.isEmpty()) upToPoster else null,
                    ) { onOpen(t) }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun sourceNote(source: Source?, online: Boolean): String? = when (source) {
    Source.NoKeys -> "Sample titles. Add your free TMDB and OMDb keys to see real ones."
    Source.Offline -> Wording.samples(online)
    else -> null
}

private const val KEY_HOME_APPS = "home_apps"
private const val FOCUS_TRIES = 3

/** Room for the focus lift and ring inside rows that clip. */
private const val EDGE = 14

private fun lowerEntryOf(
    apps: List<LauncherApp>,
    inputs: List<TvInputItem>,
    hasTrending: Boolean,
    firstApp: FocusRequester,
    firstInput: FocusRequester,
    firstTrending: FocusRequester,
): FocusRequester = when {
    apps.isNotEmpty() -> firstApp
    inputs.isNotEmpty() -> firstInput
    hasTrending -> firstTrending
    else -> FocusRequester.Default
}

/**
 * A short row that keeps every item composed (unlike a lazy row), so focus links
 * like "down goes to the first app" always point at something that exists.
 * The padding leaves room for the focus lift and ring.
 */
@Composable
fun ScrollRow(spacing: Dp, vertical: Dp, content: @Composable RowScope.() -> Unit) {
    val scroll = rememberScrollState()
    Row(
        Modifier
            // As wide as the page plus the ring's room on both sides, so a tile at
            // the right isn't cut by a hard edge; it fades out while more is to the right.
            .layout { m, c ->
                val edge = EDGE.dp.roundToPx()
                val w = if (c.hasBoundedWidth) c.maxWidth + 2 * edge else c.maxWidth
                val p = m.measure(c.copy(minWidth = 0, maxWidth = w))
                layout(c.maxWidth, p.height) { p.place(-edge, 0) }
            }
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                if (scroll.value < scroll.maxValue) {
                    val fade = FADE.dp.toPx()
                    drawRect(
                        Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = size.width - fade, endX = size.width),
                        topLeft = Offset(size.width - fade, 0f),
                        size = Size(fade, size.height),
                        blendMode = BlendMode.DstIn,
                    )
                }
            }
            .horizontalScroll(scroll)
            .padding(horizontal = EDGE.dp, vertical = vertical),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

private const val FADE = 28

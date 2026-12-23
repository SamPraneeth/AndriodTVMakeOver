package com.sampraneeth.tvmakeover.ui

import android.content.Context
import android.provider.Settings
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import com.sampraneeth.tvmakeover.system.WatchNextReader
import com.sampraneeth.tvmakeover.system.VpnWatcher
import com.sampraneeth.tvmakeover.core.WatchNextItem
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import com.sampraneeth.tvmakeover.core.BackAction
import com.sampraneeth.tvmakeover.core.BackPolicy
import com.sampraneeth.tvmakeover.core.Page
import com.sampraneeth.tvmakeover.core.ScreenFit
import com.sampraneeth.tvmakeover.core.Title
import com.sampraneeth.tvmakeover.data.AppRepository
import com.sampraneeth.tvmakeover.data.Backdrop
import com.sampraneeth.tvmakeover.data.BackdropRenderer
import com.sampraneeth.tvmakeover.data.CatalogRepository
import com.sampraneeth.tvmakeover.data.HomePicks
import com.sampraneeth.tvmakeover.data.TvInputItem
import com.sampraneeth.tvmakeover.data.TvInputs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withContext
import kotlin.random.Random

/** False while another app is in front, so timers stop waking the TV. */
val LocalResumed = compositionLocalOf<State<Boolean>> { mutableStateOf(true) }

/**
 * The whole launcher. [freshStart] goes up each time the TV comes back on (or
 * the launcher starts), which picks a new Tonight's pick, new rows and a new
 * background. [homePressed] goes up when Home is pressed while it's open.
 */
@Composable
fun LauncherRoot(
    repo: AppRepository,
    catalog: CatalogRepository,
    resumed: State<Boolean>,
    freshStart: Int,
    homePressed: Int,
) {
    // Draw the 960 x 540 dp design at whatever size the TV reports, so nothing
    // runs off the edge, then keep content inside safe margins (see Tokens).
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val system = LocalDensity.current
        val fit = Density(ScreenFit.density(constraints.maxWidth), ScreenFit.fontScale(system.fontScale))
        CompositionLocalProvider(LocalDensity provides fit) {
            Launcher(repo, catalog, resumed, freshStart, homePressed)
        }
    }
}

@Composable
private fun Launcher(repo: AppRepository, catalog: CatalogRepository, resumed: State<Boolean>, freshStart: Int, homePressed: Int) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("launcher", Context.MODE_PRIVATE) }
    var solid by remember { mutableStateOf(prefs.getBoolean(KEY_SOLID, false)) }
    val reduce = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val holding = remember { mutableStateOf(false) }

    val apps by repo.apps.collectAsState()
    val inputs by produceState<List<TvInputItem>?>(null) {
        suspend fun reload() {
            value = withContext(Dispatchers.IO) { TvInputs.load(context) }
        }
        reload()
        // Keep input states (Ready, Asleep, Off) and names current while the launcher is open.
        val changes = Channel<Unit>(Channel.CONFLATED)
        val callback = TvInputs.watch(context) { changes.trySend(Unit) }
        try {
            for (ignored in changes) reload()
        } finally {
            TvInputs.unwatch(context, callback)
        }
    }

    // New picks, trending and background on every fresh start.
    // The Refresh button on Home: new picks and a new background, from the saved pool.
    var refreshes by remember { mutableIntStateOf(0) }
    var backgroundIndex by remember { mutableIntStateOf(Random.nextInt(BackdropRenderer.COUNT)) }
    LaunchedEffect(freshStart, refreshes) {
        if (freshStart > 0 || refreshes > 0) {
            backgroundIndex = (backgroundIndex + 1 + Random.nextInt(BackdropRenderer.COUNT - 1)) % BackdropRenderer.COUNT
        }
    }
    val backdrop by produceState<Backdrop?>(null, backgroundIndex) {
        value = withContext(Dispatchers.Default) { BackdropRenderer.get(backgroundIndex) }
    }
    val picks by produceState<HomePicks?>(null, freshStart, refreshes) {
        // On Refresh, leave out what's on screen now so every title changes.
        val showing = value?.let { listOfNotNull(it.tonight) + it.row }?.map { it.key }?.toSet().orEmpty()
        value = catalog.homePicks(exclude = if (refreshes > 0) showing else emptySet())
    }
    val trendingRaw by produceState<List<Title>>(emptyList(), freshStart) { value = catalog.trending() }
    // A new copy of IMDb's file: Home shows its scores without a restart (same titles, new scores).
    val imdbVersion by catalog.imdbVersion.collectAsState()
    val shownPicks by produceState(picks, picks, imdbVersion) {
        val rescored = picks?.let { catalog.rescore(it) }
        value = rescored
        // Rotten Tomatoes and Metacritic for what's on screen only.
        if (rescored != null) value = catalog.fillScores(rescored)
    }
    val trending by produceState(trendingRaw, trendingRaw, imdbVersion) { value = catalog.rescore(trendingRaw) }
    // VPN line and Continue watching: looked at again each time the launcher comes to the front.
    val appContext = LocalContext.current.applicationContext
    val isResumed = resumed.value
    LaunchedEffect(isResumed) {
        if (isResumed) {
            VpnWatcher.start(appContext)
            // A few more pages of the saved audio list, if today's and this month's allowance has room.
            catalog.startAudioIndex()
            // IMDb's ratings file, at most once a day, a minute from now.
            catalog.startImdbRefresh()
        }
    }
    val vpn by VpnWatcher.state.collectAsState()
    val watchNext by produceState(emptyList<WatchNextItem>(), isResumed, freshStart) {
        if (isResumed) value = withContext(Dispatchers.IO) { WatchNextReader.load(appContext) }
    }

    var page by remember { mutableStateOf(Page.Home) }
    var nav by remember { mutableStateOf(NavItem.Home) }
    var homeLower by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<HomeTarget?>(HomeTarget.Hero) }
    var details by remember { mutableStateOf<Title?>(null) }
    var openedKey by remember { mutableStateOf<String?>(null) }
    val userMoved = remember { mutableStateOf(false) }
    var detailsFrom by remember { mutableStateOf(Page.Home) }
    var focusSearchKeys by remember { mutableStateOf(false) }
    /** Bumped when Apps or Settings opens from the side menu: the page focuses its first item. */
    var pageFocus by remember { mutableIntStateOf(0) }
    val search = remember { SearchState() }
    val progress by animateFloatAsState(
        if (homeLower) 1f else 0f,
        tween(if (reduce) 0 else Tokens.FADE_MS, easing = Tokens.Ease),
        label = "home",
    )

    fun goHome(target: HomeTarget) {
        page = Page.Home
        details = null
        homeLower = target == HomeTarget.Inputs || target == HomeTarget.Apps
        userMoved.value = false
        pending = target
    }

    fun open(t: Title) {
        detailsFrom = if (page == Page.Details) detailsFrom else page
        openedKey = t.key
        details = t
        page = Page.Details
    }

    fun closeDetails() {
        details = null
        when (detailsFrom) {
            Page.Search -> {
                page = Page.Search
                focusSearchKeys = true
            }
            else -> {
                val lower = homeLower
                goHome(HomeTarget.Opened)
                homeLower = lower
            }
        }
    }

    LaunchedEffect(homePressed) {
        if (homePressed > 0) {
            nav = NavItem.Home
            goHome(HomeTarget.Hero)
        }
    }
    LaunchedEffect(freshStart) {
        if (freshStart > 0 && page == Page.Home) {
            userMoved.value = false
            pending = HomeTarget.Hero
        }
    }

    // Back never closes the launcher: Details goes back to where it came from,
    // other pages go Home, then to the top of Home.
    BackHandler {
        when (BackPolicy.onBack(page, homeLower)) {
            BackAction.CloseDetails -> closeDetails()
            BackAction.GoHome -> {
                nav = NavItem.Home
                goHome(HomeTarget.Hero)
            }
            BackAction.ScrollHomeToTop -> {
                nav = NavItem.Home
                // Arrows were pressed to get down here; clear that, or Home would leave focus where it is.
                userMoved.value = false
                pending = HomeTarget.FirstPoster
            }
            BackAction.StayOnHome, BackAction.Exit -> Unit
        }
    }

    val moviePage = page == Page.Home || page == Page.Details
    val hoverInfo = remember { HoverInfoState() }
    val blur = rememberUpdatedState(if (moviePage) backdrop?.blurred else null)

    CompositionLocalProvider(
        LocalMotion provides MotionPrefs(reduce),
        LocalHoldingArrow provides holding,
        LocalSolidPanels provides solid,
        LocalBackdropBlur provides blur,
        LocalResumed provides resumed,
        LocalCatalog provides catalog,
        LocalHoverInfo provides hoverInfo,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .onPreviewKeyEvent { e ->
                    val ne = e.nativeKeyEvent
                    if (ne.keyCode in ARROWS) {
                        holding.value = ne.action == KeyEvent.ACTION_DOWN && ne.repeatCount > 0
                        userMoved.value = true
                    }
                    false
                },
        ) {
            BackgroundLayer(
                showMovie = moviePage,
                backdrop = backdrop,
                homeProgress = { if (page == Page.Details) 1f else progress },
            )
            when (page) {
                Page.Home -> HomeScreen(
                    picks = shownPicks,
                    trending = trending,
                    apps = apps,
                    inputs = inputs.orEmpty(),
                    inputsLoaded = inputs != null,
                    region = catalog.region,
                    progress = { progress },
                    pending = pending,
                    openedKey = openedKey,
                    userMoved = { userMoved.value },
                    onPendingDone = { pending = null },
                    onLowerFocused = { homeLower = it },
                    onOpen = ::open,
                    onRefresh = { refreshes++ },
                    onAllApps = {
                        nav = NavItem.Apps
                        details = null
                        page = Page.Apps
                    },
                    vpn = vpn,
                    watchNext = watchNext,
                )
                Page.Search -> SearchScreen(
                    state = search,
                    repo = catalog,
                    focusKeys = focusSearchKeys,
                    returnKey = openedKey,
                    onFocusDone = { focusSearchKeys = false },
                    onOpen = ::open,
                )
                Page.Details -> details?.let { DetailsScreen(it, catalog.region, catalog, onBack = ::closeDetails) }
                Page.Apps -> AppsScreen(apps, focusFirst = pageFocus)
                Page.Settings -> SettingsScreen(
                    focusFirst = pageFocus,
                    solidPanels = solid,
                    hasKeys = catalog.hasKeys,
                    hasStreamingKey = catalog.hasStreamingKey,
                    onSolidPanels = {
                        solid = it
                        prefs.edit().putBoolean(KEY_SOLID, it).apply()
                    },
                    onInputs = {
                        nav = NavItem.Inputs
                        goHome(HomeTarget.Inputs)
                    },
                )
            }
            Sidebar(
                current = nav,
                onSelect = { item ->
                    nav = item
                    when (item) {
                        NavItem.Home -> goHome(HomeTarget.Hero)
                        NavItem.Inputs -> goHome(HomeTarget.Inputs)
                        else -> {
                            details = null
                            page = item.page
                            // The highlight moves to the page's first item, not left on the side menu.
                            if (item.page == Page.Search) focusSearchKeys = true else pageFocus++
                        }
                    }
                },
                modifier = Modifier.align(Alignment.CenterStart).padding(start = Tokens.RailStart),
            )
            ClockPill(Modifier.align(Alignment.TopEnd).padding(top = Tokens.ContentTop, end = Tokens.ContentEnd))
            // The facts a cut-off name or a bare icon leaves out, at the bottom, inside the safe margin.
            HoverInfoBar(hoverInfo, Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp))
        }
    }
}

private const val KEY_SOLID = "solid_panels"

private val ARROWS = setOf(
    KeyEvent.KEYCODE_DPAD_UP,
    KeyEvent.KEYCODE_DPAD_DOWN,
    KeyEvent.KEYCODE_DPAD_LEFT,
    KeyEvent.KEYCODE_DPAD_RIGHT,
)

package com.sampraneeth.tvmakeover.ui

import androidx.compose.foundation.focusGroup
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
) {
    val context = LocalContext.current
    val hero = remember { FocusRequester() }
    val firstApp = remember { FocusRequester() }
    val firstInput = remember { FocusRequester() }

    val tonight = picks?.tonight
    val row = picks?.row.orEmpty()
    val posterFocus = remember(row) { row.associate { it.key to FocusRequester() } }
    val trendingFocus = remember(trending) { trending.associate { it.key to FocusRequester() } }
    val spare = remember { FocusRequester() } // only used while a row is empty, and never focused then
    val firstPoster = row.firstOrNull()?.let { posterFocus.getValue(it.key) } ?: spare
    val firstTrending = trending.firstOrNull()?.let { trendingFocus.getValue(it.key) } ?: spare

    // Focus links only ever point at something on screen: a link to an empty
    // row would crash on the remote press, so it falls back to normal movement.
    val lowerEntry = lowerEntryOf(apps, inputs, trending.isNotEmpty(), firstApp, firstInput, firstTrending)
    val upToPoster: FocusProperties.() -> Unit = { up = if (row.isNotEmpty()) firstPoster else FocusRequester.Default }
    val downToLower: FocusProperties.() -> Unit = { down = lowerEntry }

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
                        T(tonight.name, 36.sp, weight = FontWeight.ExtraBold, modifier = Modifier.fillMaxWidth(0.85f))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            metaLine(tonight).forEach { T(it, 15.sp, color = Tokens.TextSecondary) }
                        }
                        LanguageLines(tonight)
                        Gap(8.dp)
                        val scores = tonight.scores
                        if (scores != null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Ratings.badges(scores, Place.Hero).forEach { RatingBadge(it) }
                            }
                            Gap(10.dp)
                        }
                        val offers = (tonight.offers[region] ?: tonight.offers["US"]).orEmpty().take(3)
                        // The row is a focus group, so focusing it lands on its first button
                        // whatever buttons this title has.
                        Row(
                            Modifier.focusRequester(hero).focusGroup(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            if (offers.isNotEmpty()) T("Watch on", 15.sp, color = Tokens.TextSecondary)
                            offers.forEach { offer ->
                                WatchChip(offer) { openOffer(context, offer.providerId, offer.providerName) }
                            }
                            PillButton("Details", null) { onOpen(tonight) }
                        }
                        Gap(8.dp)
                        WhereToWatchLine(tonight, perCountry = 3)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    SectionTitle("Picks for you", "New each time the TV starts. IMDb 7.5+, top rated first")
                    sourceNote(picks?.source)?.let { T(it, 12.sp, color = Tokens.Amber, maxLines = 1) }
                }
                PillButton("Your apps, inputs and Trending", Glyph.ChevronDown, properties = downToLower) {
                    runCatching { lowerEntry.requestFocus() }
                }
            }
            ScrollRow(spacing = 22.dp, vertical = 16.dp) {
                row.forEach { t ->
                    PosterCard(t, region, focusRequester = posterFocus[t.key], properties = downToLower) { onOpen(t) }
                }
            }
        }

        // One press down
        Column(
            Modifier
                .fillMaxSize()
                .offset { IntOffset(0, ((1f - progress()) * screen).roundToInt()) }
                .onFocusChanged { if (it.hasFocus) onLowerFocused(true) }
                .padding(start = Tokens.ContentStart, end = Tokens.ContentEnd, top = Tokens.ContentTop, bottom = Tokens.ContentBottom),
        ) {
            PageTitle("Home", "Your apps, inputs and what's trending")
            Gap(14.dp)
            SectionTitle("Your apps")
            if (apps.isEmpty()) {
                Gap(8.dp)
                T("Loading your apps", 14.sp, color = Tokens.TextSecondary)
                Gap(8.dp)
            } else {
                ScrollRow(spacing = Tokens.TileGap, vertical = 14.dp) {
                    apps.take(HOME_APPS).forEachIndexed { i, app ->
                        AppTile(
                            app,
                            Modifier.size(116.dp, 72.dp),
                            focusRequester = if (i == 0) firstApp else null,
                            properties = upToPoster,
                        ) { SystemActions.launchApp(context, app.entry.packageName) }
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

private fun sourceNote(source: Source?): String? = when (source) {
    Source.NoKeys -> "Sample titles. Add your free TMDB and OMDb keys to see real ones."
    Source.Offline -> "Couldn't reach TMDB just now, so these are samples."
    else -> null
}

/** Opens the service's app when it's on the TV; says so when it isn't. */
fun openOffer(context: android.content.Context, providerId: Int, providerName: String) {
    val pkg = Providers.forId(providerId)?.packageName
    if (pkg == null || !SystemActions.launchApp(context, pkg, quiet = true)) {
        android.widget.Toast.makeText(context, "$providerName isn't installed on this TV", android.widget.Toast.LENGTH_SHORT).show()
    }
}

private const val HOME_APPS = 12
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
    Row(
        Modifier
            .offset(x = (-EDGE).dp)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = EDGE.dp, vertical = vertical),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

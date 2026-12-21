package com.sampraneeth.tvmakeover.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.RowScope
import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusProperties
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sampraneeth.tvmakeover.core.Greeting
import com.sampraneeth.tvmakeover.core.Place
import com.sampraneeth.tvmakeover.core.Ratings
import com.sampraneeth.tvmakeover.data.LauncherApp
import com.sampraneeth.tvmakeover.data.SampleMovies
import com.sampraneeth.tvmakeover.data.TvInputItem
import com.sampraneeth.tvmakeover.system.SystemActions
import java.util.Calendar
import kotlin.math.roundToInt

/** Where focus should land next on Home. */
enum class HomeTarget { Hero, FirstPoster, Apps, Inputs }

/**
 * Home is two stops: the top (Tonight's pick and one row) and one press down
 * (your apps, inputs and Trending). [progress] slides between them.
 */
@Composable
fun HomeScreen(
    apps: List<LauncherApp>,
    inputs: List<TvInputItem>,
    inputsLoaded: Boolean,
    progress: () -> Float,
    pending: HomeTarget?,
    onPendingDone: () -> Unit,
    onLowerFocused: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val hero = remember { FocusRequester() }
    val firstPoster = remember { FocusRequester() }
    val firstApp = remember { FocusRequester() }
    val firstInput = remember { FocusRequester() }
    val firstTrending = remember { FocusRequester() }

    val picks = remember { SampleMovies.forYou.filter { Ratings.qualifies(it.scores.imdb, it.votes) }.sortedByDescending { it.scores.imdb } }
    val trending = SampleMovies.trending

    // Focus links only ever point at something on screen: a link to an empty
    // row would crash on the remote press, so it falls back to normal movement.
    val upToPoster: FocusProperties.() -> Unit = { up = if (picks.isNotEmpty()) firstPoster else FocusRequester.Default }
    val downToLower: FocusProperties.() -> Unit = { down = lowerEntryOf(apps, inputs, trending.isNotEmpty(), firstApp, firstInput, firstTrending) }

    val lowerEntry = lowerEntryOf(apps, inputs, trending.isNotEmpty(), firstApp, firstInput, firstTrending)

    LaunchedEffect(pending, apps.isNotEmpty(), inputsLoaded) {
        val target = pending ?: return@LaunchedEffect
        // Wait for inputs before falling back to another row.
        if (target == HomeTarget.Inputs && !inputsLoaded) return@LaunchedEffect
        val requester = when (target) {
            HomeTarget.Hero -> hero
            HomeTarget.FirstPoster -> if (picks.isNotEmpty()) firstPoster else hero
            HomeTarget.Apps -> lowerEntry
            HomeTarget.Inputs -> if (inputs.isNotEmpty()) firstInput else lowerEntry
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
                .padding(start = 104.dp, end = 48.dp, top = 30.dp, bottom = 30.dp),
        ) {
            val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
            T(Greeting.forHour(hour), 22.sp, weight = FontWeight.Bold)
            Gap(36.dp)
            val pick = SampleMovies.tonightsPick
            T("Tonight's pick, top-rated", 14.sp, color = Tokens.TextSecondary)
            T(pick.title, 46.sp, weight = FontWeight.ExtraBold)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 4.dp)) {
                T(pick.year.toString(), 15.sp, color = Tokens.TextSecondary)
                T(pick.genre, 15.sp, color = Tokens.TextSecondary)
                T(pick.runtime, 15.sp, color = Tokens.TextSecondary)
            }
            Gap(10.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                Ratings.badges(pick.scores, Place.Hero).forEach { RatingBadge(it) }
            }
            Gap(14.dp)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                T("Watch on", 15.sp, color = Tokens.TextSecondary)
                SampleMovies.tonightsOffers.forEachIndexed { i, offer ->
                    ServiceChip(offer.service, offer.label, focusRequester = if (i == 0) hero else null) {
                        SystemActions.launchApp(context, offer.service.packageName)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                SectionTitle("Drama and sci-fi for you", "Genres you chose, sorted by IMDb rating", Modifier.weight(1f))
                PillButton("Your apps, inputs and Trending", Glyph.ChevronDown, properties = downToLower) {
                    runCatching { lowerEntry.requestFocus() }
                }
            }
            ScrollRow(spacing = 22.dp, vertical = 16.dp) {
                picks.forEachIndexed { i, movie ->
                    PosterCard(
                        movie,
                        focusRequester = if (i == 0) firstPoster else null,
                        properties = downToLower,
                    ) { SystemActions.launchApp(context, movie.service.packageName) }
                }
            }
        }

        // One press down
        Column(
            Modifier
                .fillMaxSize()
                .offset { IntOffset(0, ((1f - progress()) * screen).roundToInt()) }
                .onFocusChanged { if (it.hasFocus) onLowerFocused(true) }
                .padding(start = 104.dp, end = 48.dp, top = 30.dp),
        ) {
            PageTitle("Home", "Your apps, inputs and what's trending")
            Gap(16.dp)
            SectionTitle("Your apps")
            if (apps.isEmpty()) {
                Gap(8.dp)
                T("Loading your apps", 14.sp, color = Tokens.TextSecondary)
                Gap(8.dp)
            } else {
                ScrollRow(spacing = 14.dp, vertical = 14.dp) {
                    apps.take(HOME_APPS).forEachIndexed { i, app ->
                        AppTile(
                            app,
                            Modifier.size(118.dp, 74.dp),
                            focusRequester = if (i == 0) firstApp else null,
                            properties = upToPoster,
                        ) { SystemActions.launchApp(context, app.entry.packageName) }
                    }
                }
            }
            SectionTitle("Inputs")
            if (inputs.isEmpty()) {
                Gap(8.dp)
                T("This TV didn't list any inputs to the launcher.", 14.sp, color = Tokens.TextSecondary)
                Gap(8.dp)
            } else {
                ScrollRow(spacing = 14.dp, vertical = 14.dp) {
                    inputs.forEachIndexed { i, input ->
                        InputTile(
                            input,
                            Modifier.width(190.dp),
                            focusRequester = if (i == 0) firstInput else null,
                            properties = if (apps.isEmpty()) upToPoster else null,
                        ) { SystemActions.switchInput(context, input.id) }
                    }
                }
            }
            SectionTitle("Trending on IMDb", "Same for everyone, not personal")
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                trending.forEachIndexed { i, movie ->
                    TrendingCard(
                        movie,
                        Modifier.weight(1f),
                        focusRequester = if (i == 0) firstTrending else null,
                        properties = if (apps.isEmpty() && inputs.isEmpty()) upToPoster else null,
                    ) { SystemActions.launchApp(context, movie.service.packageName) }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

private const val HOME_APPS = 12

/**
 * A short row that keeps every item composed (unlike a lazy row), so focus links
 * like "down goes to the first app" always point at something that exists.
 * The padding leaves room for the focus lift and ring.
 */
@Composable
private fun ScrollRow(spacing: Dp, vertical: Dp, content: @Composable RowScope.() -> Unit) {
    Row(
        Modifier
            .offset(x = (-EDGE).dp)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = EDGE.dp, vertical = vertical),
        horizontalArrangement = Arrangement.spacedBy(spacing),
        content = content,
    )
}

private const val FOCUS_TRIES = 3

/** Room for the focus lift, ring and glow inside rows that clip. */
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


package com.sampraneeth.tvmakeover.ui

import com.sampraneeth.tvmakeover.core.HoverText

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusProperties
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import com.sampraneeth.tvmakeover.core.Badge
import com.sampraneeth.tvmakeover.core.CatalogUrls
import com.sampraneeth.tvmakeover.core.Kind
import com.sampraneeth.tvmakeover.core.Place
import com.sampraneeth.tvmakeover.core.Providers
import com.sampraneeth.tvmakeover.core.Ratings
import com.sampraneeth.tvmakeover.core.Regions
import com.sampraneeth.tvmakeover.core.Site
import com.sampraneeth.tvmakeover.core.Title
import com.sampraneeth.tvmakeover.core.TopList
import com.sampraneeth.tvmakeover.core.WatchOffer
import com.sampraneeth.tvmakeover.data.ArtShape
import com.sampraneeth.tvmakeover.data.LauncherApp
import com.sampraneeth.tvmakeover.data.PosterArt
import com.sampraneeth.tvmakeover.data.SampleMovies
import com.sampraneeth.tvmakeover.data.TvInputItem
import com.sampraneeth.tvmakeover.data.rememberImage
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Date

@Composable
fun T(
    text: String,
    size: TextUnit,
    modifier: Modifier = Modifier,
    weight: FontWeight = FontWeight.Medium,
    color: Color = Tokens.Text,
    maxLines: Int = 1,
    mono: Boolean = false,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = TextStyle(
            color = color,
            fontSize = size,
            fontWeight = weight,
            fontFamily = if (mono) FontFamily.Monospace else FontFamily.SansSerif,
            lineHeight = size * 1.25f,
        ),
        overflow = TextOverflow.Ellipsis,
        maxLines = maxLines,
    )
}

@Composable
fun PageTitle(title: String, subtitle: String) {
    Column {
        T(title, 24.sp, weight = FontWeight.Bold)
        T(subtitle, 15.sp, color = Tokens.TextSecondary, modifier = Modifier.padding(top = 2.dp))
    }
}

@Composable
fun SectionTitle(title: String, note: String? = null, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        T(title, 17.sp, weight = FontWeight.SemiBold)
        if (note != null) T(note, 13.sp, color = Tokens.TextSecondary, modifier = Modifier.padding(bottom = 1.dp))
    }
}

/** Clock in the top corner, following the TV's 12 or 24 hour setting. */
@Composable
fun ClockPill(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val format = remember { DateFormat.getTimeInstance(DateFormat.SHORT) }
    val is24 = remember { android.text.format.DateFormat.is24HourFormat(context) }
    var now by remember { mutableStateOf(Date()) }
    val resumed by LocalResumed.current
    LaunchedEffect(resumed) {
        while (resumed) {
            now = Date()
            delay(60_000 - System.currentTimeMillis() % 60_000) // tick on the minute
        }
    }
    val text = if (is24) android.text.format.DateFormat.format("HH:mm", now).toString() else format.format(now)
    Box(modifier.glass(24.dp).padding(horizontal = 16.dp, vertical = 8.dp)) {
        T(text, 15.sp, weight = FontWeight.SemiBold)
    }
}

@Composable
fun RatingMark(site: Site, fraction: Float, size: Dp = 12.dp) {
    Canvas(Modifier.size(size)) {
        when (site) {
            Site.IMDb -> drawStar(Tokens.Star)
            Site.RottenTomatoes -> drawRingMark(Tokens.Tomato, fraction)
            Site.Metacritic -> drawBarsMark(Tokens.Meta)
        }
    }
}

/** A rating badge: our own mark, the site's name in plain text, the score. */
@Composable
fun RatingBadge(badge: Badge) {
    Row(
        Modifier.glass(14.dp, light = true).padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        RatingMark(badge.site, badge.fraction)
        T(badge.site.label, 13.sp)
        T(badge.value, 15.sp, weight = FontWeight.Bold)
    }
}

/** IMDb, Rotten Tomatoes and Metacritic badges, then the IMDb vote count. Wraps instead of cutting a badge. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScoreBadges(title: Title, modifier: Modifier = Modifier) {
    val scores = title.scores ?: return
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Ratings.badges(scores, Place.Hero).forEach { RatingBadge(it) }
        if (scores.imdb != null) {
            TopList.votesText(title.imdbVotes)?.let { v ->
                Box(Modifier.height(28.dp), contentAlignment = Alignment.CenterStart) { T("$v on IMDb", 13.sp, color = Tokens.TextSecondary) }
            }
        }
    }
}

/** Year, genre, length and whether it's a series. */
fun metaLine(t: Title): List<String> = listOfNotNull(t.year?.toString(), t.genres.firstOrNull(), t.runtime, if (t.kind == Kind.Series) "Series" else null)

/** A glass pill button, used for "Your apps, inputs and Trending" and similar. */
@Composable
fun PillButton(
    label: String,
    glyph: Glyph?,
    modifier: Modifier = Modifier,
    white: Boolean = false,
    focusRequester: FocusRequester? = null,
    properties: (FocusProperties.() -> Unit)? = null,
    onFocus: (Boolean) -> Unit = {},
    onClick: () -> Unit,
) {
    val base = modifier.tvFocus(22.dp, focusRequester = focusRequester, properties = properties, onFocus = onFocus, onClick = onClick)
    val styled = if (white) base.clip(RoundedCornerShape(22.dp)).background(Color.White) else base.glass(22.dp)
    Row(
        styled.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val c = if (white) Tokens.Dark else Tokens.Text
        if (glyph != null) Icon(glyph, 14.dp, color = c)
        T(label, 14.sp, weight = FontWeight.SemiBold, color = c)
    }
}

/** A poster: IMDb only, with Rotten Tomatoes added while it has focus. */
@Composable
fun PosterCard(
    title: Title,
    region: String,
    focusRequester: FocusRequester? = null,
    properties: (FocusProperties.() -> Unit)? = null,
    onFocus: (Boolean) -> Unit = {},
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    Column(Modifier.width(84.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier
                .size(84.dp, 126.dp)
                .hoverInfo(HoverText.title(title)) // the full name, year, score, language and story start
                .tvFocus(10.dp, focusRequester = focusRequester, properties = properties, onFocus = {
                    focused = it
                    onFocus(it)
                }, onClick = onClick)
                .clip(RoundedCornerShape(10.dp)),
        ) {
            Poster(title, Modifier.fillMaxSize(), width = 185)
            PosterMarks(title, region, focused)
        }
        T(title.name, 14.sp, weight = FontWeight.SemiBold)
    }
}

/**
 * What sits on a poster: the release year (top left), the first service's logo
 * (top right) and IMDb (bottom left, Rotten Tomatoes added on focus). Kept
 * small and in the corners so the title printed on the poster stays readable.
 */
@Composable
fun BoxScope.PosterMarks(title: Title, region: String, focused: Boolean) {
    title.year?.let { y ->
        Box(Modifier.align(Alignment.TopStart).padding(4.dp).clip(RoundedCornerShape(6.dp)).background(Color(0xB30B1020)).padding(horizontal = 4.dp, vertical = 1.dp)) {
            T(y.toString(), 10.sp, weight = FontWeight.SemiBold)
        }
    }
    val first = (title.offers[region] ?: title.offers["US"]).orEmpty().firstOrNull()
    if (first != null) Box(Modifier.align(Alignment.TopEnd).padding(4.dp)) { ProviderLogo(first, 16.dp) }
    ScoreChips(title, focused, Modifier.align(Alignment.BottomStart).padding(4.dp))
}

/** IMDb on a poster, Rotten Tomatoes added while it has focus. Missing scores show nothing. */
@Composable
fun ScoreChips(title: Title, focused: Boolean, modifier: Modifier = Modifier) {
    val scores = title.scores ?: return
    val badges = Ratings.badges(scores, if (focused) Place.PosterFocused else Place.Poster)
    if (badges.isEmpty()) return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        badges.forEach { b ->
            Row(
                Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xB30B1020)).padding(horizontal = 5.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                RatingMark(b.site, b.fraction, 9.dp)
                T(b.value, 11.sp, weight = FontWeight.Bold)
            }
        }
    }
}

/** The TMDB poster, or drawn art while it loads or when there's none. */
@Composable
fun Poster(title: Title, modifier: Modifier = Modifier, width: Int = 342, nameWhenNoArt: Boolean = title.id >= 0) {
    val url = CatalogUrls.image(title.posterPath, width)
    val image by rememberImage(url)
    Box(modifier) {
        val img = image
        if (img != null) {
            Image(img, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            PosterArtwork(SampleMovies.art(title), Modifier.fillMaxSize())
            if (nameWhenNoArt) T(title.name, 12.sp, weight = FontWeight.Bold, maxLines = 3, modifier = Modifier.padding(8.dp))
        }
    }
}

/** Poster art drawn from simple shapes. Samples only. */
@Composable
fun PosterArtwork(art: PosterArt, modifier: Modifier = Modifier) {
    Canvas(modifier.background(Brush.verticalGradient(listOf(art.top, art.bottom)))) {
        val w = size.width
        val h = size.height
        when (art.shape) {
            ArtShape.Diamond -> {
                drawCircle(art.accent, w * 0.2f, Offset(w * 0.68f, h * 0.27f))
                val p = Path().apply { moveTo(w * 0.42f, h * 0.38f); lineTo(w * 0.62f, h * 0.56f); lineTo(w * 0.42f, h * 0.76f); lineTo(w * 0.22f, h * 0.56f); close() }
                drawPath(p, Color.White.copy(alpha = 0.55f))
            }
            ArtShape.City -> {
                drawCircle(art.accent, w * 0.11f, Offset(w * 0.72f, h * 0.22f))
                listOf(0.0f to 0.62f, 0.15f to 0.7f, 0.42f to 0.48f, 0.62f to 0.62f, 0.8f to 0.55f).forEach { (x, top) ->
                    drawRect(Color(0xFF120E24), Offset(w * x, h * top), Size(w * 0.2f, h * (1 - top)))
                }
            }
            ArtShape.Leaf -> {
                drawCircle(Color.White.copy(alpha = 0.25f), w * 0.36f, Offset(w * 0.5f, h * 0.45f))
                val p = Path().apply {
                    moveTo(w * 0.5f, h * 0.2f)
                    quadraticTo(w * 0.85f, h * 0.45f, w * 0.5f, h * 0.75f)
                    quadraticTo(w * 0.15f, h * 0.45f, w * 0.5f, h * 0.2f)
                }
                drawPath(p, art.accent)
            }
            ArtShape.Sun -> {
                drawCircle(art.accent, w * 0.27f, Offset(w * 0.5f, h * 0.52f))
                drawRect(Color.Black.copy(alpha = 0.25f), Offset(0f, h * 0.7f), Size(w, h * 0.3f))
            }
            ArtShape.Planet -> {
                drawOval(Color.White.copy(alpha = 0.35f), Offset(w * 0.08f, h * 0.4f), Size(w * 0.84f, h * 0.12f))
                drawCircle(art.accent, w * 0.23f, Offset(w * 0.5f, h * 0.46f))
            }
            ArtShape.Hills -> {
                drawCircle(art.accent, w * 0.17f, Offset(w * 0.66f, h * 0.3f))
                drawOval(Color.Black.copy(alpha = 0.3f), Offset(-w * 0.2f, h * 0.68f), Size(w * 1.4f, h * 0.6f))
            }
        }
    }
}

@Composable
fun AppTile(
    app: LauncherApp,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    properties: (FocusProperties.() -> Unit)? = null,
    onFocus: (Boolean) -> Unit = {},
    info: String? = app.entry.label,
    onClick: () -> Unit,
) {
    Column(
        modifier
            .hoverInfo(info)
            .tvFocus(16.dp, focusRequester = focusRequester, properties = properties, onFocus = onFocus, onClick = onClick)
            .glass(16.dp)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        val icon = app.icon
        if (icon != null) {
            Image(icon, contentDescription = null, modifier = Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)))
        } else {
            Box(Modifier.size(30.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFFE6E9F2)), contentAlignment = Alignment.Center) {
                T(app.entry.initial, 15.sp, weight = FontWeight.Bold, color = Tokens.Dark)
            }
        }
        T(app.entry.label, 13.sp, weight = FontWeight.SemiBold)
    }
}

@Composable
fun InputTile(
    input: TvInputItem,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    properties: (FocusProperties.() -> Unit)? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier
            .tvFocus(16.dp, focusRequester = focusRequester, properties = properties, onClick = onClick)
            .glass(16.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            Icon(Glyph.Inputs, 16.dp)
        }
        Column {
            T(input.title, 15.sp, weight = FontWeight.Bold)
            T(input.subtitle, 13.sp, color = Tokens.TextSecondary)
        }
    }
}

@Composable
fun TrendingCard(
    title: Title,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    properties: (FocusProperties.() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val imdb = title.scores?.let { Ratings.badges(it, Place.Row).firstOrNull()?.value }
    Row(
        modifier
            .hoverInfo(HoverText.title(title))
            .tvFocus(16.dp, lift = LIFT_ROW, focusRequester = focusRequester, properties = properties, onClick = onClick)
            .glass(16.dp)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Poster(title, Modifier.size(28.dp, 42.dp).clip(RoundedCornerShape(5.dp)), width = 92)
        Column(Modifier.weight(1f)) {
            T(title.name, 15.sp, weight = FontWeight.Bold)
            val genre = title.genres.firstOrNull() ?: title.kindLabel
            T(if (imdb != null) "$genre, IMDb $imdb" else genre, 13.sp, color = Tokens.TextSecondary)
        }
    }
}

@Composable
fun Toggle(on: Boolean) {
    Box(
        Modifier.size(34.dp, 19.dp).clip(RoundedCornerShape(10.dp)).background(if (on) Color.White else Color.White.copy(alpha = 0.18f)),
        contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
    ) {
        Box(Modifier.padding(2.dp).size(15.dp).clip(CircleShape).background(if (on) Tokens.Dark else Color.White))
    }
}

@Composable
fun Note(glyph: Glyph, text: String, modifier: Modifier = Modifier) {
    Row(
        modifier.glass(16.dp).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(glyph, 15.dp)
        T(text, 14.sp, maxLines = 3)
    }
}

@Composable
fun CodeBox(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(alpha = 0.35f))
            .border(1.dp, Tokens.Edge, RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 8.dp),
    ) { T(text, 12.sp, mono = true, maxLines = 3) }
}

@Composable
fun Gap(h: Dp) = Spacer(Modifier.height(h))

/**
 * A phone code shown big in the middle of the screen, over everything (a popup,
 * so no card or side menu cuts it). OK or Back closes it.
 */
@Composable
fun BigQr(text: String, caption: String, returnTo: FocusRequester? = null, onClose: () -> Unit) {
    val focus = remember { FocusRequester() }
    // Closing puts the highlight back on the small code.
    val close = {
        onClose()
        runCatching { returnTo?.requestFocus() }
        Unit
    }
    androidx.compose.ui.window.Popup(
        alignment = Alignment.Center,
        onDismissRequest = close,
        properties = androidx.compose.ui.window.PopupProperties(focusable = true),
    ) {
        LaunchedEffect(Unit) {
            repeat(3) {
                androidx.compose.runtime.withFrameNanos { }
                runCatching { focus.requestFocus() }
            }
        }
        Column(
            Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xF20B1020))
                .padding(24.dp)
                .focusRequester(focus)
                .tvFocus(24.dp, lift = 1f, onClick = close),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(Modifier.size(300.dp).clip(RoundedCornerShape(12.dp)).background(Color.White).padding(14.dp)) {
                QrCode(text, Modifier.fillMaxSize())
            }
            T(caption, 15.sp, maxLines = 2)
        }
    }
}

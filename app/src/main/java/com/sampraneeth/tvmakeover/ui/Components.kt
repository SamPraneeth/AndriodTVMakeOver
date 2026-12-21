package com.sampraneeth.tvmakeover.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import com.sampraneeth.tvmakeover.core.Badge
import com.sampraneeth.tvmakeover.core.Place
import com.sampraneeth.tvmakeover.core.Ratings
import com.sampraneeth.tvmakeover.core.Site
import com.sampraneeth.tvmakeover.data.ArtShape
import com.sampraneeth.tvmakeover.data.LauncherApp
import com.sampraneeth.tvmakeover.data.PosterArt
import com.sampraneeth.tvmakeover.data.SampleMovie
import com.sampraneeth.tvmakeover.data.Service
import com.sampraneeth.tvmakeover.data.TvInputItem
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

@Composable
fun ServiceLetter(service: Service, size: Dp = 20.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size / 4)).background(service.chip),
        contentAlignment = Alignment.Center,
    ) { T(service.letter, (size.value * 0.5f).sp, weight = FontWeight.Bold, color = Tokens.Dark) }
}

@Composable
fun ServiceChip(
    service: Service,
    label: String,
    focusRequester: FocusRequester? = null,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .tvFocus(20.dp, focusRequester = focusRequester, onClick = onClick)
            .glass(20.dp, light = true)
            .padding(start = 6.dp, end = 12.dp, top = 5.dp, bottom = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ServiceLetter(service)
        T(label, 15.sp, weight = FontWeight.SemiBold)
    }
}

/** A glass pill button, used for "Your apps, inputs and Trending" and similar. */
@Composable
fun PillButton(
    label: String,
    glyph: Glyph?,
    modifier: Modifier = Modifier,
    white: Boolean = false,
    properties: (FocusProperties.() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val base = modifier.tvFocus(22.dp, properties = properties, onClick = onClick)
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

/** A movie poster: IMDb only, with Rotten Tomatoes added while it has focus. */
@Composable
fun PosterCard(
    movie: SampleMovie,
    focusRequester: FocusRequester? = null,
    properties: (FocusProperties.() -> Unit)? = null,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    Column(Modifier.width(84.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier
                .size(84.dp, 126.dp)
                .tvFocus(10.dp, focusRequester = focusRequester, properties = properties, onFocus = { focused = it }, onClick = onClick)
                .clip(RoundedCornerShape(10.dp)),
        ) {
            PosterArtwork(movie.art, Modifier.fillMaxSize())
            Box(Modifier.align(Alignment.TopEnd).padding(6.dp)) { ServiceLetter(movie.service, 18.dp) }
            val place = if (focused) Place.PosterFocused else Place.Poster
            Column(Modifier.align(Alignment.BottomStart).padding(5.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Ratings.badges(movie.scores, place).forEach { b ->
                    Row(
                        Modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xB30B1020)).padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        RatingMark(b.site, b.fraction, 10.dp)
                        T(b.value, 12.sp, weight = FontWeight.Bold)
                    }
                }
            }
        }
        T(movie.title, 14.sp, weight = FontWeight.SemiBold)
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
    onClick: () -> Unit,
) {
    Column(
        modifier
            .tvFocus(16.dp, focusRequester = focusRequester, properties = properties, onClick = onClick)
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
    movie: SampleMovie,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    properties: (FocusProperties.() -> Unit)? = null,
    onClick: () -> Unit,
) {
    val imdb = Ratings.badges(movie.scores, Place.Row).firstOrNull()?.value
    Row(
        modifier
            .tvFocus(16.dp, lift = LIFT_ROW, focusRequester = focusRequester, properties = properties, onClick = onClick)
            .glass(16.dp)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.size(32.dp).clip(CircleShape).background(Brush.linearGradient(listOf(movie.art.top, movie.art.bottom))))
        Column(Modifier.weight(1f)) {
            T(movie.title, 15.sp, weight = FontWeight.Bold)
            T(if (imdb != null) "${movie.genre}, IMDb $imdb" else movie.genre, 13.sp, color = Tokens.TextSecondary)
        }
        ServiceLetter(movie.service, 22.dp)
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

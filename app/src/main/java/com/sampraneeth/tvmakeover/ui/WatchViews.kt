package com.sampraneeth.tvmakeover.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sampraneeth.tvmakeover.core.CatalogUrls
import com.sampraneeth.tvmakeover.core.Regions
import com.sampraneeth.tvmakeover.core.Title
import com.sampraneeth.tvmakeover.core.WatchOffer
import com.sampraneeth.tvmakeover.data.rememberImage

/**
 * The service's official logo from TMDB (watch provider data from JustWatch).
 * While it loads, or if TMDB has none, the service's name is shown instead.
 */
@Composable
fun ProviderLogo(offer: WatchOffer, size: Dp = 22.dp) {
    val logo by rememberImage(CatalogUrls.image(offer.logoPath, 92))
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size / 5)).background(Color(0xFFE9ECF5)),
        contentAlignment = Alignment.Center,
    ) {
        val img = logo
        if (img != null) {
            Image(img, contentDescription = offer.providerName, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            T(offer.providerName, (size.value * 0.22f).sp, weight = FontWeight.Bold, color = Tokens.Dark, maxLines = 2, modifier = Modifier.padding(1.dp))
        }
    }
}

/** "Watch on" chip: the service's logo and how it's offered (Included, Rent, ...). */
@Composable
fun WatchChip(
    offer: WatchOffer,
    focusRequester: FocusRequester? = null,
    properties: (androidx.compose.ui.focus.FocusProperties.() -> Unit)? = null,
    info: String? = null,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .hoverInfo(info)
            .tvFocus(20.dp, focusRequester = focusRequester, properties = properties, onClick = onClick)
            .glass(20.dp, light = true)
            .padding(start = 5.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        ProviderLogo(offer, 24.dp)
        T(offer.offer.label, 14.sp, weight = FontWeight.SemiBold)
    }
}

/** Small flags for India, the US, the UK, Australia and New Zealand, drawn in code. */
@Composable
fun Flag(code: String, modifier: Modifier = Modifier) {
    Canvas(modifier.size(21.dp, 14.dp).clip(RoundedCornerShape(2.dp))) {
        val w = size.width
        val h = size.height
        when (code) {
            "IN" -> {
                drawRect(Color(0xFFFF9933), Offset.Zero, Size(w, h / 3))
                drawRect(Color.White, Offset(0f, h / 3), Size(w, h / 3))
                drawRect(Color(0xFF138808), Offset(0f, 2 * h / 3), Size(w, h / 3))
                drawCircle(Color(0xFF000080), h / 7, Offset(w / 2, h / 2), style = Stroke(h / 18))
            }
            "US" -> {
                val stripe = h / 13
                for (i in 0 until 13) drawRect(if (i % 2 == 0) Color(0xFFB22234) else Color.White, Offset(0f, i * stripe), Size(w, stripe + 0.5f))
                drawRect(Color(0xFF3C3B6E), Offset.Zero, Size(w * 0.42f, stripe * 7))
                for (r in 0 until 3) for (c in 0 until 4) {
                    drawCircle(Color.White, h / 40, Offset(w * 0.06f + c * w * 0.1f, stripe * 1.2f + r * stripe * 2.2f))
                }
            }
            "GB" -> unionJack(w, h)
            "AU" -> {
                drawRect(Color(0xFF00008B))
                clipRect(0f, 0f, w / 2, h / 2) { unionJack(w / 2, h / 2) }
                drawCircle(Color.White, h * 0.11f, Offset(w * 0.25f, h * 0.75f)) // Commonwealth Star
                listOf(0.75f to 0.22f, 0.62f to 0.48f, 0.88f to 0.42f, 0.75f to 0.82f).forEach { (x, y) ->
                    drawCircle(Color.White, h * 0.065f, Offset(w * x, h * y)) // Southern Cross
                }
                drawCircle(Color.White, h * 0.035f, Offset(w * 0.8f, h * 0.58f))
            }
            "NZ" -> {
                drawRect(Color(0xFF00247D))
                clipRect(0f, 0f, w / 2, h / 2) { unionJack(w / 2, h / 2) }
                listOf(0.75f to 0.2f, 0.63f to 0.46f, 0.87f to 0.4f, 0.75f to 0.8f).forEach { (x, y) ->
                    drawCircle(Color.White, h * 0.075f, Offset(w * x, h * y))
                    drawCircle(Color(0xFFCC142B), h * 0.05f, Offset(w * x, h * y)) // red stars, white edge
                }
            }
            else -> drawRect(Color.Gray)
        }
    }
}

/** The UK's flag, also the corner of Australia's and New Zealand's, drawn from the top left. */
private fun DrawScope.unionJack(w: Float, h: Float) {
    drawRect(Color(0xFF012169), Offset.Zero, Size(w, h))
    drawLine(Color.White, Offset.Zero, Offset(w, h), strokeWidth = h * 0.2f)
    drawLine(Color.White, Offset(w, 0f), Offset(0f, h), strokeWidth = h * 0.2f)
    drawLine(Color(0xFFC8102E), Offset.Zero, Offset(w, h), strokeWidth = h * 0.07f)
    drawLine(Color(0xFFC8102E), Offset(w, 0f), Offset(0f, h), strokeWidth = h * 0.07f)
    drawRect(Color.White, Offset(w * 0.42f, 0f), Size(w * 0.16f, h))
    drawRect(Color.White, Offset(0f, h * 0.36f), Size(w, h * 0.28f))
    drawRect(Color(0xFFC8102E), Offset(w * 0.455f, 0f), Size(w * 0.09f, h))
    drawRect(Color(0xFFC8102E), Offset(0f, h * 0.42f), Size(w, h * 0.16f))
}

/** A flag and a hyphen, so the services after it read as that country's. */
@Composable
fun FlagDash(code: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Flag(code)
        T("-", 14.sp, weight = FontWeight.Bold, color = Tokens.TextSecondary)
    }
}

/**
 * Where to watch for Home's right side: one line per country, its flag, a
 * hyphen, then its service logos. Five countries fit.
 */
@Composable
fun WhereToWatchList(title: Title, modifier: Modifier = Modifier, perCountry: Int = 5, first: String? = null) {
    val rows = Regions.rows(title.offers, first)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        T("Where to watch", 13.sp, weight = FontWeight.SemiBold, color = Tokens.TextSecondary)
        if (rows.isEmpty()) {
            T("No streaming information for these countries yet.", 12.sp, color = Tokens.TextSecondary, maxLines = 2)
        }
        rows.forEach { r ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FlagDash(r.code)
                r.offers.take(perCountry).forEach { ProviderLogo(it, 22.dp) }
                if (r.offers.size > perCountry) T("+${r.offers.size - perCountry}", 12.sp, color = Tokens.TextSecondary)
            }
        }
    }
}

/**
 * Compact where-to-watch for Home and Search: a flag, then that country's
 * service logos. Wraps onto a second line rather than running off the edge.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WhereToWatchLine(title: Title, modifier: Modifier = Modifier, perCountry: Int = 4) {
    val rows = Regions.rows(title.offers)
    if (rows.isEmpty()) return
    FlowRow(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        rows.forEach { r ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FlagDash(r.code)
                r.offers.take(perCountry).forEach { ProviderLogo(it, 22.dp) }
                if (r.offers.size > perCountry) T("+${r.offers.size - perCountry}", 12.sp, color = Tokens.TextSecondary)
            }
        }
    }
}

/** Where to watch for Details: each country's flag, and under it one chip per service with its logo. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WhereToWatchPanel(
    title: Title,
    modifier: Modifier = Modifier,
    linksCredit: Boolean = false,
    onPress: ((WatchOffer, String) -> Unit)? = null,
) {
    val rows = Regions.rows(title.offers)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        T("Where to watch", 16.sp, weight = FontWeight.Bold)
        if (rows.isEmpty()) {
            T("No streaming information for India, the US, the UK, Australia or New Zealand yet.", 13.sp, color = Tokens.TextSecondary, maxLines = 2)
        }
        rows.forEach { r ->
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlagDash(r.code)
                    T(r.name, 12.sp, color = Tokens.TextSecondary)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    r.offers.take(8).forEach { o ->
                        // Each service is its own chip; OK opens the title in that app.
                        val press = if (onPress != null) Modifier.tvFocus(14.dp, lift = LIFT_ROW) { onPress(o, r.code) } else Modifier
                        Row(
                            press.clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.08f)).padding(start = 3.dp, end = 10.dp, top = 3.dp, bottom = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            ProviderLogo(o, 20.dp)
                            T(o.offer.label, 12.sp)
                        }
                    }
                }
            }
        }
        T("Where to watch: JustWatch data, via TMDB. Logos belong to each service.", 11.sp, color = Tokens.TextSecondary, maxLines = 2)
        if (linksCredit) T("Links, audio and subtitles: Streaming Availability API by Movie of the Night.", 11.sp, color = Tokens.TextSecondary, maxLines = 2)
    }
}

/** Original language and the languages spoken in it, as TMDB lists them. */
@Composable
fun LanguageLines(title: Title, size: Int = 13) {
    val lines = listOfNotNull(
        com.sampraneeth.tvmakeover.core.Languages.originalLine(title),
        com.sampraneeth.tvmakeover.core.Languages.spokenLine(title),
    )
    if (lines.isEmpty()) return
    T(lines.joinToString("   ·   "), size.sp, color = Tokens.TextSecondary, maxLines = 2)
}

package com.sampraneeth.tvmakeover.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.sampraneeth.tvmakeover.core.CatalogUrls
import com.sampraneeth.tvmakeover.core.DeepLinks
import com.sampraneeth.tvmakeover.core.Languages
import com.sampraneeth.tvmakeover.core.StreamLink
import com.sampraneeth.tvmakeover.core.Place
import com.sampraneeth.tvmakeover.core.Providers
import com.sampraneeth.tvmakeover.core.Ratings
import com.sampraneeth.tvmakeover.core.Title
import com.sampraneeth.tvmakeover.system.MyLanguage
import androidx.compose.runtime.collectAsState
import com.sampraneeth.tvmakeover.system.VpnWatcher
import com.sampraneeth.tvmakeover.core.WatchPick
import com.sampraneeth.tvmakeover.system.SystemActions
import com.sampraneeth.tvmakeover.core.VpnCountry
import com.sampraneeth.tvmakeover.core.Regions
import com.sampraneeth.tvmakeover.data.CatalogRepository

/** A movie or series: scores, plot, where to watch in India, the US and the UK, and the IMDb page as a QR code. */
@Composable
fun DetailsScreen(start: Title, region: String, repo: CatalogRepository, onBack: () -> Unit) {
    val context = LocalContext.current
    var looked by remember(start.key) { mutableStateOf(false) }
    val title by produceState(start, start.key) {
        value = start
        value = repo.enrich(start)
        looked = true
    }
    val back = remember { FocusRequester() }
    val openOffer = rememberOfferOpener()
    // Deep links and audio/subtitle languages, fetched once per title (cached for a week).
    var linksReady by remember(start.key) { mutableStateOf(false) }
    val links by produceState(emptyMap<String, List<StreamLink>>(), start.key) { value = repo.streamLinks(start); linksReady = true }
    LaunchedEffect(start.key) {
        repeat(3) {
            withFrameNanos { }
            runCatching { back.requestFocus() }
        }
    }

    Row(
        Modifier.fillMaxSize().padding(start = Tokens.ContentStart, end = Tokens.ContentEnd, top = Tokens.ContentTop, bottom = Tokens.ContentBottom),
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Column(Modifier.weight(1f)) {
            PillButton("Back", Glyph.Back, focusRequester = back, onClick = onBack)
            Gap(16.dp)
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Poster(title, Modifier.size(110.dp, 165.dp).clip(RoundedCornerShape(12.dp)))
                Column(Modifier.weight(1f)) {
                    T(title.name, 34.sp, weight = FontWeight.ExtraBold, maxLines = 2)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(top = 2.dp)) {
                        metaLine(title).forEach { T(it, 15.sp, color = Tokens.TextSecondary) }
                    }
                    // Audio from every country and service, the owner's language first with where it's offered.
                    val myLanguage = remember { MyLanguage.get(context) }
                    val audioLines = remember(links) {
                        DeepLinks.audioLines(links, myLanguage, Regions.shown + region) { c -> VpnCountry.name(c) + if (c == region) ", no VPN" else "" }
                    }
                    val langLine = audioLines.takeIf { it.isNotEmpty() }
                    if (langLine != null) {
                        Languages.originalLine(title)?.let { T(it, 13.sp, color = Tokens.TextSecondary) }
                        langLine.forEach { T(it, 13.sp, color = if (it.startsWith(myLanguage)) Tokens.Text else Tokens.TextSecondary, maxLines = 2) }
                    } else {
                        LanguageLines(title)
                    }
                    Gap(10.dp)
                    val scores = title.scores
                    if (scores != null) {
                        // Wraps to a second line rather than cutting the last badge.
                        ScoreBadges(title)
                    } else {
                        T(if (!looked) "Looking up scores" else repo.scoreNote(title), 13.sp, color = Tokens.TextSecondary)
                    }
                    Gap(10.dp)
                    T(title.overview.ifBlank { "No plot summary yet." }, 15.sp, maxLines = 3)
                    if (langLine == null) T("Dubbed or subtitled versions depend on each service; TMDB doesn't list them.", 11.sp, color = Tokens.TextSecondary)
                }
            }
            Gap(16.dp)
            // The main button: a service with my language first, in the VPN's country when it's on and
            // known, then this TV's, then any country (a film listed only in India still gets one).
            val vpn by VpnWatcher.state.collectAsState()
            val myLanguage = remember { MyLanguage.get(context) }
            val choice = remember(title, links, vpn, myLanguage) {
                WatchPick.choose(
                    title.offers, WatchPick.countryOrder(region, vpn.on, vpn.country),
                    canOpen = { Providers.forId(it.providerId)?.packageName != null },
                    hasLanguage = { c, o ->
                        DeepLinks.find(links, c, o, myLanguage)?.audios?.any { it.equals(myLanguage, ignoreCase = true) } == true ||
                            repo.indexHasAudio(title, c, o, myLanguage)
                    },
                )
            }
            val offer = choice?.offer
            if (offer != null) {
                // No service lists my language: offer the app's own search, worded as a search.
                val search = DeepLinks.needsSearch(links, myLanguage, Languages.name(title.language))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    PillButton("Open in ${Providers.app(offer).name}", null, white = true) { openOffer(title, offer, choice.country) }
                    val pkg = Providers.forId(offer.providerId)?.packageName
                    if (search && linksReady && pkg != null) {
                        PillButton("Look for $myLanguage on ${Providers.app(offer).name}", null) {
                            SystemActions.searchInApp(context, pkg, "${title.name} $myLanguage")
                        }
                    }
                }
                Gap(16.dp)
            }
        }
        // Right side: the IMDb QR code, then where to watch (scrolls if a title is on many services).
        // The top space is inside the scroll, so scrolled content moves up into it
        // rather than being cut at a line under the Back button.
        Column(
            Modifier.width(280.dp).verticalScroll(rememberScrollState()).padding(top = 56.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            val page = CatalogUrls.imdbPage(title.imdbId)
            if (page != null) ImdbQrCard(page)
            WhereToWatchPanel(
                title,
                Modifier.fillMaxWidth().glass(20.dp).padding(14.dp),
                linksCredit = links.isNotEmpty(),
                onPress = { offer, code -> openOffer(title, offer, code) },
            )
        }
    }
}

/** The IMDb page as a QR code for the phone. OK shows it big in the middle of the screen, over everything. */
@Composable
fun ImdbQrCard(url: String, modifier: Modifier = Modifier) {
    var big by remember { mutableStateOf(false) }
    val small = remember { FocusRequester() }
    if (big) BigQr(url, "IMDb page. Scan with your phone's camera. OK or Back closes it.", returnTo = small) { big = false }
    Row(
        modifier.zIndex(2f).fillMaxWidth().glass(16.dp).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier
                .size(64.dp)
                .tvFocus(8.dp, lift = 1f, focusRequester = small) { big = true }
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White)
                .padding(4.dp),
        ) { QrCode(url, Modifier.fillMaxSize()) }
        T("IMDb page on your phone. OK shows it big.", 13.sp, maxLines = 4)
    }
}

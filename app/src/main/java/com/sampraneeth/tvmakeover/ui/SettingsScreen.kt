package com.sampraneeth.tvmakeover.ui

import android.app.ActivityManager
import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.sampraneeth.tvmakeover.core.ImdbRatings
import com.sampraneeth.tvmakeover.core.MacCommands
import com.sampraneeth.tvmakeover.core.Memory
import com.sampraneeth.tvmakeover.system.CrashLog
import com.sampraneeth.tvmakeover.system.WatchNextReader
import com.sampraneeth.tvmakeover.system.MyLanguage
import com.sampraneeth.tvmakeover.system.VpnWatcher
import com.sampraneeth.tvmakeover.core.VpnCountry
import com.sampraneeth.tvmakeover.system.HelperStatus
import com.sampraneeth.tvmakeover.core.HomeHelper
import com.sampraneeth.tvmakeover.system.HomeButtonService
import com.sampraneeth.tvmakeover.system.SystemActions
import kotlinx.coroutines.delay

@Composable
fun SettingsScreen(solidPanels: Boolean, hasKeys: Boolean, hasStreamingKey: Boolean, onSolidPanels: (Boolean) -> Unit, onInputs: () -> Unit) {
    val context = LocalContext.current
    Row(
        Modifier.fillMaxSize().padding(start = Tokens.ContentStart, end = Tokens.ContentEnd, top = Tokens.ContentTop, bottom = Tokens.ContentBottom),
        horizontalArrangement = Arrangement.spacedBy(Tokens.TileGap),
    ) {
        Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
            PageTitle("Settings", "Smooth, light and easy to undo.")
            Gap(16.dp)
            SectionTitle("Android settings")
            Gap(10.dp)
            Column(verticalArrangement = Arrangement.spacedBy(Tokens.TileGap)) {
                Row(horizontalArrangement = Arrangement.spacedBy(Tokens.TileGap)) {
                    Shortcut(Glyph.Picture, "Picture", Modifier.weight(1f)) { SystemActions.openPicture(context) }
                    Shortcut(Glyph.Sound, "Sound", Modifier.weight(1f)) { SystemActions.openSound(context) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Tokens.TileGap)) {
                    Shortcut(Glyph.Wifi, "Wi-Fi", Modifier.weight(1f)) { SystemActions.openWifi(context) }
                    Shortcut(Glyph.Inputs, "Inputs", Modifier.weight(1f), external = false, onClick = onInputs)
                }
            }
            Gap(16.dp)
            Column(Modifier.fillMaxWidth().glass(18.dp).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                T("Home screen", 16.sp, weight = FontWeight.Bold)
                HomeButtonRow()
                Row(
                    Modifier
                        .fillMaxWidth()
                        .tvFocus(12.dp, lift = LIFT_ROW) { onSolidPanels(!solidPanels) }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        T("Glass panels", 15.sp, weight = FontWeight.SemiBold)
                        T("Off uses solid panels, if the TV feels slow.", 13.sp, color = Tokens.TextSecondary)
                    }
                    Toggle(on = !solidPanels)
                }
                VpnCountryRow()
                MyLanguageRow()
                ImdbFileRow()
                ContinueWatchingRow()
            }
            Gap(12.dp)
            AboutData(hasKeys, hasStreamingKey)
        }

        // Scrolls if a TV with large text needs more room, so nothing is cut off at the edge.
        Column(
            Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MemoryCard()
            Note(Glyph.Chip, "We can't add memory. It's fixed, so we make room by turning extras off.", Modifier.fillMaxWidth())
            GoBackCard()
        }
    }
}

/**
 * The Home button helper's state. Turning it on happens in the TV's own
 * Accessibility settings (the owner's step); here it can be paused.
 */
@Composable
private fun HomeButtonRow() {
    val context = LocalContext.current
    val resumed by LocalResumed.current
    val enabledOnTv = remember(resumed) { HomeButtonService.isEnabledOnTv(context) }
    var on by remember { mutableStateOf(HomeButtonService.isTurnedOn(context)) }
    if (!enabledOnTv) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            T("Home button: goes to Google TV", 15.sp, weight = FontWeight.SemiBold)
            T("To send it here, turn on TV Makeover Home button in the TV's Accessibility settings.", 13.sp, color = Tokens.TextSecondary, maxLines = 2)
            PillButton("Open Accessibility", Glyph.LinkOut) { HomeButtonService.openAccessibilitySettings(context) }
        }
        HelperStatusLines(enabledOnTv = false, paused = !on)
    } else {
        Row(
            Modifier
                .fillMaxWidth()
                .tvFocus(12.dp, lift = LIFT_ROW) {
                    on = !on
                    HomeButtonService.setTurnedOn(context, on)
                }
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                T("Home button opens TV Makeover", 15.sp, weight = FontWeight.SemiBold)
                T(if (on) "On. Google TV's home flashes for a moment first." else "Paused: Home goes to Google TV.", 13.sp, color = Tokens.TextSecondary)
            }
            Toggle(on = on)
        }
        HelperStatusLines(enabledOnTv = true, paused = !on)
    }
}

/**
 * The helper's live state, refreshed every second, so a photo of this page
 * shows why Home did what it did: connected or not, paused, standing down
 * after a crash, the last Google home screen seen and the last decision.
 */
@Composable
private fun HelperStatusLines(enabledOnTv: Boolean, paused: Boolean) {
    val context = LocalContext.current
    var tick by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            tick++
        }
    }
    val lines = remember(tick, enabledOnTv, paused) {
        val crashAt = CrashLog.lastCrashAt(context)
        val standDown = HomeHelper.recentlyCrashed(crashAt, System.currentTimeMillis())
        listOfNotNull(
            "Turned on in the TV's Accessibility settings: ${if (enabledOnTv) "yes" else "no"}",
            "Helper running: ${if (HelperStatus.connected) "yes, since ${HelperStatus.clock(HelperStatus.connectedAt)}" else "no"}",
            "Google home screens it watches: ${HelperStatus.homeScreens.size.takeIf { HelperStatus.connected }?.toString() ?: "-"}",
            "Paused here: ${if (paused) "yes" else "no"}",
            "Standing down after a crash: ${if (standDown) "until ${HelperStatus.clock(crashAt + HomeHelper.STAND_DOWN_MS)}" else "no"}",
            "Last Google TV screen seen: ${if (HelperStatus.lastEventAt == 0L) "none yet" else "${HelperStatus.clock(HelperStatus.lastEventAt)}, ${HelperStatus.lastEvent.substringAfterLast('.')}"}",
            "Last decision: ${if (HelperStatus.lastDecisionAt == 0L) "none yet" else "${HelperStatus.clock(HelperStatus.lastDecisionAt)}, ${HelperStatus.lastDecision}"}",
            HelperStatus.lastOpenError?.let { "Last open error: $it" },
        )
    }
    Column(Modifier.padding(start = 6.dp, top = 4.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        lines.forEach { T(it, 11.sp, color = Tokens.TextSecondary, maxLines = 2) }
        // On in Accessibility but not running after a few seconds: on TCL TVs this
        // was the TV blocking TV Makeover from starting on its own (auto start).
        if (enabledOnTv && !HelperStatus.connected && tick >= NOT_RUNNING_AFTER_S) {
            T(
                "The helper is on but not running. The TV may be blocking TV Makeover from starting on its own. " +
                    "From the Mac: adb shell cmd appops set com.sampraneeth.tvmakeover APP_AUTO_START allow, then turn the helper off and on in Accessibility. " +
                    "Details: \"If Home doesn't open TV Makeover\" in docs/launcher-mvp.md.",
                11.sp, color = Tokens.Amber, maxLines = 5,
            )
        }
    }
}

/** Where the movie data comes from, as TMDB's terms ask, and whether the keys are in. */
@Composable
private fun AboutData(hasKeys: Boolean, hasStreamingKey: Boolean) {
    val density = LocalDensity.current
    val context = LocalContext.current
    val screenDp = context.resources.configuration.screenWidthDp
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        T(if (hasKeys) "Movie data: on (TMDB and OMDb keys added)" else "Movie data: sample titles (no TMDB and OMDb keys yet)", 13.sp, weight = FontWeight.SemiBold, maxLines = 2)
        T("This product uses the TMDB API but is not endorsed or certified by TMDB. Scores from OMDb. Where to watch: JustWatch data, via TMDB.", 12.sp, color = Tokens.TextSecondary, maxLines = 3)
        T(
            if (hasStreamingKey) "Open in the app: on. Links, audio and subtitles from the Streaming Availability API by Movie of the Night."
            else "Open in the app: off (no Streaming Availability key). Services open their app's home.",
            12.sp, color = Tokens.TextSecondary, maxLines = 3,
        )
        val crash = remember { CrashLog.last(context) }
        if (crash != null) T("Last crash: " + crash.lines().take(2).joinToString(", "), 12.sp, color = Tokens.Amber, maxLines = 2)
        T("Screen: $screenDp dp wide, drawn at ${"%.2f".format(density.density)}x to fit.", 12.sp, color = Tokens.TextSecondary)
    }
}

@Composable
private fun Shortcut(glyph: Glyph, label: String, modifier: Modifier, external: Boolean = true, onClick: () -> Unit) {
    Row(
        modifier.height(46.dp).tvFocus(16.dp, onClick = onClick).glass(16.dp).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(glyph, 16.dp)
        T(label, 16.sp, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        if (external) Icon(Glyph.LinkOut, 11.dp, color = Tokens.TextSecondary)
    }
}

@Composable
private fun MemoryCard() {
    val context = LocalContext.current
    var percent by remember { mutableIntStateOf(-1) }
    val resumed by LocalResumed.current
    LaunchedEffect(resumed) {
        if (!resumed) return@LaunchedEffect
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        while (true) {
            val info = ActivityManager.MemoryInfo()
            am.getMemoryInfo(info)
            percent = Memory.percentUsed(info.totalMem, info.availMem)
            delay(5_000)
        }
    }
    val fraction by animateFloatAsState(if (percent < 0) 0f else percent / 100f, tween(Tokens.FADE_MS, easing = Tokens.Ease), label = "memory")
    Row(
        Modifier.fillMaxWidth().glass(22.dp).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(Modifier.size(78.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val w = 8.dp.toPx()
                val d = size.minDimension - w
                drawArc(Color.White.copy(alpha = 0.14f), 0f, 360f, false, Offset(w / 2, w / 2), Size(d, d), style = Stroke(w))
                drawArc(Color.White, -90f, 360f * fraction, false, Offset(w / 2, w / 2), Size(d, d), style = Stroke(w, cap = StrokeCap.Round))
            }
            T(if (percent < 0) "..." else "$percent%", 20.sp, weight = FontWeight.Bold)
        }
        Column {
            T("Memory in use", 17.sp, weight = FontWeight.Bold)
            T("Whole TV, live reading.", 14.sp, color = Tokens.TextSecondary)
        }
    }
}

/** The app can't turn Google's home back on, so it shows the one Mac command and a QR code of it. */
@Composable
private fun GoBackCard() {
    var showStep by remember { mutableStateOf(false) }
    var bigQr by remember { mutableStateOf(false) }
    val qrScale by animateFloatAsState(if (bigQr) 1.9f else 1f, tween(Tokens.FOCUS_MS, easing = Tokens.Ease), label = "qr")
    Row(
        Modifier.fillMaxWidth().zIndex(1f).glass(22.dp).padding(18.dp),
        horizontalArrangement = Arrangement.spacedBy(Tokens.TileGap),
    ) {
        Icon(Glyph.Back, 17.dp, Modifier.padding(top = 2.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            T("Go back to Google TV home", 17.sp, weight = FontWeight.Bold)
            T(
                "This app can't switch Google's home back on by itself. Run the one Mac command from the project folder, or scan the code.",
                14.sp, color = Tokens.TextSecondary, maxLines = 4,
            )
            if (showStep) CodeBox(MacCommands.goBackToGoogleHome)
            Gap(2.dp)
            PillButton(if (showStep) "Hide the Mac step" else "Show the Mac step", null) { showStep = !showStep }
        }
        Box(
            Modifier
                .size(64.dp)
                .zIndex(2f)
                .graphicsLayer {
                    scaleX = qrScale
                    scaleY = qrScale
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(1f, 1f)
                }
                .tvFocus(8.dp, lift = 1f) { bigQr = !bigQr }
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White)
                .padding(4.dp),
        ) { QrCode(MacCommands.goBackToGoogleHome, Modifier.fillMaxSize()) }
    }
}

@Composable
fun QrCode(text: String, modifier: Modifier = Modifier) {
    val matrix = remember(text) {
        runCatching { QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 0, 0, mapOf(EncodeHintType.MARGIN to 0)) }.getOrNull()
    }
    Canvas(modifier) {
        val m = matrix ?: return@Canvas
        val cell = size.minDimension / m.width
        for (y in 0 until m.height) for (x in 0 until m.width) {
            if (m.get(x, y)) drawRect(Color.Black, Offset(x * cell, y * cell), Size(cell + 0.5f, cell + 0.5f))
        }
    }
}

/** Seconds on this page before "on but not running" counts (the helper takes a moment to start). */
private const val NOT_RUNNING_AFTER_S = 3

/**
 * The VPN line's country. Off to start: when on, TV Makeover asks country.is
 * which country the TV's internet address is in, each time the VPN connects or
 * changes server. Whether a VPN is on needs no lookup.
 */
@Composable
private fun VpnCountryRow() {
    val context = LocalContext.current
    var on by remember { mutableStateOf(VpnWatcher.lookupOn(context)) }
    SettingToggle(
        "VPN country on Home",
        if (on) "On: asks ${VpnCountry.SERVICE} when the VPN connects. It sees only the TV's internet address."
        else "Off: Home shows VPN on or off, without the country. On asks ${VpnCountry.SERVICE}.",
        on,
    ) {
        on = !on
        VpnWatcher.setLookupOn(context, on)
    }
}

/** The language listed first for audio on Details, with the services that have it. */
@Composable
private fun MyLanguageRow() {
    val context = LocalContext.current
    val catalog = LocalCatalog.current
    var lang by remember { mutableStateOf(MyLanguage.get(context)) }
    Row(
        Modifier.fillMaxWidth().tvFocus(12.dp, lift = LIFT_ROW) { lang = MyLanguage.next(context) }.padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            T("My language: $lang", 15.sp, weight = FontWeight.SemiBold)
            T("Listed first in audio on Details, with the services that have it. OK changes it.", 13.sp, color = Tokens.TextSecondary, maxLines = 2)
            if (catalog != null) T(remember(lang) { catalog.audioIndexProgress(lang) }, 12.sp, color = Tokens.TextSecondary, maxLines = 3)
        }
    }
}

/** When IMDb's ratings file was last fetched, how big it is, and IMDb's credit line. */
@Composable
private fun ImdbFileRow() {
    val catalog = LocalCatalog.current ?: return
    val version by catalog.imdbVersion.collectAsState()
    val resumed by LocalResumed.current
    Column(Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
        T(remember(version, resumed) { catalog.imdbStatus() }, 13.sp, color = Tokens.TextSecondary, maxLines = 3)
        T(ImdbRatings.CREDIT, 12.sp, color = Tokens.TextSecondary, maxLines = 2)
    }
}

/** Whether Continue watching can read Android's Watch Next list (the owner grants it from the Mac). */
@Composable
private fun ContinueWatchingRow() {
    val context = LocalContext.current
    val resumed by LocalResumed.current
    val granted = remember(resumed) { WatchNextReader.granted(context) }
    Column(Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
        T("Continue watching: ${if (granted) "on" else "off"}", 15.sp, weight = FontWeight.SemiBold)
        T(
            if (granted) "Shows on Home when apps share what you were watching. Apps that don't share it can't show."
            else "From the Mac: adb shell pm grant com.sampraneeth.tvmakeover ${WatchNextReader.PERMISSION}",
            12.sp, color = Tokens.TextSecondary, maxLines = 3,
        )
    }
}

@Composable
private fun SettingToggle(title: String, note: String, on: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().tvFocus(12.dp, lift = LIFT_ROW, onClick = onClick).padding(horizontal = 6.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            T(title, 15.sp, weight = FontWeight.SemiBold)
            T(note, 13.sp, color = Tokens.TextSecondary, maxLines = 2)
        }
        Toggle(on = on)
    }
}

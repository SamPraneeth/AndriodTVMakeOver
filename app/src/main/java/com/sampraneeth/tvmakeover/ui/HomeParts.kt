package com.sampraneeth.tvmakeover.ui

import androidx.compose.runtime.key
import androidx.compose.ui.graphics.ImageBitmap
import com.sampraneeth.tvmakeover.core.EditSession
import com.sampraneeth.tvmakeover.core.HoverText
import com.sampraneeth.tvmakeover.data.rememberAppPicture

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusProperties
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sampraneeth.tvmakeover.core.AppEntry
import com.sampraneeth.tvmakeover.core.HomeApps
import com.sampraneeth.tvmakeover.core.VpnCountry
import com.sampraneeth.tvmakeover.core.WatchNextItem
import com.sampraneeth.tvmakeover.core.WatchNextRows
import com.sampraneeth.tvmakeover.data.LauncherApp
import com.sampraneeth.tvmakeover.data.rememberImage
import com.sampraneeth.tvmakeover.system.VpnState

/** "VPN on, India" with a flag, "VPN on", or "VPN off". */
@Composable
fun VpnLine(vpn: VpnState) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(if (vpn.on) Tokens.Ring else Color.White.copy(alpha = 0.3f)))
        val country = vpn.country.takeIf { vpn.on }
        if (country != null && country in com.sampraneeth.tvmakeover.core.Regions.shown) Flag(country)
        T(VpnCountry.line(vpn.on, country, vpn.finding, vpn.unknown), 13.sp, weight = FontWeight.SemiBold, color = if (vpn.on) Tokens.Text else Tokens.TextSecondary)
    }
}

/** A tile in the apps row with one of our own icons (All apps, Edit). */
@Composable
fun IconTile(
    glyph: Glyph,
    label: String,
    modifier: Modifier = Modifier,
    focusRequester: FocusRequester? = null,
    properties: (FocusProperties.() -> Unit)? = null,
    info: String? = null,
    onClick: () -> Unit,
) {
    Column(
        modifier
            .hoverInfo(info)
            .tvFocus(16.dp, focusRequester = focusRequester, properties = properties, onClick = onClick)
            .glass(16.dp)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
    ) {
        Icon(glyph, 26.dp)
        T(label, 13.sp, weight = FontWeight.SemiBold)
    }
}

/**
 * Opens the Google Play Store to add apps. The icon is the one the installed
 * Play Store gives the TV, not a copy of the logo.
 */
@Composable
fun PlayStoreTile(installed: LauncherApp?, modifier: Modifier = Modifier, properties: (FocusProperties.() -> Unit)? = null, onClick: () -> Unit) {
    val app = LauncherApp(AppEntry(HomeApps.PLAY_STORE, "Google Play Store", true), installed?.icon)
    AppTile(app, modifier, properties = properties, onClick = onClick)
}

/**
 * Editing the Your apps row: OK on an app shows it on Home or hides it; the
 * arrows under a shown app move it left or right. Saved on the TV.
 */
@Composable
fun EditAppsRow(
    session: EditSession,
    byPackage: Map<String, LauncherApp>,
    done: FocusRequester,
    upTo: FocusProperties.() -> Unit,
    onChange: (EditSession) -> Unit,
    onDone: () -> Unit,
) {
    T("OK shows or hides an app on Home. The arrows under an app move it. Back or Done finishes.", 12.sp, color = Tokens.TextSecondary)
    ScrollRow(spacing = Tokens.TileGap, vertical = 14.dp) {
        IconTile(Glyph.Check, "Done", Modifier.size(96.dp, 72.dp), focusRequester = done, properties = upTo, info = "Finish editing your apps (Back does the same)", onClick = onDone)
        session.order.forEach { pkg ->
            val app = byPackage[pkg] ?: return@forEach
            val shown = pkg in session.shown
            // Keyed by app, so the highlight stays on the app (or its arrow) when it moves.
            key(pkg) {
                Column(Modifier.width(116.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppTile(app, Modifier.size(116.dp, 72.dp).alpha(if (shown) 1f else 0.45f), properties = upTo, info = "${app.entry.label}: OK ${if (shown) "hides it from" else "shows it on"} Home") {
                        onChange(session.toggle(pkg))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallArrow(Glyph.ChevronLeft, "Move ${app.entry.label} one place left") { onChange(session.move(pkg, -1)) }
                        T(if (shown) "On Home" else "Hidden", 11.sp, color = Tokens.TextSecondary)
                        SmallArrow(Glyph.ChevronRight, "Move ${app.entry.label} one place right") { onChange(session.move(pkg, 1)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallArrow(glyph: Glyph, info: String, onClick: () -> Unit) {
    Box(
        Modifier.hoverInfo(info).tvFocus(10.dp, lift = LIFT_ROW, onClick = onClick).glass(10.dp, light = true).padding(5.dp),
        contentAlignment = Alignment.Center,
    ) { Icon(glyph, 12.dp) }
}

/** One Continue watching card: the app's own picture when it gives one we can load, the title, and how far in. */
@Composable
fun WatchNextCard(item: WatchNextItem, appName: String?, appIcon: ImageBitmap?, onClick: () -> Unit) {
    val poster by rememberAppPicture(item.posterUri)
    Column(Modifier.width(168.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier
                .size(168.dp, 95.dp)
                .hoverInfo(HoverText.watchNext(item.title, appName, item.progress))
                .tvFocus(12.dp, onClick = onClick)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.08f)),
        ) {
            val img = poster
            if (img != null) {
                Image(img, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else if (appIcon != null) {
                // No picture: the app's icon; the title shows once, under the card.
                Image(appIcon, contentDescription = null, modifier = Modifier.align(Alignment.Center).size(40.dp).clip(RoundedCornerShape(10.dp)))
            } else {
                Icon(Glyph.Play, 28.dp, Modifier.align(Alignment.Center))
            }
            item.progress?.let { p ->
                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.dp).background(Color.White.copy(alpha = 0.25f))) {
                    Box(Modifier.fillMaxWidth(p).fillMaxHeight().background(Tokens.Ring))
                }
            }
        }
        T(item.title, 13.sp, weight = FontWeight.SemiBold)
        appName?.let { T(it, 11.sp, color = Tokens.TextSecondary) }
    }
}

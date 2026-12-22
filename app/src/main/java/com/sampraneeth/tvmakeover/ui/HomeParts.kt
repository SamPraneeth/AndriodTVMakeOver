package com.sampraneeth.tvmakeover.ui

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
        T(VpnCountry.line(vpn.on, country), 13.sp, weight = FontWeight.SemiBold, color = if (vpn.on) Tokens.Text else Tokens.TextSecondary)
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
    installed: List<String>,
    saved: List<String>?,
    byPackage: Map<String, LauncherApp>,
    done: FocusRequester,
    upTo: FocusProperties.() -> Unit,
    onChange: (List<String>) -> Unit,
    onDone: () -> Unit,
) {
    T("OK shows or hides an app on Home. The arrows under an app move it.", 12.sp, color = Tokens.TextSecondary)
    ScrollRow(spacing = Tokens.TileGap, vertical = 14.dp) {
        IconTile(Glyph.Check, "Done", Modifier.size(96.dp, 72.dp), focusRequester = done, properties = upTo, onClick = onDone)
        HomeApps.editList(installed, saved).forEach { (pkg, shown) ->
            val app = byPackage[pkg] ?: return@forEach
            Column(Modifier.width(116.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                AppTile(app, Modifier.size(116.dp, 72.dp).alpha(if (shown) 1f else 0.45f), properties = upTo) {
                    onChange(HomeApps.toggle(installed, saved, pkg))
                }
                if (shown) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SmallArrow(Glyph.ChevronLeft) { onChange(HomeApps.move(installed, saved, pkg, -1)) }
                        T("On Home", 11.sp, color = Tokens.TextSecondary)
                        SmallArrow(Glyph.ChevronRight) { onChange(HomeApps.move(installed, saved, pkg, 1)) }
                    }
                } else {
                    T("Hidden", 11.sp, color = Tokens.TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun SmallArrow(glyph: Glyph, onClick: () -> Unit) {
    Box(
        Modifier.tvFocus(10.dp, lift = LIFT_ROW, onClick = onClick).glass(10.dp, light = true).padding(5.dp),
        contentAlignment = Alignment.Center,
    ) { Icon(glyph, 12.dp) }
}

/** One Continue watching card: the app's own picture when it gives one we can load, the title, and how far in. */
@Composable
fun WatchNextCard(item: WatchNextItem, appName: String?, onClick: () -> Unit) {
    val poster by rememberImage(WatchNextRows.loadablePoster(item.posterUri))
    Column(Modifier.width(168.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier
                .size(168.dp, 95.dp)
                .tvFocus(12.dp, onClick = onClick)
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = 0.08f)),
        ) {
            val img = poster
            if (img != null) {
                Image(img, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
            } else {
                T(item.title, 14.sp, weight = FontWeight.Bold, maxLines = 3, modifier = Modifier.padding(10.dp))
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

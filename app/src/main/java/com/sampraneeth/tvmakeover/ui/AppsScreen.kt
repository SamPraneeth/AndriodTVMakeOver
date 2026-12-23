package com.sampraneeth.tvmakeover.ui

import com.sampraneeth.tvmakeover.core.HomeApps
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sampraneeth.tvmakeover.core.ExtraStatus
import com.sampraneeth.tvmakeover.core.Extras
import com.sampraneeth.tvmakeover.data.ExtraRow
import com.sampraneeth.tvmakeover.data.ExtrasRepository
import com.sampraneeth.tvmakeover.data.LauncherApp
import com.sampraneeth.tvmakeover.system.SystemActions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AppsScreen(apps: List<LauncherApp>, focusFirst: Int = 0) {
    val context = LocalContext.current
    val first = remember { FocusRequester() }
    LaunchedEffect(focusFirst) {
        if (focusFirst == 0) return@LaunchedEffect
        repeat(3) {
            withFrameNanos { }
            runCatching { first.requestFocus() }
        }
    }
    val repo = remember { ExtrasRepository(context) }
    var extras by remember { mutableStateOf<List<ExtraRow>?>(null) }
    val scope = rememberCoroutineScope()
    var playNote by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { extras = withContext(Dispatchers.IO) { repo.load() } }

    Row(
        Modifier.fillMaxSize().padding(start = Tokens.ContentStart, end = Tokens.ContentEnd, top = Tokens.ContentTop, bottom = Tokens.ContentBottom),
        horizontalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        BoxWithConstraints(Modifier.weight(0.47f).fillMaxHeight()) {
        val colWidth = maxWidth
        Column(Modifier.fillMaxSize()) {
            PageTitle("Apps", "Your apps first. Extras go only with your yes.")
            Gap(14.dp)
            T("Your apps", 15.sp, color = Tokens.TextSecondary)
            if (apps.isEmpty()) {
                Gap(10.dp)
                T("Loading your apps", 14.sp, color = Tokens.TextSecondary)
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(Tokens.TileGap),
                verticalArrangement = Arrangement.spacedBy(Tokens.TileGap),
                modifier = Modifier.weight(1f).requiredWidth(colWidth + 28.dp), // centred, so the padding sits outside the column
            ) {
                // Add apps from the Google Play Store (its own icon from the TV).
                item(key = "play-store-tile") {
                    PlayStoreTile(apps.firstOrNull { it.entry.packageName == HomeApps.PLAY_STORE }, Modifier.fillMaxWidth().height(74.dp).focusRequester(first)) {
                        playNote = if (SystemActions.launchApp(context, HomeApps.PLAY_STORE, quiet = true)) null else "The Play Store didn't open on this TV."
                    }
                }
                items(apps, key = { it.entry.packageName }) { app ->
                    AppTile(app, Modifier.fillMaxWidth().height(74.dp)) {
                        SystemActions.launchApp(context, app.entry.packageName)
                    }
                }
            }
            playNote?.let { T(it, 12.sp, color = Tokens.Amber) }
            Note(Glyph.LinkOut, "Each app opens in its own design. Only its tile here matches ours.")
        }
        }

        Column(Modifier.weight(0.53f).fillMaxHeight().glass(24.dp).padding(20.dp)) {
            T("Extras on this TV", 19.sp, weight = FontWeight.Bold)
            T("Read from the TV. Turning one off is a step you run from your Mac.", 14.sp, color = Tokens.TextSecondary, maxLines = 2)
            Gap(10.dp)
            val rows = extras
            when {
                rows == null -> T("Checking the TV", 14.sp, color = Tokens.TextSecondary)
                rows.isEmpty() -> T("None of the known extras are on this TV.", 14.sp, color = Tokens.TextSecondary)
                else -> LazyColumn(
                    Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 10.dp, horizontal = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    items(rows, key = { it.extra.packageName }) { row ->
                        ExtraRowView(row) {
                            val yes = row.status != ExtraStatus.YesRecorded
                            if (row.status == ExtraStatus.TurnedOff) return@ExtraRowView
                            scope.launch {
                                extras = withContext(Dispatchers.IO) {
                                    repo.setYes(row.extra.packageName, yes)
                                    repo.load()
                                }
                            }
                        }
                    }
                }
            }
            Gap(8.dp)
            T("Updates or a factory reset can bring extras back. They show up here again.", 13.sp, color = Tokens.TextSecondary, maxLines = 2)
        }
    }
}

@Composable
private fun ExtraRowView(row: ExtraRow, onClick: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .tvFocus(14.dp, lift = LIFT_ROW, onClick = onClick)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            T(row.extra.name, 16.sp, weight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            StatusChip(row.status)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Step(true, if (row.extra.group == "Safe") "Safe" else "Ask first")
            Icon(Glyph.ChevronRight, 10.dp, color = Tokens.TextSecondary)
            Step(row.status == ExtraStatus.YesRecorded || row.status == ExtraStatus.TurnedOff, "Your yes")
            Icon(Glyph.ChevronRight, 10.dp, color = Tokens.TextSecondary)
            Step(row.status == ExtraStatus.TurnedOff, "Off via your Mac")
        }
        if (row.status == ExtraStatus.YesRecorded) {
            val cmd = Extras.disableCommand(row.extra.packageName)
            if (cmd != null) {
                T("Next, run this on your Mac:", 13.sp)
                CodeBox(cmd)
            }
        }
    }
}

@Composable
private fun Step(done: Boolean, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(if (done) Glyph.Check else Glyph.Circle, 13.dp, color = if (done) Tokens.Ok else Tokens.TextSecondary)
        T(label, 13.sp, color = if (done) Tokens.Text else Tokens.TextSecondary)
    }
}

@Composable
private fun StatusChip(status: ExtraStatus) {
    val (text, bg, fg) = when (status) {
        ExtraStatus.NeedsYes -> Triple("Needs your yes", Tokens.Amber, Tokens.Dark)
        ExtraStatus.YesRecorded -> Triple("Yes recorded", Tokens.Ok.copy(alpha = 0.18f), Tokens.Ok)
        ExtraStatus.TurnedOff -> Triple("Turned off", Color.White.copy(alpha = 0.12f), Tokens.Text)
        ExtraStatus.NotOnThisTv -> Triple("Not on this TV", Color.White.copy(alpha = 0.12f), Tokens.TextSecondary)
    }
    Box(Modifier.clip(RoundedCornerShape(12.dp)).background(bg).padding(horizontal = 10.dp, vertical = 3.dp)) {
        T(text, 13.sp, weight = FontWeight.Bold, color = fg)
    }
}

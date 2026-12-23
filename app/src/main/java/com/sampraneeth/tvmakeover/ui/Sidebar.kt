package com.sampraneeth.tvmakeover.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.sampraneeth.tvmakeover.core.TabInfo
import kotlinx.coroutines.delay

import androidx.compose.foundation.background
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.sampraneeth.tvmakeover.core.Page

enum class NavItem(val glyph: Glyph, val page: Page) {
    Home(Glyph.Home, Page.Home),
    Search(Glyph.Search, Page.Search),
    Inputs(Glyph.Inputs, Page.Home),
    Apps(Glyph.Apps, Page.Apps),
    Settings(Glyph.Settings, Page.Settings),
}

/**
 * The side rail. The current page is a fill with a side bar, never a ring.
 * Focus stays inside the rail at its top and bottom, and Left from a page
 * always lands on that page's own item.
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun Sidebar(current: NavItem, onSelect: (NavItem) -> Unit, modifier: Modifier = Modifier) {
    val requesters = remember { NavItem.entries.associateWith { FocusRequester() } }
    var focusedIndex by remember { mutableStateOf(-1) }
    // The rail's glass clips its children, so the name is drawn outside it.
    Box(modifier) {
    Column(
        Modifier
            .focusProperties { enter = { requesters.getValue(current) } }
            .focusGroup()
            .glass(26.dp)
            .padding(RAIL_PAD),
        verticalArrangement = Arrangement.spacedBy(ITEM_GAP),
    ) {
        NavItem.entries.forEachIndexed { i, item ->
            val selected = item == current
            Box(contentAlignment = Alignment.CenterStart) {
                Box(
                    Modifier
                        .size(ITEM_SIZE)
                        .semantics { contentDescription = item.name + ". " + TabInfo.side[item.name].orEmpty() }
                        .tvFocus(
                            12.dp,
                            focusRequester = requesters.getValue(item),
                            onFocus = { f -> if (f) focusedIndex = i else if (focusedIndex == i) focusedIndex = -1 },
                            properties = {
                                if (i == 0) up = FocusRequester.Cancel
                                if (i == NavItem.entries.lastIndex) down = FocusRequester.Cancel
                            },
                        ) { onSelect(item) }
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) Color.White.copy(alpha = 0.16f) else Color.Transparent),
                    contentAlignment = Alignment.Center,
                ) { Icon(item.glyph, 17.dp) }
                if (selected) {
                    Box(
                        Modifier.offset(x = (-8).dp).size(2.dp, 16.dp).clip(RoundedCornerShape(1.dp)).background(Color.White),
                    )
                }
            }
        }
    }
    // The name at once; the info line a moment later, so passing over tabs doesn't flicker.
    var infoFor by remember { mutableStateOf(-1) }
    LaunchedEffect(focusedIndex) {
        infoFor = -1
        if (focusedIndex >= 0) {
            delay(TabInfo.DELAY_MS)
            infoFor = focusedIndex
        }
    }
    if (focusedIndex >= 0) {
        val name = NavItem.entries[focusedIndex].name
        NavLabel(name, TabInfo.side[name].takeIf { infoFor == focusedIndex }, RAIL_PAD + ITEM * focusedIndex + ITEM_SIZE / 2)
    }
    }
}

private val RAIL_PAD = 8.dp
private val ITEM_SIZE = 36.dp
private val ITEM_GAP = 12.dp
private val ITEM = ITEM_SIZE + ITEM_GAP

/**
 * The item's name beside the rail while it has focus. It takes no space in the
 * layout (drawn over the page), so nothing on the page moves.
 */
@Composable
private fun NavLabel(name: String, info: String?, centerY: Dp) {
    Box(
        Modifier
            .zIndex(10f)
            .layout { measurable, _ ->
                val p = measurable.measure(Constraints())
                // Zero size: to the right of the rail, centred on the item.
                layout(0, 0) { p.place((ITEM_SIZE + RAIL_PAD * 2 + 10.dp).roundToPx(), centerY.roundToPx() - p.height / 2) }
            }
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xF00B1020))
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Column {
            T(name, 15.sp, weight = FontWeight.Bold)
            if (info != null) T(info, 14.sp, color = Tokens.TextSecondary, maxLines = 1)
        }
    }
}

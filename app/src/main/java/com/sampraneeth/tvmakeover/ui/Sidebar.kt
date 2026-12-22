package com.sampraneeth.tvmakeover.ui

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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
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
    Column(
        modifier
            .focusProperties { enter = { requesters.getValue(current) } }
            .focusGroup()
            .glass(26.dp)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        NavItem.entries.forEachIndexed { i, item ->
            val selected = item == current
            Box(contentAlignment = Alignment.CenterStart) {
                Box(
                    Modifier
                        .size(36.dp)
                        .tvFocus(
                            12.dp,
                            focusRequester = requesters.getValue(item),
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
}

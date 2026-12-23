package com.sampraneeth.tvmakeover.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** What the highlighted item would say if it weren't cut off or a bare icon. One per screen. */
class HoverInfoState {
    var text by mutableStateOf<String?>(null)
        private set

    fun show(t: String) {
        text = t
    }

    fun clear(t: String) {
        if (text == t) text = null
    }
}

val LocalHoverInfo = staticCompositionLocalOf<HoverInfoState?> { null }

/** Gives the item's full facts to the hover line while it has focus (and to screen readers). */
fun Modifier.hoverInfo(text: String?): Modifier = if (text.isNullOrBlank()) this else composed {
    val state = LocalHoverInfo.current
    semantics { contentDescription = text }.onFocusChanged { f ->
        if (f.isFocused) state?.show(text) else state?.clear(text)
    }
}

/**
 * The hover line: one fixed spot at the bottom of the screen, in the safe margin,
 * drawn over the page so nothing moves. It shows 0.4 s after an item is highlighted,
 * never while an arrow is held, and wraps to two lines, then ends with "...".
 */
@Composable
fun HoverInfoBar(state: HoverInfoState, modifier: Modifier = Modifier) {
    val holding by LocalHoldingArrow.current
    var shown by remember { mutableStateOf<String?>(null) }
    val text = state.text
    LaunchedEffect(text, holding) {
        shown = null
        if (text == null || holding) return@LaunchedEffect
        delay(HOVER_DELAY_MS)
        shown = text
    }
    val s = shown ?: return
    Box(
        modifier
            .widthIn(max = 720.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xF00B1020))
            .padding(horizontal = 12.dp, vertical = 4.dp),
    ) { T(s, 14.sp, color = Tokens.Text, maxLines = 2) }
}

const val HOVER_DELAY_MS = 400L

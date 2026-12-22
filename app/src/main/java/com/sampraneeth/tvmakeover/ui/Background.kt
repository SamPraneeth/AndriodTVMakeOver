package com.sampraneeth.tvmakeover.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.sampraneeth.tvmakeover.data.Backdrop
import kotlin.math.roundToInt

/**
 * The full-screen picture. On Home the movie picture is sharp at the top and
 * the blurred copy (made once) fades in as Home scrolls down. Apps and Settings
 * use soft colour light. A new picture fades in over 400 ms.
 */
@Composable
fun BackgroundLayer(showMovie: Boolean, backdrop: Backdrop?, homeProgress: () -> Float) {
    val movieAlpha by animateFloatAsState(
        if (showMovie && backdrop != null) 1f else 0f,
        tween(Tokens.FADE_MS, easing = Tokens.Ease),
        label = "backdrop",
    )
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(Tokens.Base)
        if (movieAlpha < 1f) {
            drawRect(Brush.radialGradient(listOf(Color(0x8C1F5D66), Color.Transparent), Offset(w * 0.18f, h * 0.15f), w * 0.45f))
            drawRect(Brush.radialGradient(listOf(Color(0x803A2E6E), Color.Transparent), Offset(w * 0.9f, h * 0.85f), w * 0.45f))
            drawRect(Brush.radialGradient(listOf(Color(0x666B3F2A), Color.Transparent), Offset(w * 0.4f, h * 1.0f), w * 0.3f))
        }
        val b = backdrop ?: return@Canvas
        if (movieAlpha <= 0f) return@Canvas
        val p = homeProgress().coerceIn(0f, 1f)
        val dst = IntSize(w.roundToInt(), h.roundToInt())
        if (p < 1f) {
            drawImage(b.sharp, IntOffset.Zero, IntSize(b.sharp.width, b.sharp.height), IntOffset.Zero, dst, alpha = movieAlpha, filterQuality = FilterQuality.Low)
        }
        if (p > 0f) {
            drawImage(b.blurred, IntOffset.Zero, IntSize(b.blurred.width, b.blurred.height), IntOffset.Zero, dst, alpha = movieAlpha * p, filterQuality = FilterQuality.Low)
        }
        // Dark washes keep text on the picture readable whatever the picture is.
        drawRect(Brush.horizontalGradient(listOf(Color(0xCC070B16), Color(0x00070B16)), startX = 0f, endX = w * 0.6f), alpha = movieAlpha)
        drawRect(Brush.verticalGradient(listOf(Color(0x00070B16), Color(0xE6070B16)), startY = h * 0.5f, endY = h), alpha = movieAlpha)
        drawRect(Color(0x73070B16), alpha = movieAlpha * p)
    }
}

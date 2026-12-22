package com.sampraneeth.tvmakeover.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Glass design tokens. The design is drawn at 1920x1080 px; the TV lays out
 * 960x540 dp, so every design pixel value is halved here (1 dp = 2 px, 1 sp = 2 px).
 */
object Tokens {
    val Base = Color(0xFF0B1020)
    val Text = Color.White
    val TextSecondary = Color(0xFFE3E8F0)
    val GlassTint = Color(0xAB0B1020) // 67% dark tint
    val GlassTintLight = Color(0x80222C44)
    val Solid = Color(0xFF1A2133) // reduced transparency
    val Edge = Color.White.copy(alpha = 0.14f)
    val Highlight = Color.White.copy(alpha = 0.09f)
    val Ring = Color(0xFF69D4FF) // cyan focus ring, kept from the first build
    val RingGap = Color(0xFF0B1020)
    val Amber = Color(0xFFFFC94A)
    val Ok = Color(0xFF8BE3B5)
    val Star = Color(0xFFF5C451)
    val Tomato = Color(0xFFFF7B6B)
    val Meta = Color(0xFF6CCB5F)
    val Dark = Color(0xFF0E1322)

    // Safe margins: everything stays inside the picture on TVs that crop the edges
    // (overscan). About 5% each side, plus room for the side rail.
    val RailStart = 48.dp
    val ContentStart = 124.dp
    val ContentEnd = 56.dp
    val ContentTop = 32.dp
    val ContentBottom = 32.dp

    /** Space between focusable tiles: the lift and ring reach about 8 dp, so 16 dp keeps a clear gap. */
    val TileGap = 18.dp

    val Ease = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
    const val FOCUS_MS = 220
    const val SWEEP_MS = 700
    const val FADE_MS = 400
}

package com.sampraneeth.tvmakeover.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Simple line icons drawn in code, so the app ships no icon font or third-party art. */
enum class Glyph { Home, Search, Inputs, Apps, Settings, Picture, Sound, Wifi, LinkOut, ChevronDown, Back, Chip, Lock, Check, Circle, ChevronRight, Refresh, Mic, Edit, ChevronLeft, Play }

@Composable
fun Icon(glyph: Glyph, size: Dp, modifier: Modifier = Modifier, color: Color = Tokens.Text) {
    Canvas(modifier.size(size)) { drawGlyph(glyph, color) }
}

private fun DrawScope.pt(x: Float, y: Float) = Offset(x * size.minDimension, y * size.minDimension)

private fun DrawScope.line(color: Color, stroke: Stroke, vararg xy: Float) {
    val p = Path()
    for (i in xy.indices step 2) {
        val o = pt(xy[i], xy[i + 1])
        if (i == 0) p.moveTo(o.x, o.y) else p.lineTo(o.x, o.y)
    }
    drawPath(p, color, style = stroke)
}

private fun DrawScope.box(color: Color, stroke: Stroke, l: Float, t: Float, r: Float, b: Float, radius: Float = 0.08f) {
    val s = size.minDimension
    drawRoundRect(color, Offset(l * s, t * s), Size((r - l) * s, (b - t) * s), CornerRadius(radius * s), style = stroke)
}

fun DrawScope.drawGlyph(g: Glyph, c: Color) {
    val s = size.minDimension
    val st = Stroke(width = s * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    when (g) {
        Glyph.Home -> {
            line(c, st, 0.14f, 0.5f, 0.5f, 0.17f, 0.86f, 0.5f)
            line(c, st, 0.25f, 0.42f, 0.25f, 0.85f, 0.75f, 0.85f, 0.75f, 0.42f)
            line(c, st, 0.43f, 0.85f, 0.43f, 0.63f, 0.57f, 0.63f, 0.57f, 0.85f)
        }
        Glyph.Search -> {
            drawCircle(c, s * 0.27f, pt(0.44f, 0.44f), style = st)
            line(c, st, 0.64f, 0.64f, 0.86f, 0.86f)
        }
        Glyph.Inputs -> {
            box(c, st, 0.14f, 0.4f, 0.86f, 0.86f)
            line(c, st, 0.5f, 0.66f, 0.5f, 0.14f)
            line(c, st, 0.37f, 0.27f, 0.5f, 0.14f, 0.63f, 0.27f)
        }
        Glyph.Apps -> {
            box(c, st, 0.15f, 0.15f, 0.44f, 0.44f); box(c, st, 0.56f, 0.15f, 0.85f, 0.44f)
            box(c, st, 0.15f, 0.56f, 0.44f, 0.85f); box(c, st, 0.56f, 0.56f, 0.85f, 0.85f)
        }
        Glyph.Settings -> {
            listOf(0.25f to 0.62f, 0.5f to 0.35f, 0.75f to 0.55f).forEach { (y, x) ->
                line(c, st, 0.14f, y, 0.86f, y)
                drawCircle(c, s * 0.08f, pt(x, y), style = st)
            }
        }
        Glyph.Picture -> {
            box(c, st, 0.12f, 0.2f, 0.88f, 0.68f)
            line(c, st, 0.5f, 0.68f, 0.5f, 0.82f); line(c, st, 0.32f, 0.84f, 0.68f, 0.84f)
        }
        Glyph.Sound -> {
            line(c, st, 0.14f, 0.4f, 0.28f, 0.4f, 0.48f, 0.22f, 0.48f, 0.78f, 0.28f, 0.6f, 0.14f, 0.6f, 0.14f, 0.4f)
            drawArc(c, -45f, 90f, false, pt(0.5f, 0.32f), Size(s * 0.2f, s * 0.36f), style = st)
            drawArc(c, -50f, 100f, false, pt(0.48f, 0.18f), Size(s * 0.38f, s * 0.64f), style = st)
        }
        Glyph.Wifi -> {
            drawArc(c, 225f, 90f, false, pt(0.08f, 0.2f), Size(s * 0.84f, s * 0.84f), style = st)
            drawArc(c, 225f, 90f, false, pt(0.24f, 0.38f), Size(s * 0.52f, s * 0.52f), style = st)
            drawCircle(c, s * 0.07f, pt(0.5f, 0.78f))
        }
        Glyph.LinkOut -> {
            line(c, st, 0.45f, 0.2f, 0.2f, 0.2f, 0.2f, 0.8f, 0.8f, 0.8f, 0.8f, 0.55f)
            line(c, st, 0.5f, 0.5f, 0.82f, 0.18f)
            line(c, st, 0.6f, 0.18f, 0.82f, 0.18f, 0.82f, 0.4f)
        }
        Glyph.ChevronDown -> line(c, st, 0.25f, 0.38f, 0.5f, 0.63f, 0.75f, 0.38f)
        Glyph.ChevronLeft -> line(c, st, 0.6f, 0.25f, 0.38f, 0.5f, 0.6f, 0.75f)
        Glyph.Refresh -> {
            // A circular arrow: most of a ring, with an arrowhead at its end.
            drawArc(c, -60f, 290f, false, pt(0.2f, 0.2f), androidx.compose.ui.geometry.Size(s * 0.6f, s * 0.6f), style = st)
            line(c, st, 0.62f, 0.12f, 0.78f, 0.25f, 0.6f, 0.36f)
        }
        Glyph.Mic -> {
            box(c, st, 0.38f, 0.12f, 0.62f, 0.56f, radius = 0.12f)
            val p = Path().apply {
                val a = pt(0.26f, 0.44f); moveTo(a.x, a.y)
                val c1 = pt(0.26f, 0.72f); val e = pt(0.5f, 0.72f); quadraticTo(c1.x, c1.y, e.x, e.y)
                val c2 = pt(0.74f, 0.72f); val f = pt(0.74f, 0.44f); quadraticTo(c2.x, c2.y, f.x, f.y)
            }
            drawPath(p, c, style = st)
            line(c, st, 0.5f, 0.72f, 0.5f, 0.88f)
            line(c, st, 0.36f, 0.88f, 0.64f, 0.88f)
        }
        Glyph.Edit -> {
            line(c, st, 0.2f, 0.8f, 0.24f, 0.62f, 0.66f, 0.2f, 0.8f, 0.34f, 0.38f, 0.76f, 0.2f, 0.8f)
        }
        Glyph.Play -> {
            val p = Path().apply {
                val a = pt(0.3f, 0.18f); moveTo(a.x, a.y)
                val b = pt(0.82f, 0.5f); lineTo(b.x, b.y)
                val e = pt(0.3f, 0.82f); lineTo(e.x, e.y)
                close()
            }
            drawPath(p, c, style = st)
        }
        Glyph.ChevronRight -> line(c, st, 0.4f, 0.25f, 0.62f, 0.5f, 0.4f, 0.75f)
        Glyph.Back -> {
            line(c, st, 0.34f, 0.2f, 0.14f, 0.4f, 0.34f, 0.6f)
            val p = Path().apply {
                val a = pt(0.14f, 0.4f); moveTo(a.x, a.y)
                val b = pt(0.62f, 0.4f); lineTo(b.x, b.y)
                val c1 = pt(0.9f, 0.4f); val e = pt(0.9f, 0.62f); quadraticTo(c1.x, c1.y, e.x, e.y)
                val c2 = pt(0.9f, 0.84f); val f = pt(0.6f, 0.84f); quadraticTo(c2.x, c2.y, f.x, f.y)
            }
            drawPath(p, c, style = st)
        }
        Glyph.Chip -> {
            box(c, st, 0.25f, 0.25f, 0.75f, 0.75f)
            box(c, st, 0.4f, 0.4f, 0.6f, 0.6f, 0.02f)
            listOf(0.38f, 0.62f).forEach { v ->
                line(c, st, v, 0.1f, v, 0.25f); line(c, st, v, 0.75f, v, 0.9f)
                line(c, st, 0.1f, v, 0.25f, v); line(c, st, 0.75f, v, 0.9f, v)
            }
        }
        Glyph.Lock -> {
            box(c, st, 0.2f, 0.45f, 0.8f, 0.88f)
            drawArc(c, 180f, 180f, false, pt(0.32f, 0.14f), Size(s * 0.36f, s * 0.5f), style = st)
            line(c, st, 0.32f, 0.39f, 0.32f, 0.45f); line(c, st, 0.68f, 0.39f, 0.68f, 0.45f)
        }
        Glyph.Check -> {
            drawCircle(c, s * 0.4f, pt(0.5f, 0.5f), style = st)
            line(c, st, 0.32f, 0.52f, 0.45f, 0.64f, 0.68f, 0.38f)
        }
        Glyph.Circle -> drawCircle(c, s * 0.4f, pt(0.5f, 0.5f), style = st)
    }
}

/** Our own rating marks: a star for IMDb, a ring that fills to the percent, three bars. */
fun DrawScope.drawStar(color: Color) {
    val cx = size.width / 2
    val cy = size.height / 2
    val outer = size.minDimension / 2
    val inner = outer * 0.45f
    val p = Path()
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outer else inner
        val a = -PI / 2 + i * PI / 5
        val x = cx + (r * cos(a)).toFloat()
        val y = cy + (r * sin(a)).toFloat()
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close()
    drawPath(p, color)
}

fun DrawScope.drawRingMark(color: Color, fraction: Float) {
    val w = size.minDimension * 0.18f
    val d = size.minDimension - w
    drawArc(color.copy(alpha = 0.3f), 0f, 360f, false, Offset(w / 2, w / 2), Size(d, d), style = Stroke(w))
    drawArc(color, -90f, 360f * fraction.coerceIn(0f, 1f), false, Offset(w / 2, w / 2), Size(d, d), style = Stroke(w, cap = StrokeCap.Round))
}

fun DrawScope.drawBarsMark(color: Color) {
    val bw = size.width / 5
    listOf(0.45f, 0.7f, 1f).forEachIndexed { i, h ->
        val x = bw * (i * 2) + bw / 2
        drawRoundRect(color, Offset(x, size.height * (1 - h)), Size(bw, size.height * h), CornerRadius(bw / 3))
    }
}

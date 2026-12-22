package com.sampraneeth.tvmakeover.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusProperties
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sampraneeth.tvmakeover.core.FocusLift

/** True when the TV's "remove animations" setting is on: focus then shows the ring only. */
data class MotionPrefs(val reduce: Boolean)

val LocalMotion = staticCompositionLocalOf { MotionPrefs(reduce = false) }

/** True while an arrow key is held down: focus jumps with no animation. */
val LocalHoldingArrow = compositionLocalOf<State<Boolean>> { mutableStateOf(false) }

const val LIFT_CARD = 1.06f
const val LIFT_ROW = 1.02f

/**
 * One focus look for everything: a small lift, a thin crisp ring (a dark gap,
 * then a 2 dp cyan line) and a light pass that sweeps across once. No glow.
 * The lift is a few dp at most, so a focused tile never grows into its
 * neighbours: with the ring it reaches about 8 dp outside the tile, and tiles
 * sit at least 16 dp apart. This modifier makes the element focusable and
 * clickable (OK / centre on the remote).
 */
fun Modifier.tvFocus(
    corner: Dp,
    lift: Float = LIFT_CARD,
    grow: Dp = if (lift <= LIFT_ROW) 2.dp else 4.dp,
    ring: Dp = 2.dp,
    focusRequester: FocusRequester? = null,
    properties: (FocusProperties.() -> Unit)? = null,
    onFocus: (Boolean) -> Unit = {},
    onClick: () -> Unit,
): Modifier = composed {
    var focused by remember { mutableStateOf(false) }
    val reduce = LocalMotion.current.reduce
    val holding by LocalHoldingArrow.current
    val raised = remember { Animatable(0f) }
    val sweep = remember { Animatable(HIDDEN) }

    LaunchedEffect(focused) {
        val target = if (focused && !reduce) 1f else 0f
        if (reduce || holding) raised.snapTo(target) else raised.animateTo(target, tween(Tokens.FOCUS_MS, easing = Tokens.Ease))
    }
    LaunchedEffect(focused) {
        if (focused && !reduce && !holding) {
            sweep.snapTo(-0.5f)
            sweep.animateTo(1.5f, tween(Tokens.SWEEP_MS, easing = LinearEasing))
        }
        sweep.snapTo(HIDDEN)
    }

    this
        .graphicsLayer {
            val full = FocusLift.scale(size.width, grow.toPx(), lift)
            val sc = 1f + (full - 1f) * raised.value
            scaleX = sc
            scaleY = sc
        }
        .drawWithContent {
            drawContent()
            val r = corner.toPx()
            val s = sweep.value
            if (s < HIDDEN) {
                val w = size.width
                val x = s * w
                val clip = Path().apply { addRoundRect(RoundRect(0f, 0f, w, size.height, CornerRadius(r))) }
                clipPath(clip) {
                    drawRect(
                        Brush.linearGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.22f), Color.Transparent),
                            start = Offset(x - w * 0.3f, 0f),
                            end = Offset(x + w * 0.3f, size.height),
                        ),
                    )
                }
            }
            if (focused) {
                val gap = 2.dp.toPx()
                val ringPx = ring.toPx()
                fun outline(inset: Float, stroke: Float, color: Color) = drawRoundRect(
                    color = color,
                    topLeft = Offset(-inset, -inset),
                    size = Size(size.width + 2 * inset, size.height + 2 * inset),
                    cornerRadius = CornerRadius(r + inset),
                    style = Stroke(stroke),
                )
                outline(gap / 2, gap, Tokens.RingGap)
                outline(gap + ringPx / 2, ringPx, Tokens.Ring)
            }
        }
        .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
        .then(if (properties != null) Modifier.focusProperties(properties) else Modifier)
        .onFocusChanged {
            focused = it.isFocused
            onFocus(it.isFocused)
        }
        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)
}

private const val HIDDEN = 2f

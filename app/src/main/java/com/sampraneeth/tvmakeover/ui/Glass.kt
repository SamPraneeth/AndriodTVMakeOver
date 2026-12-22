package com.sampraneeth.tvmakeover.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** The backdrop blurred once (small, full screen). Null when there's no movie picture. */
val LocalBackdropBlur = compositionLocalOf<State<ImageBitmap?>> { mutableStateOf(null) }

/** Solid panels: the reduced-transparency look, with no picture behind panels. */
val LocalSolidPanels = compositionLocalOf { false }

/**
 * Frosted glass with no live blur: the panel draws its own piece of the
 * pre-blurred backdrop, then the dark tint, a highlight along the top and a thin
 * light edge.
 */
fun Modifier.glass(corner: Dp, light: Boolean = false): Modifier = composed {
    val blurredState = LocalBackdropBlur.current
    val solid = LocalSolidPanels.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    var root by remember { mutableStateOf(IntSize.Zero) }
    val shape = RoundedCornerShape(corner)
    this
        .onGloballyPositioned { c ->
            origin = c.positionInRoot()
            root = c.findRootCoordinates().size
        }
        .clip(shape)
        .drawBehind {
            val img = blurredState.value
            if (!solid && img != null && root.width > 0 && root.height > 0) {
                val sx = img.width.toFloat() / root.width
                val sy = img.height.toFloat() / root.height
                val left = (origin.x * sx).roundToInt().coerceIn(0, img.width - 1)
                val top = (origin.y * sy).roundToInt().coerceIn(0, img.height - 1)
                val w = (size.width * sx).roundToInt().coerceIn(1, img.width - left)
                val h = (size.height * sy).roundToInt().coerceIn(1, img.height - top)
                drawImage(
                    image = img,
                    srcOffset = IntOffset(left, top),
                    srcSize = IntSize(w, h),
                    dstOffset = IntOffset.Zero,
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                    filterQuality = FilterQuality.Low,
                )
            }
            drawRect(
                when {
                    solid -> Tokens.Solid
                    light -> Tokens.GlassTintLight
                    else -> Tokens.GlassTint
                },
            )
            if (!solid) {
                drawRect(
                    Brush.verticalGradient(listOf(Tokens.Highlight, Color.Transparent), startY = 0f, endY = size.height * 0.4f),
                )
            }
        }
        .border(1.dp, Tokens.Edge, shape)
}

package com.sampraneeth.tvmakeover.data

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.sampraneeth.tvmakeover.core.BoxBlur
import kotlin.random.Random

class Backdrop(val sharp: ImageBitmap, val blurred: ImageBitmap)

/**
 * Draws the sample movie picture (a lighthouse at dusk, made of simple shapes)
 * once, and a small blurred copy once. Nothing is blurred while the TV draws frames.
 */
object BackdropRenderer {
    @Volatile private var cached: Backdrop? = null

    fun get(): Backdrop = cached ?: synchronized(this) {
        cached ?: render().also { cached = it }
    }

    private fun render(): Backdrop {
        val sharp = drawLighthouse(1280, 720)
        val small = Bitmap.createScaledBitmap(sharp, 320, 180, true)
        val px = IntArray(320 * 180)
        small.getPixels(px, 0, 320, 0, 0, 320, 180)
        val blurredPx = BoxBlur.blur(px, 320, 180, radius = 5, passes = 3)
        val blurred = Bitmap.createBitmap(blurredPx, 320, 180, Bitmap.Config.ARGB_8888)
        if (small !== sharp) small.recycle()
        return Backdrop(sharp.asImageBitmap(), blurred.asImageBitmap())
    }

    private fun drawLighthouse(w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val k = w / 1920f
        fun x(v: Float) = v * k
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val horizon = x(560f)

        paint.shader = LinearGradient(0f, 0f, 0f, horizon, intArrayOf(0xFF0A1222.toInt(), 0xFF16243D.toInt(), 0xFF3A3F5C.toInt(), 0xFFD9906C.toInt()), floatArrayOf(0f, 0.45f, 0.78f, 1f), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), horizon, paint)
        paint.shader = RadialGradient(x(1250f), horizon, x(700f), intArrayOf(0x66F2B48A, 0x00F2B48A), null, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), horizon, paint)
        paint.shader = null

        val rnd = Random(7)
        paint.color = 0xFFFFFFFF.toInt()
        repeat(140) {
            paint.alpha = 60 + rnd.nextInt(150)
            c.drawCircle(rnd.nextFloat() * w, rnd.nextFloat() * horizon * 0.7f, x(1.2f + rnd.nextFloat() * 1.6f), paint)
        }
        paint.alpha = 255

        val beam = Path().apply {
            moveTo(x(1278f), x(322f)); lineTo(x(640f), x(170f)); lineTo(x(860f), x(430f)); close()
        }
        paint.shader = LinearGradient(x(1278f), 0f, x(700f), 0f, 0x55FFF3D6, 0x00FFF3D6, Shader.TileMode.CLAMP)
        c.drawPath(beam, paint)
        paint.shader = null

        paint.color = 0xFFF2D2A9.toInt()
        c.drawCircle(x(1120f), x(515f), x(55f), paint)

        paint.shader = LinearGradient(0f, horizon, 0f, h.toFloat(), 0xFF1B2740.toInt(), 0xFF070C17.toInt(), Shader.TileMode.CLAMP)
        c.drawRect(0f, horizon, w.toFloat(), h.toFloat(), paint)
        paint.shader = null

        paint.color = 0x40FFFFFF
        paint.strokeWidth = x(4f)
        c.drawLine(x(1008f), x(578f), x(1232f), x(578f), paint)
        c.drawLine(x(1040f), x(604f), x(1200f), x(604f), paint)
        c.drawLine(x(1065f), x(633f), x(1175f), x(633f), paint)

        paint.color = 0xFF111827.toInt()
        c.drawOval(x(1195f), x(528f), x(1375f), x(600f), paint)
        val tower = Path().apply {
            moveTo(x(1268f), x(336f)); lineTo(x(1292f), x(336f)); lineTo(x(1298f), x(545f)); lineTo(x(1262f), x(545f)); close()
        }
        c.drawPath(tower, paint)
        paint.color = 0xFFFFE2A0.toInt()
        c.drawRect(x(1266f), x(314f), x(1292f), x(336f), paint)

        paint.color = 0xFF0C1321.toInt()
        val cliff = Path().apply {
            moveTo(x(1560f), horizon); lineTo(x(1620f), x(470f)); lineTo(x(1720f), x(430f)); lineTo(x(1920f), x(410f))
            lineTo(x(1920f), h.toFloat()); lineTo(x(1500f), h.toFloat()); close()
        }
        c.drawPath(cliff, paint)
        return bmp
    }
}

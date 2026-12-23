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
import kotlin.math.sin
import kotlin.random.Random

class Backdrop(val sharp: ImageBitmap, val blurred: ImageBitmap)

/**
 * Seven original backgrounds in the same starry, dusky style, drawn in code from
 * simple shapes (no stock or third-party pictures). Each is drawn once and a small
 * blurred copy is made once, so nothing is blurred while the TV draws frames.
 */
object BackdropRenderer {
    const val COUNT = 7
    // Only the background on screen is kept in memory.
    private var current: Pair<Int, Backdrop>? = null

    /** Home went to the background: the next get draws it again (about a tenth of a second). */
    fun trim() = synchronized(this) { current = null }

    fun get(index: Int): Backdrop {
        val i = ((index % COUNT) + COUNT) % COUNT
        return synchronized(this) {
            current?.takeIf { it.first == i }?.second ?: render(i).also { current = i to it }
        }
    }

    private fun render(index: Int): Backdrop {
        val sharp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888)
        val scene = Scene(Canvas(sharp))
        when (index) {
            0 -> scene.lighthouse()
            1 -> scene.moonMountains()
            2 -> scene.cityNight()
            3 -> scene.dunes()
            4 -> scene.aurora()
            5 -> scene.islandSunset()
            else -> scene.crescentHills()
        }
        val small = Bitmap.createScaledBitmap(sharp, SW, SH, true)
        val px = IntArray(SW * SH)
        small.getPixels(px, 0, SW, 0, 0, SW, SH)
        val blurred = Bitmap.createBitmap(BoxBlur.blur(px, SW, SH, radius = 5, passes = 3), SW, SH, Bitmap.Config.ARGB_8888)
        if (small !== sharp) small.recycle()
        return Backdrop(sharp.asImageBitmap(), blurred.asImageBitmap())
    }

    // 960 x 540 (2 MB): the scenes are soft gradients, hills and small stars, drawn
    // scaled up on the 1080p screen. 1280 x 720 took 3.7 MB.
    private const val W = 960
    private const val H = 540
    private const val SW = 320
    private const val SH = 180

    /** Drawing in design units (1920 x 1080), scaled to the bitmap. */
    private class Scene(private val c: Canvas) {
        private val k = W / 1920f
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private fun x(v: Float) = v * k
        private val w = W.toFloat()
        private val h = H.toFloat()

        private fun sky(horizon: Float, vararg colors: Int) {
            p.shader = LinearGradient(0f, 0f, 0f, x(horizon), colors, null, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w, x(horizon), p)
            p.shader = null
        }

        private fun glow(cx: Float, cy: Float, r: Float, color: Int) {
            p.shader = RadialGradient(x(cx), x(cy), x(r), intArrayOf(color, color and 0x00FFFFFF), null, Shader.TileMode.CLAMP)
            c.drawRect(0f, 0f, w, h, p)
            p.shader = null
        }

        private fun stars(seed: Int, maxY: Float, count: Int = 140) {
            val rnd = Random(seed)
            p.color = 0xFFFFFFFF.toInt()
            repeat(count) {
                p.alpha = 60 + rnd.nextInt(150)
                c.drawCircle(rnd.nextFloat() * w, rnd.nextFloat() * x(maxY), x(1.2f + rnd.nextFloat() * 1.6f), p)
            }
            p.alpha = 255
        }

        private fun fill(color: Int, vararg xy: Float) {
            val path = Path()
            for (i in xy.indices step 2) if (i == 0) path.moveTo(x(xy[i]), x(xy[i + 1])) else path.lineTo(x(xy[i]), x(xy[i + 1]))
            path.close()
            p.color = color
            c.drawPath(path, p)
        }

        private fun water(top: Float, from: Int, to: Int) {
            p.shader = LinearGradient(0f, x(top), 0f, h, from, to, Shader.TileMode.CLAMP)
            c.drawRect(0f, x(top), w, h, p)
            p.shader = null
        }

        private fun ripples(cx: Float, top: Float, color: Int) {
            p.color = color
            p.strokeWidth = x(4f)
            listOf(0f to 112f, 26f to 80f, 55f to 55f, 88f to 36f).forEach { (dy, half) ->
                c.drawLine(x(cx - half), x(top + 18 + dy), x(cx + half), x(top + 18 + dy), p)
            }
        }

        private fun ridge(color: Int, base: Float, amp: Float, freq: Float, phase: Float) {
            val path = Path().apply {
                moveTo(0f, h)
                var gx = 0f
                while (gx <= 1920f) {
                    val gy = base + amp * sin(gx * freq + phase) + amp * 0.4f * sin(gx * freq * 2.7f + phase * 1.3f)
                    lineTo(x(gx), x(gy))
                    gx += 24f
                }
                lineTo(w, h); close()
            }
            p.color = color
            c.drawPath(path, p)
        }

        fun lighthouse() {
            sky(560f, 0xFF0A1222.toInt(), 0xFF16243D.toInt(), 0xFF3A3F5C.toInt(), 0xFFD9906C.toInt())
            glow(1250f, 560f, 700f, 0x66F2B48A)
            stars(7, 390f)
            p.shader = LinearGradient(x(1278f), 0f, x(700f), 0f, 0x55FFF3D6, 0x00FFF3D6, Shader.TileMode.CLAMP)
            fill(0xFFFFFFFF.toInt(), 1278f, 322f, 640f, 170f, 860f, 430f)
            p.shader = null
            p.color = 0xFFF2D2A9.toInt(); c.drawCircle(x(1120f), x(515f), x(55f), p)
            water(560f, 0xFF1B2740.toInt(), 0xFF070C17.toInt())
            ripples(1120f, 560f, 0x40FFFFFF)
            p.color = 0xFF111827.toInt(); c.drawOval(x(1195f), x(528f), x(1375f), x(600f), p)
            fill(0xFF111827.toInt(), 1268f, 336f, 1292f, 336f, 1298f, 545f, 1262f, 545f)
            p.color = 0xFFFFE2A0.toInt(); c.drawRect(x(1266f), x(314f), x(1292f), x(336f), p)
            fill(0xFF0C1321.toInt(), 1560f, 560f, 1620f, 470f, 1720f, 430f, 1920f, 410f, 1920f, 1080f, 1500f, 1080f)
        }

        fun moonMountains() {
            sky(1080f, 0xFF070B1C.toInt(), 0xFF1A1E45.toInt(), 0xFF3B2F63.toInt(), 0xFF6B4A7A.toInt())
            stars(11, 600f)
            glow(1420f, 250f, 360f, 0x55E8E4FF)
            p.color = 0xFFEDEAF7.toInt(); c.drawCircle(x(1420f), x(250f), x(78f), p)
            ridge(0xFF3A3463.toInt(), 600f, 70f, 0.004f, 0.5f)
            ridge(0xFF262447.toInt(), 700f, 80f, 0.0055f, 2.0f)
            ridge(0xFF161830.toInt(), 820f, 60f, 0.007f, 4.1f)
            glow(960f, 780f, 900f, 0x22C9B8FF)
            ridge(0xFF0B0D1C.toInt(), 930f, 40f, 0.009f, 1.2f)
        }

        fun cityNight() {
            sky(700f, 0xFF050A18.toInt(), 0xFF0E1D3A.toInt(), 0xFF1D4A5E.toInt(), 0xFF3E7A80.toInt())
            stars(23, 380f, 110)
            glow(1300f, 690f, 800f, 0x3359C6C8)
            val rnd = Random(5)
            var bx = 820f
            while (bx < 1920f) {
                val bw = 60f + rnd.nextInt(90)
                val top = 360f + rnd.nextInt(260)
                p.color = 0xFF0A1424.toInt(); c.drawRect(x(bx), x(top), x(bx + bw - 6), x(700f), p)
                p.color = 0xCCFFE2A0.toInt()
                var wy = top + 18
                while (wy < 680f) {
                    var wx = bx + 10
                    while (wx < bx + bw - 18) {
                        if (rnd.nextInt(5) == 0) c.drawRect(x(wx), x(wy), x(wx + 6), x(wy + 9), p)
                        wx += 16
                    }
                    wy += 22
                }
                bx += bw
            }
            water(700f, 0xFF10273A.toInt(), 0xFF050A14.toInt())
            ripples(1400f, 700f, 0x30FFE2A0)
        }

        fun dunes() {
            sky(640f, 0xFF0D0A24.toInt(), 0xFF3A1F4F.toInt(), 0xFF9A4A5E.toInt(), 0xFFF09A6A.toInt())
            stars(31, 300f, 90)
            glow(1180f, 620f, 640f, 0x77FFB07A)
            p.color = 0xFFFFD6A0.toInt(); c.drawCircle(x(1180f), x(610f), x(64f), p)
            ridge(0xFF6E3550.toInt(), 640f, 40f, 0.003f, 0.2f)
            ridge(0xFF4A2340.toInt(), 740f, 60f, 0.0035f, 2.6f)
            ridge(0xFF2C1530.toInt(), 860f, 70f, 0.004f, 1.1f)
            ridge(0xFF170B1C.toInt(), 970f, 45f, 0.005f, 3.3f)
        }

        fun aurora() {
            sky(760f, 0xFF03101A.toInt(), 0xFF07263A.toInt(), 0xFF0F3B4A.toInt(), 0xFF1E5A5E.toInt())
            stars(41, 520f, 160)
            listOf(Triple(260f, 0x5544FFB0, 0.004f), Triple(330f, 0x4430D6FF, 0.0032f), Triple(210f, 0x3399FFCC, 0.005f)).forEachIndexed { i, (base, color, f) ->
                val band = Path().apply {
                    var gx = 500f
                    moveTo(x(gx), x(base))
                    while (gx <= 1920f) { lineTo(x(gx), x(base + 60 * sin(gx * f + i))); gx += 24f }
                    gx = 1920f
                    while (gx >= 500f) { lineTo(x(gx), x(base + 220 + 50 * sin(gx * f * 1.3f + i))); gx -= 24f }
                    close()
                }
                p.shader = LinearGradient(0f, x(base), 0f, x(base + 260), color, color and 0x00FFFFFF, Shader.TileMode.CLAMP)
                c.drawPath(band, p)
                p.shader = null
            }
            water(760f, 0xFF0C3340.toInt(), 0xFF030A10.toInt())
            val rnd = Random(9)
            var tx = 0f
            while (tx < 1920f) {
                val th = 90f + rnd.nextInt(120)
                fill(0xFF02070C.toInt(), tx, 770f, tx + 22, 770f - th, tx + 44, 770f)
                tx += 30f + rnd.nextInt(40)
            }
            p.color = 0xFF02070C.toInt(); c.drawRect(0f, x(760f), w, x(778f), p)
        }

        fun islandSunset() {
            sky(600f, 0xFF120E2E.toInt(), 0xFF3C2257.toInt(), 0xFFB0537A.toInt(), 0xFFFFA77A.toInt())
            stars(53, 260f, 70)
            glow(1050f, 590f, 700f, 0x88FFB07A.toInt())
            p.color = 0xFFFFE0B0.toInt(); c.drawCircle(x(1050f), x(600f), x(70f), p)
            water(600f, 0xFF3A2A55.toInt(), 0xFF0A0A1A.toInt())
            ripples(1050f, 600f, 0x50FFD0A0)
            p.color = 0xFF130C1F.toInt(); c.drawOval(x(1380f), x(560f), x(1820f), x(650f), p)
            listOf(1520f to 380f, 1610f to 330f, 1690f to 400f).forEach { (tx, top) ->
                p.strokeWidth = x(10f); c.drawLine(x(tx), x(600f), x(tx + 18), x(top), p)
                for (a in listOf(-90f, -40f, 10f, 50f, 100f)) {
                    fill(0xFF130C1F.toInt(), tx + 18, top, tx + 18 + a, top + 25 + kotlin.math.abs(a) / 4, tx + 18 + a * 0.6f, top + 8)
                }
            }
        }

        fun crescentHills() {
            sky(1080f, 0xFF060818.toInt(), 0xFF13193A.toInt(), 0xFF2A2E5E.toInt(), 0xFF4D4775.toInt())
            stars(61, 620f, 170)
            glow(560f, 230f, 300f, 0x44FFF3C8)
            val moon = Path().apply { addCircle(x(560f), x(230f), x(70f), Path.Direction.CW) }
            val bite = Path().apply { addCircle(x(592f), x(210f), x(62f), Path.Direction.CW) }
            moon.op(bite, Path.Op.DIFFERENCE)
            p.color = 0xFFFFF3C8.toInt(); c.drawPath(moon, p)
            ridge(0xFF25284F.toInt(), 690f, 60f, 0.0028f, 1.7f)
            ridge(0xFF181B3A.toInt(), 790f, 70f, 0.0036f, 0.4f)
            p.color = 0xFFFFD98A.toInt(); c.drawRect(x(1430f), x(775f), x(1446f), x(789f), p)
            ridge(0xFF0B0D20.toInt(), 900f, 50f, 0.0047f, 2.9f)
        }
    }
}

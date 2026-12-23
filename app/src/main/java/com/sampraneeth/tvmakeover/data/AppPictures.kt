package com.sampraneeth.tvmakeover.data

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import com.sampraneeth.tvmakeover.core.WatchNextRows
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * Pictures for Continue watching cards only: the picture the app itself gave
 * Android with its Watch Next entry. An https picture is fetched from the app's
 * own picture server (that server sees the TV's request, like the app itself
 * would); a content:// picture is read from the app on the TV. Nothing is looked
 * up by title. No keys or extra headers are sent, the download is capped at
 * 2 MB with a 6-second timeout, and the picture is decoded scaled down, off the
 * screen's thread. Every other picture in the launcher still comes only from TMDB.
 */
object AppPictures {
    private const val MAX_BYTES = 2 * 1024 * 1024
    private const val TIMEOUT_MS = 6_000
    private const val TARGET_W = 336
    private const val TARGET_H = 190
    /** Pictures kept in memory, up to 2 MB in all (each is decoded small, about 128 KB). */
    private val memory = object : LruCache<String, ImageBitmap>(2 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 2
    }

    fun trim() = memory.evictAll()
    private val gate = Semaphore(2)

    suspend fun load(context: Context, uri: String): ImageBitmap? {
        memory.get(uri)?.let { return it }
        val source = WatchNextRows.pictureSource(uri)
        if (source == null) {
            log("skipped ${WatchNextRows.logLabel(uri)}")
            return null
        }
        return withContext(Dispatchers.IO) {
            gate.withPermit {
                val bytes = runCatching {
                    when (source) {
                        WatchNextRows.PictureSource.Https -> {
                            val c = URL(uri).openConnection() as HttpURLConnection
                            c.connectTimeout = TIMEOUT_MS
                            c.readTimeout = TIMEOUT_MS
                            c.instanceFollowRedirects = true // never from https to http
                            try {
                                if (c.responseCode !in 200..299 || !c.url.protocol.equals("https", true)) null
                                else c.inputStream.use(::readCapped)
                            } finally {
                                c.disconnect()
                            }
                        }
                        WatchNextRows.PictureSource.Content -> context.contentResolver.openInputStream(Uri.parse(uri))?.use(::readCapped)
                    }
                }.getOrNull()
                val bmp = bytes?.let { decodeScaled(it) }
                log("${if (bmp != null) "loaded" else "no picture from"} ${WatchNextRows.logLabel(uri)}")
                bmp?.also { memory.put(uri, it) }
            }
        }
    }

    private fun readCapped(input: InputStream): ByteArray? {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(16 * 1024)
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            out.write(buf, 0, n)
            if (out.size() > MAX_BYTES) return null
        }
        return out.toByteArray()
    }

    private fun decodeScaled(bytes: ByteArray): ImageBitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= TARGET_W && bounds.outHeight / (sample * 2) >= TARGET_H) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)?.asImageBitmap()
    }.getOrNull()

    private fun log(text: String) {
        runCatching { Log.i("TVMakeover", "watch next picture: $text") }
    }
}

@Composable
fun rememberAppPicture(uri: String?): State<ImageBitmap?> {
    val context = LocalContext.current
    val state = remember(uri) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(uri) {
        if (uri != null) state.value = AppPictures.load(context, uri)
    }
    return state
}

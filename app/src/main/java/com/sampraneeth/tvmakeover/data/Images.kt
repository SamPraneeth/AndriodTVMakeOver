package com.sampraneeth.tvmakeover.data

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

/**
 * Poster images: kept in memory while the launcher runs, and on the TV's disk
 * so the next start shows them at once. Only TMDB image addresses are loaded.
 */
object Images {
    // Sized in bytes: about 6 MB, some 55 posters (a screen shows up to 16); the rest come from the TV's disk.
    private val memory = object : LruCache<String, ImageBitmap>(minOf(Runtime.getRuntime().maxMemory() / 16, 6L shl 20).toInt()) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 2
    }
    private val downloads = Semaphore(4)
    private const val MAX_FILES = 500

    fun peek(url: String?): ImageBitmap? = url?.let { memory.get(it) }

    /** Home went to the background: posters are reloaded from the TV's disk on return. */
    fun trim() = memory.evictAll()

    suspend fun load(context: Context, url: String): ImageBitmap? {
        memory.get(url)?.let { return it }
        if (!url.startsWith("https://image.tmdb.org/")) return null
        return withContext(Dispatchers.IO) {
            val dir = File(context.cacheDir, "posters").apply { mkdirs() }
            val file = File(dir, sha1(url))
            val bytes = if (file.exists()) {
                file.setLastModified(System.currentTimeMillis())
                runCatching { file.readBytes() }.getOrNull()
            } else {
                downloads.withPermit { Http.bytes(url) }?.also { data ->
                    // Write to a temp file first, so a half-written poster is never kept.
                    runCatching {
                        val tmp = File.createTempFile("p", ".tmp", dir)
                        tmp.writeBytes(data)
                        if (!tmp.renameTo(file)) tmp.delete()
                    }
                    prune(dir)
                }
            } ?: return@withContext null
            val opts = BitmapFactory.Options().apply { inPreferredConfig = android.graphics.Bitmap.Config.RGB_565 }
            val bmp = runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) }.getOrNull()
            if (bmp == null) {
                file.delete()
                return@withContext null
            }
            bmp.asImageBitmap().also { memory.put(url, it) }
        }
    }

    private fun prune(dir: File) {
        val files = dir.listFiles() ?: return
        if (files.size <= MAX_FILES) return
        files.sortedBy { it.lastModified() }.take(files.size - MAX_FILES).forEach { it.delete() }
    }

    private fun sha1(s: String): String =
        MessageDigest.getInstance("SHA-1").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
}

@Composable
fun rememberImage(url: String?): State<ImageBitmap?> {
    val context = LocalContext.current
    // A new address always starts from its own cached image (or none), never the last one's.
    val state = remember(url) { mutableStateOf(Images.peek(url)) }
    LaunchedEffect(url) {
        if (url != null && state.value == null) state.value = Images.load(context, url)
    }
    return state
}

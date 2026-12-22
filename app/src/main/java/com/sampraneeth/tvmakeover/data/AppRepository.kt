package com.sampraneeth.tvmakeover.data

import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.sampraneeth.tvmakeover.core.AppEntry
import com.sampraneeth.tvmakeover.core.AppList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class LauncherApp(val entry: AppEntry, val icon: ImageBitmap?)

/**
 * Installed apps, loaded off the main thread and cached for the life of the
 * process. Icons are drawn to small bitmaps once and reused. The list refreshes
 * when an app is installed, updated or removed.
 */
class AppRepository private constructor(private val context: Context) {
    // One load at a time, so loads never overlap or finish out of order.
    @OptIn(ExperimentalCoroutinesApi::class)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO.limitedParallelism(1))
    private val _apps = MutableStateFlow<List<LauncherApp>>(emptyList())
    val apps: StateFlow<List<LauncherApp>> = _apps
    private val icons = HashMap<String, ImageBitmap?>()
    private var job: Job? = null
    private var loaded = false

    /** Loads once; later calls only reload after [invalidate]. */
    fun ensureLoaded() {
        if (!loaded) refresh()
    }

    fun invalidate(packageName: String?) {
        synchronized(icons) { if (packageName == null) icons.clear() else icons.remove(packageName) }
        refresh()
    }

    private fun refresh() {
        loaded = true
        job?.cancel()
        job = scope.launch {
            // One app update sends several broadcasts; wait a moment and load once.
            if (_apps.value.isNotEmpty()) delay(300)
            val list = load()
            ensureActive()
            _apps.value = list
        }
    }

    private fun load(): List<LauncherApp> {
        val pm = context.packageManager
        fun query(category: String, tv: Boolean): List<Pair<AppEntry, ResolveInfo>> =
            runCatching {
                pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(category), 0).map { ri ->
                    AppEntry(ri.activityInfo.packageName, ri.loadLabel(pm)?.toString().orEmpty(), tv) to ri
                }
            }.getOrDefault(emptyList())

        val tv = query(Intent.CATEGORY_LEANBACK_LAUNCHER, tv = true)
        val phone = query(Intent.CATEGORY_LAUNCHER, tv = false)
        val info = HashMap<String, ResolveInfo>()
        phone.forEach { info[it.first.packageName] = it.second }
        tv.forEach { info[it.first.packageName] = it.second } // TV entry wins
        val merged = AppList.merge(tv.map { it.first }, phone.map { it.first }, context.packageName)
        return merged.map { entry ->
            val icon = synchronized(icons) { icons[entry.packageName] }
                ?: drawIcon(info[entry.packageName]).also { synchronized(icons) { icons[entry.packageName] = it } }
            LauncherApp(entry, icon)
        }
    }

    private fun drawIcon(ri: ResolveInfo?): ImageBitmap? = runCatching {
        val d = ri!!.loadIcon(context.packageManager)
        val bmp = Bitmap.createBitmap(ICON_PX, ICON_PX, Bitmap.Config.ARGB_8888)
        d.setBounds(0, 0, ICON_PX, ICON_PX)
        d.draw(Canvas(bmp))
        bmp.asImageBitmap()
    }.getOrNull()

    companion object {
        private const val ICON_PX = 96

        @Volatile private var instance: AppRepository? = null

        fun get(context: Context): AppRepository =
            instance ?: synchronized(this) { instance ?: AppRepository(context.applicationContext).also { instance = it } }
    }
}

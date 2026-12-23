package com.sampraneeth.tvmakeover

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import com.sampraneeth.tvmakeover.data.AppRepository
import com.sampraneeth.tvmakeover.data.CatalogRepository
import com.sampraneeth.tvmakeover.system.CrashLog
import com.sampraneeth.tvmakeover.system.LauncherVisibility
import com.sampraneeth.tvmakeover.ui.LauncherRoot

/**
 * The launcher's only screen. It can be the TV's home app (HOME category); the
 * owner chooses that from the Mac. Until then it runs beside Google TV's home.
 */
class MainActivity : ComponentActivity() {
    private companion object {
        const val FRESH_AFTER_MS = 20L * 60 * 1000
    }

    private val repo by lazy { AppRepository.get(this) }
    private val catalog by lazy { CatalogRepository.get(this) }
    private val resumed = mutableStateOf(false)
    private val freshStart = mutableIntStateOf(0)
    private val homePressed = mutableIntStateOf(0)
    private var stoppedAt = 0L

    private val packageChanges = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            repo.invalidate(intent.data?.schemeSpecificPart)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashLog.install(this)
        repo.ensureLoaded()
        registerPackageChanges()
        setContent { LauncherRoot(repo, catalog, resumed, freshStart.intValue, homePressed.intValue) }
    }

    override fun onStart() {
        super.onStart()
        // Back after a while (the TV was switched off, or a long film): new picks and background.
        if (stoppedAt != 0L && System.currentTimeMillis() - stoppedAt > FRESH_AFTER_MS) freshStart.intValue++
        stoppedAt = 0L
    }

    override fun onStop() {
        stoppedAt = System.currentTimeMillis()
        super.onStop()
    }

    /** Home pressed while the launcher is already open: back to the top of Home. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.hasCategory(Intent.CATEGORY_HOME)) homePressed.intValue++
    }

    /**
     * Home is out of sight (another app in front): let go of what can be rebuilt,
     * posters, the background picture, the pool, saved lookups. They come back
     * from the TV's disk on return. The Home button helper shares this process
     * and holds none of them.
     */
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN) {
            com.sampraneeth.tvmakeover.data.Images.trim()
            com.sampraneeth.tvmakeover.data.AppPictures.trim()
            com.sampraneeth.tvmakeover.data.BackdropRenderer.trim()
            catalog.trim()
            runCatching { android.util.Log.i("TVMakeover", "memory: let go of caches (level $level)") }
        }
    }

    override fun onResume() {
        super.onResume()
        LauncherVisibility.onResume()
        runCatching { android.util.Log.i(com.sampraneeth.tvmakeover.system.HelperStatus.TAG, "TV Makeover in front") }
        resumed.value = true
    }

    override fun onPause() {
        resumed.value = false
        LauncherVisibility.onPause()
        super.onPause()
    }

    // Registered for the activity's whole life, so installs made while another app
    // is open still refresh the list.
    private fun registerPackageChanges() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(packageChanges, filter, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            registerReceiver(packageChanges, filter)
        }
    }

    override fun onDestroy() {
        unregisterReceiver(packageChanges)
        super.onDestroy()
    }
}

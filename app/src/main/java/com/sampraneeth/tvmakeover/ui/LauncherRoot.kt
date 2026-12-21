package com.sampraneeth.tvmakeover.ui

import android.content.Context
import android.provider.Settings
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sampraneeth.tvmakeover.core.BackAction
import com.sampraneeth.tvmakeover.core.BackPolicy
import com.sampraneeth.tvmakeover.core.Page
import com.sampraneeth.tvmakeover.data.AppRepository
import com.sampraneeth.tvmakeover.data.Backdrop
import com.sampraneeth.tvmakeover.data.BackdropRenderer
import com.sampraneeth.tvmakeover.data.TvInputItem
import com.sampraneeth.tvmakeover.data.TvInputs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.withContext

@Composable
fun LauncherRoot(repo: AppRepository, resumed: State<Boolean>) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("launcher", Context.MODE_PRIVATE) }
    var solid by remember { mutableStateOf(prefs.getBoolean(KEY_SOLID, false)) }
    val reduce = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
    val holding = remember { mutableStateOf(false) }

    val apps by repo.apps.collectAsState()
    val inputs by produceState<List<TvInputItem>?>(null) {
        suspend fun reload() {
            value = withContext(Dispatchers.IO) { TvInputs.load(context) }
        }
        reload()
        // Keep "Nothing plugged in" and names current while the launcher is open.
        val changes = Channel<Unit>(Channel.CONFLATED)
        val callback = TvInputs.watch(context) { changes.trySend(Unit) }
        try {
            for (ignored in changes) reload()
        } finally {
            TvInputs.unwatch(context, callback)
        }
    }
    val backdrop by produceState<Backdrop?>(null) {
        value = withContext(Dispatchers.Default) { BackdropRenderer.get() }
    }

    var page by remember { mutableStateOf(Page.Home) }
    var nav by remember { mutableStateOf(NavItem.Home) }
    var homeLower by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<HomeTarget?>(HomeTarget.Hero) }
    val progress by animateFloatAsState(
        if (homeLower) 1f else 0f,
        tween(if (reduce) 0 else Tokens.FADE_MS, easing = Tokens.Ease),
        label = "home",
    )

    fun goHome(target: HomeTarget) {
        page = Page.Home
        homeLower = target == HomeTarget.Inputs || target == HomeTarget.Apps
        pending = target
    }

    // Back never closes the launcher: it goes Home, then to the top of Home.
    BackHandler {
        when (BackPolicy.onBack(page, homeLower)) {
            BackAction.GoHome -> {
                nav = NavItem.Home
                goHome(HomeTarget.Hero)
            }
            BackAction.ScrollHomeToTop -> {
                nav = NavItem.Home
                pending = HomeTarget.FirstPoster
            }
            BackAction.StayOnHome, BackAction.Exit -> Unit
        }
    }

    val blur = rememberUpdatedState(if (page == Page.Home) backdrop?.blurred else null)

    CompositionLocalProvider(
        LocalMotion provides MotionPrefs(reduce),
        LocalHoldingArrow provides holding,
        LocalSolidPanels provides solid,
        LocalBackdropBlur provides blur,
        LocalResumed provides resumed,
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .onPreviewKeyEvent { e ->
                    val ne = e.nativeKeyEvent
                    if (ne.keyCode in ARROWS) holding.value = ne.action == KeyEvent.ACTION_DOWN && ne.repeatCount > 0
                    false
                },
        ) {
            BackgroundLayer(showMovie = page == Page.Home, backdrop = backdrop, homeProgress = { progress })
            when (page) {
                Page.Home -> HomeScreen(
                    apps = apps,
                    inputs = inputs.orEmpty(),
                    inputsLoaded = inputs != null,
                    progress = { progress },
                    pending = pending,
                    onPendingDone = { pending = null },
                    onLowerFocused = { homeLower = it },
                )
                Page.Apps -> AppsScreen(apps)
                Page.Settings -> SettingsScreen(
                    solidPanels = solid,
                    onSolidPanels = {
                        solid = it
                        prefs.edit().putBoolean(KEY_SOLID, it).apply()
                    },
                    onInputs = {
                        nav = NavItem.Inputs
                        goHome(HomeTarget.Inputs)
                    },
                )
            }
            Sidebar(
                current = nav,
                onSelect = { item ->
                    nav = item
                    when (item) {
                        NavItem.Home -> goHome(HomeTarget.Hero)
                        NavItem.Inputs -> goHome(HomeTarget.Inputs)
                        else -> page = item.page
                    }
                },
                modifier = Modifier.align(Alignment.CenterStart).padding(start = 24.dp),
            )
            ClockPill(Modifier.align(Alignment.TopEnd).padding(top = 30.dp, end = 48.dp))
        }
    }
}

/** False while another app is in front, so timers stop waking the TV. */
val LocalResumed = compositionLocalOf<State<Boolean>> { mutableStateOf(true) }

private const val KEY_SOLID = "solid_panels"

private val ARROWS = setOf(
    KeyEvent.KEYCODE_DPAD_UP,
    KeyEvent.KEYCODE_DPAD_DOWN,
    KeyEvent.KEYCODE_DPAD_LEFT,
    KeyEvent.KEYCODE_DPAD_RIGHT,
)

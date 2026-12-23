package com.sampraneeth.tvmakeover.ui

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/** The search box's microphone. [available] is false when no speech app on the TV answers. */
class VoiceSearch(val available: Boolean, val listen: () -> Unit)

/**
 * Google's speech input (on Google TV, the Google app answers it). It listens,
 * turns the words into text and hands them back; TV Makeover never records
 * audio itself, so it needs no microphone permission. Untested on the owner's TV.
 */
@Composable
fun rememberVoiceSearch(onWords: (String) -> Unit): VoiceSearch {
    val context = LocalContext.current
    val available = remember {
        runCatching {
            context.packageManager.queryIntentActivities(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH), 0).isNotEmpty()
        }.getOrDefault(false)
    }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.takeIf { it.isNotBlank() }?.let(onWords)
        }
    }
    return remember(available, launcher) {
        VoiceSearch(available) {
            runCatching {
                launcher.launch(
                    Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                        .putExtra(RecognizerIntent.EXTRA_PROMPT, "Say a movie or series")
                        .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1),
                )
            }
        }
    }
}

/** A round microphone button with its name shown on focus. */
@Composable
fun MicButton(onClick: () -> Unit) {
    IconPill(Glyph.Mic, "Speak", info = "Search by saying a title's name", onClick = onClick)
}

/**
 * A round glass button with an icon. Its name shows beside it while it has
 * focus, so the remote user knows what it does.
 */
@Composable
fun IconPill(
    glyph: Glyph,
    name: String,
    modifier: Modifier = Modifier,
    focusRequester: androidx.compose.ui.focus.FocusRequester? = null,
    properties: (androidx.compose.ui.focus.FocusProperties.() -> Unit)? = null,
    info: String? = null,
    onClick: () -> Unit,
) {
    var focused by remember { mutableStateOf(false) }
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .hoverInfo(info)
                .tvFocus(20.dp, lift = LIFT_ROW, focusRequester = focusRequester, properties = properties, onFocus = { focused = it }, onClick = onClick)
                .glass(20.dp)
                .padding(10.dp),
            contentAlignment = Alignment.Center,
        ) { Icon(glyph, 18.dp) }
        if (focused) {
            Box(Modifier.padding(start = 8.dp)) { T(name, 13.sp(), color = Tokens.TextSecondary) }
        }
    }
}

private fun Int.sp() = androidx.compose.ui.unit.TextUnit(this.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp)

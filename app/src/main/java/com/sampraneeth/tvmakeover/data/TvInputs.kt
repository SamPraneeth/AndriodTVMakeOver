package com.sampraneeth.tvmakeover.data

import android.content.Context
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.sampraneeth.tvmakeover.core.InputLabels

data class TvInputItem(val id: String, val title: String, val subtitle: String)

/**
 * HDMI and other pass-through inputs, as the TV lists them. Read only. Each
 * shows its state (Ready, Asleep, Off or not connected), and for HDMI the name
 * of the device Android lists under the port when there is one (an HDMI-CEC
 * device such as a games console), remembered per port. Opening a tile opens
 * the HDMI input itself.
 */
object TvInputs {
    private const val PREFS = "inputs"

    fun load(context: Context): List<TvInputItem> = runCatching {
        val tim = context.getSystemService(TvInputManager::class.java) ?: return emptyList()
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val all = tim.tvInputList
        val tops = all.filter { it.isPassthroughInput && it.parentId == null && !it.isHidden(context) }
        tops.map { info ->
            val system = info.loadLabel(context)?.toString()
            val hdmi = info.type == TvInputInfo.TYPE_HDMI
            val av = info.type == TvInputInfo.TYPE_COMPOSITE || info.type == TvInputInfo.TYPE_COMPONENT ||
                info.type == TvInputInfo.TYPE_SVIDEO || info.type == TvInputInfo.TYPE_SCART
            val state = runCatching { tim.getInputState(info.id) }.getOrDefault(InputLabels.CONNECTED)
            // A device under this HDMI port (HDMI-CEC), if the TV lists one.
            val child = if (hdmi) all.firstOrNull { it.parentId == info.id } else null
            val device = child?.loadLabel(context)?.toString()?.trim()?.takeIf { it.isNotEmpty() && it != system }
            val key = "name_" + (system ?: info.type.toString())
            if (device != null && prefs.getString(key, null) != device) prefs.edit().putString(key, device).apply()
            val label = InputLabels.label(
                custom = info.loadCustomLabel(context)?.toString(),
                system = system,
                state = state,
                av = av,
                device = device,
                remembered = prefs.getString(key, null),
            )
            runCatching { Log.i("TVMakeover", "input: type ${info.type}, ${system ?: "?"}, state $state, device under it: ${child != null}") }
            InputLabels.sortKey(hdmi, system) to TvInputItem(info.id, label.title, label.subtitle)
        }.sortedBy { it.first }.map { it.second }
    }.getOrDefault(emptyList())

    /** Calls [onChange] when an input is added, removed, renamed or its state changes (a console turned on). */
    fun watch(context: Context, onChange: () -> Unit): TvInputManager.TvInputCallback? = runCatching {
        val tim = context.getSystemService(TvInputManager::class.java) ?: return null
        val callback = object : TvInputManager.TvInputCallback() {
            override fun onInputStateChanged(inputId: String, state: Int) = onChange()
            override fun onInputAdded(inputId: String) = onChange()
            override fun onInputRemoved(inputId: String) = onChange()
            override fun onInputUpdated(inputId: String) = onChange()
            override fun onTvInputInfoUpdated(inputInfo: TvInputInfo) = onChange()
        }
        tim.registerCallback(callback, Handler(Looper.getMainLooper()))
        callback
    }.getOrNull()

    fun unwatch(context: Context, callback: TvInputManager.TvInputCallback?) {
        if (callback == null) return
        runCatching { context.getSystemService(TvInputManager::class.java)?.unregisterCallback(callback) }
    }
}

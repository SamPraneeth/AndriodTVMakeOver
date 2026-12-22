package com.sampraneeth.tvmakeover.data

import android.content.Context
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.os.Handler
import android.os.Looper
import com.sampraneeth.tvmakeover.core.InputLabels

data class TvInputItem(val id: String, val title: String, val subtitle: String)

/** HDMI and other pass-through inputs, as the TV lists them. Read only. */
object TvInputs {
    fun load(context: Context): List<TvInputItem> = runCatching {
        val tim = context.getSystemService(TvInputManager::class.java) ?: return emptyList()
        tim.tvInputList
            .filter { it.isPassthroughInput && it.parentId == null && !it.isHidden(context) }
            .sortedBy { if (it.type == TvInputInfo.TYPE_HDMI) 0 else 1 }
            .map { info ->
                val connected = runCatching { tim.getInputState(info.id) == TvInputManager.INPUT_STATE_CONNECTED }.getOrDefault(true)
                val label = InputLabels.label(
                    custom = info.loadCustomLabel(context)?.toString(),
                    system = info.loadLabel(context)?.toString(),
                    connected = connected,
                )
                TvInputItem(info.id, label.title, label.subtitle)
            }
    }.getOrDefault(emptyList())

    /** Calls [onChange] when an input is added, removed, renamed or plugged in. */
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

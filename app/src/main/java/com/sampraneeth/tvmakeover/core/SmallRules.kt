package com.sampraneeth.tvmakeover.core

object Greeting {
    fun forHour(hour: Int): String = when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }
}

object Memory {
    fun percentUsed(totalBytes: Long, availableBytes: Long): Int {
        if (totalBytes <= 0) return 0
        val used = (totalBytes - availableBytes.coerceAtLeast(0)).coerceIn(0, totalBytes)
        return Math.round(used * 100.0 / totalBytes).toInt()
    }
}

data class InputLabel(val title: String, val subtitle: String)

object InputLabels {
    /** Android's input states (TvInputManager.INPUT_STATE_*). */
    const val CONNECTED = 0
    const val STANDBY = 1
    const val DISCONNECTED = 2

    /**
     * The title is the name the owner gave the input, else the name of the device
     * Android lists under that HDMI port, else the last device name seen there,
     * else the port ("HDMI 2"). Underneath: the port (when the title isn't the port)
     * and the state. A device that's off can look unplugged to the TV, so it never
     * says "Nothing plugged in". AV can read connected with nothing in it, so it
     * doesn't say "Ready".
     */
    fun label(custom: String?, system: String?, state: Int, av: Boolean = false, device: String? = null, remembered: String? = null): InputLabel {
        val sys = system?.trim().takeUnless { it.isNullOrEmpty() } ?: "Input"
        val title = listOf(custom, device, remembered).firstNotNullOfOrNull { it?.trim()?.takeUnless { n -> n.isEmpty() || n == sys } } ?: sys
        val word = when {
            av && state == CONNECTED -> "AV input"
            state == CONNECTED -> "Ready"
            state == STANDBY -> "Asleep"
            else -> "Off or not connected"
        }
        return InputLabel(title, if (title == sys) word else "$sys · $word")
    }

    /** HDMI 1, 2, 3 by port number, then AV and the rest. */
    fun sortKey(hdmi: Boolean, system: String?): Int {
        val n = system?.filter { it.isDigit() }?.take(3)?.toIntOrNull() ?: 99
        return (if (hdmi) 0 else 1000) + n
    }
}

object MacCommands {
    /** Phase 1's tested rollback, run from the repo folder on the Mac. TV-IP is a placeholder. */
    const val goBackToGoogleHome = "./scripts/rollback.sh --apply --home TV-IP"
}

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
    /** The name the owner gave the input on the TV wins; the system name moves underneath. */
    fun label(custom: String?, system: String?, connected: Boolean): InputLabel {
        val sys = system?.trim().takeUnless { it.isNullOrEmpty() } ?: "Input"
        val own = custom?.trim().takeUnless { it.isNullOrEmpty() || it == sys }
        return when {
            own != null -> InputLabel(own, sys)
            !connected -> InputLabel(sys, "Nothing plugged in")
            else -> InputLabel(sys, "Ready")
        }
    }
}

object MacCommands {
    /** Phase 1's tested rollback, run from the repo folder on the Mac. TV-IP is a placeholder. */
    const val goBackToGoogleHome = "./scripts/rollback.sh --apply --home TV-IP"
}

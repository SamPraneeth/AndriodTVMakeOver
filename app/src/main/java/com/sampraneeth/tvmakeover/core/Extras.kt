package com.sampraneeth.tvmakeover.core

enum class ExtraStatus { NotOnThisTv, TurnedOff, YesRecorded, NeedsYes }

data class Extra(val packageName: String, val name: String, val group: String)

/**
 * Preinstalled extras from the phase 1 bloat list (Safe and Ask groups).
 * The launcher only reads whether each one is on. Turning one off is always
 * the owner's own step, run from the Mac.
 */
object Extras {
    val known = listOf(
        Extra("tv.samba.ssm.ui", "Samba TV viewing tracker", "Safe"),
        Extra("com.tcl.tv.plus", "TCLtv+ free channels", "Safe"),
        Extra("com.tcl.exhibit", "Store demo mode", "Safe"),
        Extra("com.tcl.esticker", "Store demo sticker", "Safe"),
        Extra("com.tcl.hotelmenu", "Hotel mode menu", "Safe"),
        Extra("com.google.android.play.games", "Play Games", "Safe"),
        Extra("com.google.android.youtube.tvmusic", "YouTube Music", "Safe"),
        Extra("com.tcl.smartalexa", "Alexa link", "Safe"),
        Extra("android.autoinstalls.config.google.gtvpai", "Partner app auto-installs", "Safe"),
        Extra("com.android.printspooler", "Printing service", "Safe"),
        Extra("com.android.wallpaper.livepicker", "Live wallpaper picker", "Safe"),
        Extra("com.google.android.apps.tv.dreamx", "Ambient mode screensaver", "Ask"),
        Extra("com.tcl.gamebar", "Game Bar", "Ask"),
        Extra("com.tcl.channelplus", "Channel+ listings", "Ask"),
        Extra("com.tcl.guard", "TCL Guard cleaner", "Ask"),
        Extra("com.tcl.messagebox", "TCL messages", "Ask"),
    )

    private val packagePattern = Regex("^[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z0-9_]+)+$")

    fun isValidPackage(name: String) = packagePattern.matches(name)

    fun status(installed: Boolean, enabled: Boolean, yesRecorded: Boolean): ExtraStatus = when {
        !installed -> ExtraStatus.NotOnThisTv
        !enabled -> ExtraStatus.TurnedOff
        yesRecorded -> ExtraStatus.YesRecorded
        else -> ExtraStatus.NeedsYes
    }

    /** The one Mac command shown after the owner's yes. Null if the name isn't a package. */
    fun disableCommand(packageName: String): String? =
        if (isValidPackage(packageName)) "adb shell pm disable-user --user 0 $packageName" else null
}

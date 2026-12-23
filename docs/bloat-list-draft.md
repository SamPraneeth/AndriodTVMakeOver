# Bloat list: checked against the TV

Status: **draft, checked against the owner's first scan** (December 20, 2026). The TV has 138 packages: 133 system, 5 third-party, 0 disabled. The chipset is Realtek, not MediaTek.

The package list used here names 78 of the 138 packages. The other 60 are described in it only as core Android and Google providers, overlays and system modules, so they're in **Keep** as one group. If any of them turns out to be an app rather than system plumbing, it starts in **Ask**.

**Nothing is removed in phase 1.** Later, each removal waits for the owner's yes, one app at a time. The plan is to disable first (`pm disable-user --user 0`), which `scripts/rollback.sh` undoes, and to remove for the user only by choice.

## Groups

- **Safe (11):** extras that nothing else depends on. Removing one only loses that app.
- **Ask (19):** depends on whether the owner uses it, or removing it may change something visible. Rows marked "not sure what it does" need checking on the TV before any decision.
- **Keep (48 named, plus the 60 core packages):** removing it could break the home screen, the remote, voice, casting, AirPlay, updates, setup, HDMI inputs, picture and sound settings, or the rollback itself. The owner's own apps are here too. Never removed unless the owner asks.

## Safe

| Package | What it is |
|---|---|
| `com.google.android.play.games` | Google Play Games for TV |
| `com.google.android.youtube.tvmusic` | YouTube Music for TV (move to Keep if it's used) |
| `com.tcl.tv.plus` | TCLtv+, TCL's free ad-supported channels |
| `com.tcl.exhibit` | TCL store display (demo) mode |
| `com.tcl.esticker` | TCL store-demo sticker overlay |
| `com.tcl.hotelmenu` | Hotel mode menu, for TVs set up in hotels |
| `tv.samba.ssm.ui` | Samba TV, which tracks what's on screen for ads and viewing data |
| `com.tcl.smartalexa` | TCL's Alexa link (move to Keep if an Alexa speaker controls the TV) |
| `android.autoinstalls.config.google.gtvpai` | Google TV list of partner apps to auto-install after setup |
| `com.android.printspooler` | Android printing service, not used on a TV |
| `com.android.wallpaper.livepicker` | Live wallpaper picker, not used on a TV |

## Ask

| Package | What it is | Why ask |
|---|---|---|
| `com.google.android.youtube.tv` | YouTube for TV | Keep if it's watched |
| `com.google.android.videos` | Google TV app (Play Movies & TV) | Holds purchases and the library; the Google TV home screen uses it |
| `com.google.android.apps.tv.dreamx` | Ambient mode (photo and art screensaver) | The screensaver falls back to the basic one |
| `com.google.android.feedback` | Google feedback reporter | Low risk; only sends crash and feedback reports |
| `com.google.android.syncadapters.calendar` | Google Calendar sync | Low risk; only matters if a TV app shows the calendar |
| `com.tcl.gamebar` | TCL Game Bar, the game-mode overlay | Keep if games or game mode settings are used |
| `com.tcl.ui_mediaCenter` | TCL Media Center, for videos and photos on a USB drive | Keep if USB media is played |
| `com.tcl.channelplus` | TCL Channel+, free channel listings | May feed TCL's channel guide |
| `com.tcl.smartlink.core` | TCL SmartLink, connecting phones and devices to the TV | Keep if TCL's phone app is used |
| `com.tcl.guard` | TCL Guard, cleaner and security scanner | Usually removable; check what it does on this model |
| `com.tcl.messagebox` | TCL notification messages | Could carry update notices |
| `com.tcl.logkit` | TCL logging and diagnostics | Low risk, but TCL support may ask for its logs |
| `com.tcl.repairguide` | TCL repair and troubleshooting guide | Low risk |
| `com.tcl.useragreement` | TCL user agreement and privacy screens | Removing may affect TCL services and settings |
| `com.tcl.usercenter` | TCL account (user center) | Needed only for TCL account features |
| `com.tcl.ocean.instructions` | Probably TCL's on-screen manual (not sure what it does) | Check on the TV first |
| `com.tcl.interactive` | Not sure what it does (TCL system service) | Check on the TV first |
| `com.tcl.suspension` | Not sure what it does; may be a floating on-screen panel | Check on the TV first |
| `com.tcl.tv.tclhome_passive` | Not sure what it does; may support TCL's home rows | Check on the TV first, since it may touch the home screen |

## Keep

### The owner's apps

| Package | What it is |
|---|---|
| `com.netflix.ninja` | Netflix (the movie picks open it) |
| `com.amazon.amazonvideo.livingroom` | Prime Video |
| `in.startv.hotstar` | Hotstar |
| `com.jio.web.androidtv` | Jio for Android TV |
| `com.surfshark.vpnclient.android` | Surfshark VPN |
| `net.smart_stb.app` | Smart STB, an IPTV player |
| `com.aospstudio.tvsearch` | TV search app (third-party) |

### Google TV, voice, remote, casting and updates

| Package | What it is | What breaks without it |
|---|---|---|
| `com.google.android.apps.tv.launcherx` | Google TV home screen | The rollback target; without it there's no home screen to go back to |
| `com.google.android.tungsten.setupwraith` | Google TV setup | Setup, account and home screen features |
| `com.google.android.gms` | Google Play services | Sign-in, casting, Assistant, most apps |
| `com.google.android.gsf` | Google services framework | Same as above |
| `com.android.vending` | Google Play Store | App and system component updates |
| `com.google.android.katniss` | Google Assistant and voice search | The remote's mic button |
| `com.google.android.apps.mediashell` | Chromecast built-in | Casting from phones |
| `com.google.android.tv.remote.service` | Android TV remote service | Phone remote and some remote features |
| `com.google.android.inputmethod.latin` | Gboard | The on-screen keyboard |
| `com.google.android.webview` | Android System WebView | Sign-in pages and apps that show web content |
| `com.google.android.partnersetup` | Google partner setup | Setup and partner settings |
| `com.google.android.onetimeinitializer` | Google first-boot setup step | Setup |
| `com.google.android.modulemetadata` | System module info | System updates |
| `com.google.android.marvin.talkback` | TalkBack | Accessibility |
| `com.google.android.tts` | Text-to-speech | Accessibility and voice replies |
| `com.netflix.tokenmanager` | Netflix sign-in helper | Netflix staying signed in |

### Android system

| Package | What it is | What breaks without it |
|---|---|---|
| `com.android.tv.settings` | Settings | All settings |
| `com.android.systemui` | System UI | Volume, notifications and system screens |
| `com.android.settings.intelligence` | Settings search | Searching in Settings |
| `com.android.tv.frameworkpackagestubs` | System stubs | Apps that open system screens |
| `com.android.dreams.basic` | Basic screensaver | The fallback screensaver |
| `com.android.tv.overlay.lowram` | Low-memory system tuning | Memory behaviour on this TV |
| The other 60 core packages | Android and Google providers, overlays and system modules | Basic system features |

### TCL and Realtek system

| Package | What it is | What breaks without it |
|---|---|---|
| `com.tcl.tv` | TCL TV app (inputs and live TV) | HDMI input switching |
| `com.tcl.tvinput` | TCL TV input service | HDMI and antenna inputs |
| `com.tvos` | TCL's TV system framework | Core TV features |
| `com.tcl.systemserver` | TCL system service | Core TV features |
| `com.tcl.providers.config` | TCL configuration store | TCL settings |
| `com.tcl.dashboard` | TCL dashboard, likely the quick settings panel (not sure) | Possibly the Picture and Sound shortcuts phase 3 needs |
| `com.tcl.globalkeyoverlay` | TCL remote button mapping | Remote buttons |
| `com.tcl.autopair` | TCL remote auto-pairing | Pairing the remote |
| `com.tcl.UpdatePeripheral` | Firmware updates for the remote and accessories | Remote and accessory updates |
| `com.tcl.initsetup` | TCL first-time setup | Setup and factory reset |
| `com.tcl.partnercustomizer` | TCL settings for Google TV's home rows and defaults | The Google TV home screen layout |
| `com.tcl.factory.view` | TCL factory and service menu | Service repairs |
| `com.tcl.airplay2` | TCL's AirPlay app | AirPlay from iPhone or Mac |
| `com.tcl.android.webview` | TCL's web view | TCL screens that show web content |
| `com.realtek.airplay2` | Realtek AirPlay service | AirPlay |
| `com.realtek.power` | Realtek power management | Standby and waking the TV |
| `com.realtek.dongledetect` | Realtek USB device detection (not sure) | Possibly USB accessories |
| `com.realtek.tv.overlay.framework` | Realtek system tuning | Core TV features |
| `com.tcl.ttvs` | TCL service, updated from the Play Store | Reported in a public guide to break the TV's system update menu when disabled (not checked here), so it stays |

## Next step

The owner says yes, no or later to each Safe row, and decides each Ask row. Rows marked "not sure what it does" get checked on the TV first, for example by opening the app's page in **Settings > Apps**.
